"use client";

import React, { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { AlertCircle, CheckCircle2, FileJson, ShieldCheck, Upload } from "lucide-react";
import { getSupabaseClient, isSupabaseConfigured } from "@/lib/supabase";
import { AuthPanel } from "@/components/AuthPanel";
import { WeeklyTimetablePreview } from "@/components/WeeklyTimetablePreview";
import { validatePresetJsonString, validatePresetObject } from "@/lib/presetValidation";
import type { TimetablePreset } from "@/lib/types";
import type { User } from "@supabase/supabase-js";

export default function UploadPresetPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [authChecked, setAuthChecked] = useState(false);

  const [rawJson, setRawJson] = useState("");
  const [parsedPreset, setParsedPreset] = useState<TimetablePreset | null>(null);
  const [validationErrors, setValidationErrors] = useState<string[]>([]);

  // Editable metadata fields synced with preset
  const [title, setTitle] = useState("");
  const [institution, setInstitution] = useState("");
  const [course, setCourse] = useState("");
  const [semester, setSemester] = useState("");
  const [description, setDescription] = useState("");
  const [tagsRaw, setTagsRaw] = useState("");

  const [publishing, setPublishing] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  useEffect(() => {
    const supabase = getSupabaseClient();
    if (!supabase) {
      setAuthChecked(true);
      return;
    }
    supabase.auth.getUser().then(({ data }) => {
      setUser(data.user);
      setAuthChecked(true);
    });
    const { data: sub } = supabase.auth.onAuthStateChange((_event, session) => {
      setUser(session?.user ?? null);
    });
    return () => sub.subscription.unsubscribe();
  }, []);

  const handleJsonInput = (text: string) => {
    setRawJson(text);
    setSubmitError(null);
    if (!text.trim()) {
      setParsedPreset(null);
      setValidationErrors([]);
      return;
    }
    const result = validatePresetJsonString(text);
    setValidationErrors(result.errors);
    if (result.valid && result.preset) {
      setParsedPreset(result.preset);
      setTitle(result.preset.metadata.title || "");
      setInstitution(result.preset.metadata.institution || "");
      setCourse(result.preset.metadata.course || "");
      setSemester(result.preset.metadata.semester || "");
      setDescription(result.preset.metadata.description || "");
      setTagsRaw((result.preset.metadata.tags || []).join(", "));
    } else {
      setParsedPreset(null);
    }
  };

  const handleFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 256 * 1024) {
      setValidationErrors(["File exceeds 256 KB limit."]);
      setParsedPreset(null);
      return;
    }
    const content = await file.text();
    handleJsonInput(content);
  };

  const buildUpdatedPreset = (): TimetablePreset | null => {
    if (!parsedPreset) return null;
    return {
      ...parsedPreset,
      metadata: {
        ...parsedPreset.metadata,
        title: title.trim(),
        institution: institution.trim(),
        course: course.trim(),
        semester: semester.trim(),
        description: description.trim(),
        tags: tagsRaw
          .split(",")
          .map((t) => t.trim())
          .filter(Boolean)
          .slice(0, 10),
      },
    };
  };

  const handlePublish = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitError(null);

    const candidate = buildUpdatedPreset();
    if (!candidate) {
      setSubmitError("Upload or paste a valid timetable preset JSON first.");
      return;
    }

    const check = validatePresetObject(candidate);
    if (!check.valid) {
      setValidationErrors(check.errors);
      return;
    }

    const supabase = getSupabaseClient();
    if (!supabase) {
      setSubmitError("Supabase is not configured.");
      return;
    }

    setPublishing(true);
    try {
      const { data: sessionData } = await supabase.auth.getSession();
      const token = sessionData.session?.access_token;
      if (!token) throw new Error("Your session expired. Please sign in again.");

      const { data, error } = await supabase.functions.invoke("publish-preset", {
        body: { preset: candidate },
      });

      if (error) throw error;
      if (data?.error) throw new Error(data.error);
      if (!data?.id) throw new Error("Unexpected server response.");

      router.push(`/preset/${data.id}`);
    } catch (err) {
      setSubmitError((err as Error).message || "Failed to publish preset.");
    } finally {
      setPublishing(false);
    }
  };

  if (!isSupabaseConfigured) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-12">
        <div className="card-surface rounded-2xl p-6 text-sm text-amber-500">
          Supabase is not configured. Add <code>NEXT_PUBLIC_SUPABASE_URL</code> and{" "}
          <code>NEXT_PUBLIC_SUPABASE_ANON_KEY</code> to <code>web/.env.local</code> before uploading presets.
        </div>
      </div>
    );
  }

  if (!authChecked) {
    return <div className="max-w-3xl mx-auto px-4 py-16 text-center text-sm text-slate-400">Checking session...</div>;
  }

  if (!user) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-12">
        <AuthPanel />
      </div>
    );
  }

  const previewPreset = buildUpdatedPreset();

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-10 space-y-8">
      <div>
        <h1 className="text-3xl font-extrabold tracking-tight">Upload Timetable Preset</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
          Export a preset from the Atveyn app (Settings &rarr; Timetable Presets &rarr; Export Preset) and publish it for your peers.
        </p>
      </div>

      <div className="rounded-2xl bg-emerald-500/10 border border-emerald-500/30 px-4 py-3 flex items-center gap-3 text-xs text-emerald-600 dark:text-emerald-400 font-medium">
        <ShieldCheck className="w-5 h-5 shrink-0" />
        <span>
          Uploads are strictly validated on the server. Personal attendance records, registration numbers, and full backups are automatically rejected.
        </span>
      </div>

      <form onSubmit={handlePublish} className="space-y-6">
        {/* JSON File / Paste */}
        <div className="card-surface rounded-2xl p-6 space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-center gap-2 font-bold text-base">
              <FileJson className="w-5 h-5 text-brand-light" />
              <span>1. Preset JSON File</span>
            </div>
            <label className="chip-surface rounded-xl px-4 py-2 text-xs font-semibold cursor-pointer hover:border-brand/50 inline-flex items-center gap-2 self-start">
              <Upload className="w-3.5 h-3.5" />
              <span>Choose .json file</span>
              <input type="file" accept=".json,application/json" onChange={handleFileUpload} className="hidden" />
            </label>
          </div>

          <textarea
            value={rawJson}
            onChange={(e) => handleJsonInput(e.target.value)}
            rows={6}
            placeholder="Or paste your exported Atveyn Preset JSON here..."
            className="w-full chip-surface rounded-xl p-3.5 text-xs font-mono outline-none focus:ring-2 focus:ring-brand"
          />

          {validationErrors.length > 0 && (
            <div className="rounded-xl bg-red-500/10 border border-red-500/30 p-3.5 text-xs text-red-500 space-y-1">
              <div className="font-bold flex items-center gap-1.5">
                <AlertCircle className="w-4 h-4" /> Schema Validation Failed
              </div>
              {validationErrors.map((err, i) => (
                <div key={i}>&bull; {err}</div>
              ))}
            </div>
          )}

          {parsedPreset && validationErrors.length === 0 && (
            <div className="rounded-xl bg-emerald-500/10 border border-emerald-500/30 px-3.5 py-2.5 text-xs text-emerald-500 font-semibold flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4" />
              Valid preset loaded: {parsedPreset.subjects.length} subjects &bull; {parsedPreset.schedule.length} schedule blocks
            </div>
          )}
        </div>

        {/* Metadata Editor */}
        {parsedPreset && (
          <>
            <div className="card-surface rounded-2xl p-6 space-y-4">
              <h2 className="font-bold text-base">2. Marketplace Metadata</h2>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="sm:col-span-2">
                  <label className="block text-xs font-semibold mb-1.5">Title *</label>
                  <input
                    type="text"
                    required
                    value={title}
                    onChange={(e) => setTitle(e.target.value)}
                    className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold mb-1.5">Institution *</label>
                  <input
                    type="text"
                    required
                    value={institution}
                    onChange={(e) => setInstitution(e.target.value)}
                    className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
                  />
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold mb-1.5">Course / Dept</label>
                    <input
                      type="text"
                      value={course}
                      onChange={(e) => setCourse(e.target.value)}
                      className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold mb-1.5">Semester</label>
                    <input
                      type="text"
                      value={semester}
                      onChange={(e) => setSemester(e.target.value)}
                      className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
                    />
                  </div>
                </div>
                <div className="sm:col-span-2">
                  <label className="block text-xs font-semibold mb-1.5">Description</label>
                  <textarea
                    rows={2}
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                    className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
                  />
                </div>
                <div className="sm:col-span-2">
                  <label className="block text-xs font-semibold mb-1.5">Tags (comma separated)</label>
                  <input
                    type="text"
                    value={tagsRaw}
                    onChange={(e) => setTagsRaw(e.target.value)}
                    placeholder="cse, 2026, section-u2"
                    className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
                  />
                </div>
              </div>
            </div>

            {/* Live Weekly Preview */}
            {previewPreset && (
              <div className="space-y-3">
                <h2 className="font-bold text-lg">3. Timetable Preview</h2>
                <WeeklyTimetablePreview subjects={previewPreset.subjects} schedule={previewPreset.schedule} />
              </div>
            )}

            {submitError && (
              <div className="rounded-xl bg-red-500/10 border border-red-500/30 p-3.5 text-xs text-red-500 font-medium">
                {submitError}
              </div>
            )}

            <button
              type="submit"
              disabled={publishing}
              className="w-full sm:w-auto rounded-xl bg-brand hover:bg-brand-dark text-white px-8 py-3 font-semibold text-sm transition disabled:opacity-60"
            >
              {publishing ? "Validating & Publishing..." : "Publish Timetable Preset"}
            </button>
          </>
        )}
      </form>
    </div>
  );
}
