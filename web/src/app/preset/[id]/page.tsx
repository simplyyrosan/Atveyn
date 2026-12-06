"use client";

import React, { useEffect, useState } from "react";
import { useParams, useSearchParams } from "next/navigation";
import Link from "next/link";
import {
  ArrowLeft,
  Calendar,
  Download,
  Flag,
  School,
  Smartphone,
  User as UserIcon,
  X,
} from "lucide-react";
import {
  getApkDownloadUrl,
  getAppLinksHost,
  getSupabaseClient,
  isSupabaseConfigured,
  rowToTimetablePreset,
} from "@/lib/supabase";
import type { PresetRow } from "@/lib/types";
import { WeeklyTimetablePreview } from "@/components/WeeklyTimetablePreview";

export default function PresetDetailPage() {
  const params = useParams<{ id: string }>();
  const searchParams = useSearchParams();
  const presetId = params?.id || "";

  const [row, setRow] = useState<PresetRow | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [showInstallFallback, setShowInstallFallback] = useState(false);
  const [showReportModal, setShowReportModal] = useState(false);
  const [reportReason, setReportReason] = useState("incorrect_schedule");
  const [reportDetails, setReportDetails] = useState("");
  const [reportStatus, setReportStatus] = useState<string | null>(null);

  useEffect(() => {
    async function load() {
      if (!isSupabaseConfigured) {
        setLoading(false);
        setError("Supabase backend is not configured yet.");
        return;
      }
      const supabase = getSupabaseClient();
      if (!supabase || !presetId) return;

      setLoading(true);
      setError(null);
      try {
        const { data, error: dbErr } = await supabase
          .from("presets")
          .select("*, preset_subjects(*), preset_schedule_entries(*)")
          .eq("id", presetId)
          .single();
        if (dbErr || !data) throw dbErr || new Error("Preset not found");
        setRow(data as PresetRow);
      } catch (err) {
        setError((err as Error).message || "Preset could not be loaded.");
      } finally {
        setLoading(false);
      }
    }
    load();
  }, [presetId]);

  const handleApplyToAttendly = () => {
    if (!row) return;
    // Save deferred recovery metadata in localStorage before attempting deep link
    window.localStorage.setItem(
      "atveyn_pending_preset",
      JSON.stringify({ id: row.id, title: row.title, savedAt: Date.now() })
    );

    // Attempt custom scheme + App Link intent
    const host = getAppLinksHost();
    const customSchemeUrl = `atveyn://preset/${row.id}`;
    const appLinkUrl = `https://${host}/preset/${row.id}`;

    const startedAt = Date.now();
    window.location.href = customSchemeUrl;

    // If page remains visible after 1400ms, show clean app installation / deferred link prompt
    setTimeout(() => {
      if (document.visibilityState === "visible" && Date.now() - startedAt < 2500) {
        setShowInstallFallback(true);
      }
    }, 1400);

    // Also expose appLinkUrl in fallback modal for browsers supporting App Links directly
    void appLinkUrl;
  };

  const handleDownloadJson = () => {
    if (!row) return;
    const preset = rowToTimetablePreset(row);
    const blob = new Blob([JSON.stringify(preset, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `atveyn_preset_${row.title.toLowerCase().replace(/[^a-z0-9]+/g, "_")}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleSubmitReport = async (e: React.FormEvent) => {
    e.preventDefault();
    const supabase = getSupabaseClient();
    if (!supabase || !row) return;

    setReportStatus(null);
    const { data: sess } = await supabase.auth.getSession();
    if (!sess.session) {
      setReportStatus("Please sign in using the top-right Sign In button to submit a report.");
      return;
    }

    const { data, error: fnErr } = await supabase.functions.invoke("report-preset", {
      body: { presetId: row.id, reason: reportReason, details: reportDetails },
    });

    if (fnErr || data?.error) {
      setReportStatus(data?.error || fnErr?.message || "Failed to submit report.");
    } else {
      setReportStatus("Report submitted. Moderators will review this preset.");
      setReportDetails("");
    }
  };

  useEffect(() => {
    if (searchParams?.get("apply") === "1" && row) {
      handleApplyToAttendly();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [row?.id]);

  if (loading) {
    return <div className="max-w-6xl mx-auto px-4 py-16 text-center text-sm text-slate-400">Loading timetable preset...</div>;
  }

  if (error || !row) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-14 text-center space-y-4">
        <h1 className="text-2xl font-bold">Preset Unavailable</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">{error || "Not found"}</p>
        <Link href="/presets" className="inline-block rounded-xl bg-brand text-white px-5 py-2.5 text-sm font-semibold">
          Back to Presets
        </Link>
      </div>
    );
  }

  const preset = rowToTimetablePreset(row);
  const apkUrl = getApkDownloadUrl();
  const host = getAppLinksHost();

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-10 space-y-8">
      <Link href="/presets" className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-brand-light">
        <ArrowLeft className="w-4 h-4" />
        Back to Discover Presets
      </Link>

      {/* Header Card */}
      <section className="card-surface rounded-2xl p-6 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
        <div className="space-y-2.5 max-w-3xl">
          <div className="flex flex-wrap items-center gap-2 text-xs font-semibold text-brand-light">
            <span className="inline-flex items-center gap-1">
              <School className="w-3.5 h-3.5" />
              {row.institution}
            </span>
            {row.course && <span>&bull; {row.course}</span>}
            {row.semester && <span>&bull; {row.semester}</span>}
          </div>

          <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight">{row.title}</h1>
          {row.description && <p className="text-sm text-slate-600 dark:text-slate-300">{row.description}</p>}

          <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500 dark:text-slate-400 pt-1">
            <span className="inline-flex items-center gap-1">
              <UserIcon className="w-3.5 h-3.5" /> {row.creator_name}
            </span>
            <span className="inline-flex items-center gap-1">
              <Download className="w-3.5 h-3.5" /> {row.download_count} downloads
            </span>
            <span className="inline-flex items-center gap-1">
              <Calendar className="w-3.5 h-3.5" /> Uploaded {new Date(row.created_at).toLocaleDateString()}
            </span>
            <span>Updated {new Date(row.updated_at).toLocaleDateString()}</span>
          </div>

          {row.tags && row.tags.length > 0 && (
            <div className="flex flex-wrap gap-1.5 pt-1">
              {row.tags.map((tag) => (
                <span key={tag} className="text-[11px] font-medium px-2.5 py-0.5 rounded-full bg-brand/15 text-brand-light">
                  #{tag}
                </span>
              ))}
            </div>
          )}
        </div>

        <div className="flex flex-col sm:flex-row lg:flex-col gap-2.5 shrink-0">
          <button
            type="button"
            onClick={handleApplyToAttendly}
            className="rounded-xl bg-brand hover:bg-brand-dark text-white px-5 py-3 text-sm font-bold flex items-center justify-center gap-2 shadow-lg shadow-brand/25 transition"
          >
            <Smartphone className="w-4 h-4" />
            <span>Apply to Attendly</span>
          </button>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={handleDownloadJson}
              className="flex-1 chip-surface rounded-xl px-4 py-2 text-xs font-semibold flex items-center justify-center gap-1.5 hover:border-brand/50"
            >
              <Download className="w-3.5 h-3.5" />
              <span>JSON</span>
            </button>
            <button
              type="button"
              onClick={() => setShowReportModal(true)}
              className="chip-surface rounded-xl px-3.5 py-2 text-xs font-semibold text-red-500 flex items-center justify-center gap-1 hover:border-red-500/40"
            >
              <Flag className="w-3.5 h-3.5" />
              <span>Report</span>
            </button>
          </div>
        </div>
      </section>

      {/* Subjects Summary */}
      <section className="card-surface rounded-2xl p-5 space-y-3">
        <h2 className="font-bold text-base">Subjects ({preset.subjects.length})</h2>
        <div className="flex flex-wrap gap-2">
          {preset.subjects.map((sub) => (
            <div key={sub.key} className="chip-surface rounded-xl px-3 py-1.5 flex items-center gap-2 text-xs font-medium">
              <span className="w-2.5 h-2.5 rounded-full shrink-0" style={{ backgroundColor: sub.colorHex }} />
              <span>{sub.name}</span>
              {sub.code && <span className="text-slate-400">({sub.code})</span>}
            </div>
          ))}
        </div>
      </section>

      {/* Interactive Weekly Timetable Preview */}
      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-bold text-xl">Weekly Timetable Preview</h2>
          <span className="text-xs text-slate-500 dark:text-slate-400">Tap any class block to inspect details</span>
        </div>
        <WeeklyTimetablePreview subjects={preset.subjects} schedule={preset.schedule} />
      </section>

      {/* Install Fallback / Deferred Deep Link Recovery Modal */}
      {showInstallFallback && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setShowInstallFallback(false)}
        >
          <div className="card-surface rounded-2xl p-6 max-w-md w-full space-y-4 shadow-2xl" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-start justify-between">
              <h3 className="text-lg font-bold">Open in Atveyn Android App</h3>
              <button type="button" onClick={() => setShowInstallFallback(false)} className="chip-surface p-1.5 rounded-lg">
                <X className="w-4 h-4" />
              </button>
            </div>
            <p className="text-sm text-slate-500 dark:text-slate-400">
              If Atveyn didn&rsquo;t open automatically, you can install the Android APK below. Your selected preset (
              <strong>{row.title}</strong>) has been saved so you can resume importing right after installation, or download the JSON directly.
            </p>
            <div className="space-y-2.5">
              <a
                href={apkUrl}
                className="w-full rounded-xl bg-brand hover:bg-brand-dark text-white py-2.5 text-sm font-semibold flex items-center justify-center gap-2"
              >
                <Download className="w-4 h-4" />
                <span>Download Atveyn APK</span>
              </a>
              <a
                href={`https://${host}/preset/${row.id}`}
                className="w-full chip-surface rounded-xl py-2.5 text-xs font-semibold flex items-center justify-center"
              >
                Retry App Link
              </a>
              <button
                type="button"
                onClick={handleDownloadJson}
                className="w-full chip-surface rounded-xl py-2.5 text-xs font-semibold"
              >
                Download Preset JSON Manually
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Report Modal */}
      {showReportModal && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setShowReportModal(false)}
        >
          <div className="card-surface rounded-2xl p-6 max-w-md w-full space-y-4 shadow-2xl" onClick={(e) => e.stopPropagation()}>
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold">Report Preset</h3>
              <button type="button" onClick={() => setShowReportModal(false)} className="chip-surface p-1.5 rounded-lg">
                <X className="w-4 h-4" />
              </button>
            </div>
            <form onSubmit={handleSubmitReport} className="space-y-3">
              <div>
                <label className="block text-xs font-semibold mb-1">Reason</label>
                <select
                  value={reportReason}
                  onChange={(e) => setReportReason(e.target.value)}
                  className="w-full chip-surface rounded-xl px-3 py-2 text-sm"
                >
                  <option value="personal_info">Contains personal information</option>
                  <option value="incorrect_schedule">Incorrect or misleading schedule</option>
                  <option value="spam">Spam or duplicate</option>
                  <option value="inappropriate">Inappropriate content</option>
                  <option value="other">Other</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">Details (optional)</label>
                <textarea
                  rows={3}
                  value={reportDetails}
                  onChange={(e) => setReportDetails(e.target.value)}
                  placeholder="Describe the issue..."
                  className="w-full chip-surface rounded-xl p-3 text-sm"
                />
              </div>
              {reportStatus && <div className="text-xs font-medium text-brand-light">{reportStatus}</div>}
              <button type="submit" className="w-full rounded-xl bg-red-500 hover:bg-red-600 text-white py-2.5 text-sm font-semibold">
                Submit Report
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
