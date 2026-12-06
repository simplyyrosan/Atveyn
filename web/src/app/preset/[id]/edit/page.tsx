"use client";

import React, { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { getSupabaseClient, isSupabaseConfigured, rowToTimetablePreset } from "@/lib/supabase";
import { validatePresetObject } from "@/lib/presetValidation";
import { WeeklyTimetablePreview } from "@/components/WeeklyTimetablePreview";
import type { PresetRow, TimetablePreset } from "@/lib/types";

export default function EditPresetPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const presetId = params?.id || "";

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [basePreset, setBasePreset] = useState<TimetablePreset | null>(null);

  const [title, setTitle] = useState("");
  const [institution, setInstitution] = useState("");
  const [course, setCourse] = useState("");
  const [semester, setSemester] = useState("");
  const [description, setDescription] = useState("");
  const [tagsRaw, setTagsRaw] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    async function load() {
      if (!isSupabaseConfigured) {
        setError("Supabase not configured.");
        setLoading(false);
        return;
      }
      const supabase = getSupabaseClient();
      if (!supabase || !presetId) return;

      const { data: userData } = await supabase.auth.getUser();
      if (!userData.user) {
        setError("Please sign in to edit this preset.");
        setLoading(false);
        return;
      }

      const { data, error: dbErr } = await supabase
        .from("presets")
        .select("*, preset_subjects(*), preset_schedule_entries(*)")
        .eq("id", presetId)
        .single();

      if (dbErr || !data) {
        setError(dbErr?.message || "Preset not found.");
        setLoading(false);
        return;
      }

      const row = data as PresetRow;
      if (row.owner_id !== userData.user.id) {
        setError("Unauthorized: Only the preset owner can edit this preset.");
        setLoading(false);
        return;
      }

      const preset = rowToTimetablePreset(row);
      setBasePreset(preset);
      setTitle(row.title);
      setInstitution(row.institution);
      setCourse(row.course);
      setSemester(row.semester);
      setDescription(row.description);
      setTagsRaw((row.tags || []).join(", "));
      setLoading(false);
    }
    load();
  }, [presetId]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!basePreset) return;
    setError(null);

    const updated: TimetablePreset = {
      ...basePreset,
      metadata: {
        ...basePreset.metadata,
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

    const check = validatePresetObject(updated);
    if (!check.valid) {
      setError(check.errors.join("; "));
      return;
    }

    const supabase = getSupabaseClient();
    if (!supabase) return;
    setSaving(true);
    try {
      const { data, error: fnErr } = await supabase.functions.invoke("publish-preset", {
        body: { presetId, preset: updated },
      });
      if (fnErr || data?.error) throw new Error(data?.error || fnErr?.message || "Update failed");
      router.push(`/preset/${presetId}`);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <div className="max-w-4xl mx-auto px-4 py-16 text-center text-sm text-slate-400">Loading preset...</div>;

  if (!basePreset) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-14 text-center space-y-4">
        <p className="text-sm text-red-500 font-medium">{error || "Unable to edit preset."}</p>
        <Link href="/my-presets" className="inline-block rounded-xl bg-brand text-white px-5 py-2.5 text-sm font-semibold">
          Back to My Presets
        </Link>
      </div>
    );
  }

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-10 space-y-6">
      <Link href="/my-presets" className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-brand-light">
        <ArrowLeft className="w-4 h-4" /> Back to My Presets
      </Link>

      <h1 className="text-3xl font-extrabold tracking-tight">Edit Preset</h1>

      <form onSubmit={handleSave} className="card-surface rounded-2xl p-6 space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="sm:col-span-2">
            <label className="block text-xs font-semibold mb-1">Title *</label>
            <input
              type="text"
              required
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Institution *</label>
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
              <label className="block text-xs font-semibold mb-1">Course</label>
              <input
                type="text"
                value={course}
                onChange={(e) => setCourse(e.target.value)}
                className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold mb-1">Semester</label>
              <input
                type="text"
                value={semester}
                onChange={(e) => setSemester(e.target.value)}
                className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
              />
            </div>
          </div>
          <div className="sm:col-span-2">
            <label className="block text-xs font-semibold mb-1">Description</label>
            <textarea
              rows={3}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
            />
          </div>
          <div className="sm:col-span-2">
            <label className="block text-xs font-semibold mb-1">Tags</label>
            <input
              type="text"
              value={tagsRaw}
              onChange={(e) => setTagsRaw(e.target.value)}
              className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
            />
          </div>
        </div>

        {error && <div className="text-xs text-red-500 font-medium">{error}</div>}

        <button
          type="submit"
          disabled={saving}
          className="rounded-xl bg-brand hover:bg-brand-dark text-white px-6 py-2.5 text-sm font-semibold disabled:opacity-60"
        >
          {saving ? "Saving..." : "Save Changes"}
        </button>
      </form>

      <div className="space-y-3">
        <h2 className="font-bold text-lg">Schedule Included in Preset</h2>
        <WeeklyTimetablePreview subjects={basePreset.subjects} schedule={basePreset.schedule} />
      </div>
    </div>
  );
}
