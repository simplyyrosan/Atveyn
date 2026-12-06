"use client";

import React, { useCallback, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { Download, Eye, Search, Smartphone, Upload } from "lucide-react";
import { getSupabaseClient, isSupabaseConfigured, rowToTimetablePreset } from "@/lib/supabase";
import type { PresetRow } from "@/lib/types";
import { MiniTimetableThumbnail } from "@/components/WeeklyTimetablePreview";

export default function PresetsDiscoveryPage() {
  const [presets, setPresets] = useState<PresetRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [searchText, setSearchText] = useState("");
  const [institutionFilter, setInstitutionFilter] = useState("");
  const [semesterFilter, setSemesterFilter] = useState("");
  const [sortBy, setSortBy] = useState<"popular" | "newest">("popular");

  const fetchPresets = useCallback(async () => {
    if (!isSupabaseConfigured) {
      setLoading(false);
      setError("Supabase backend is not configured yet. Configure NEXT_PUBLIC_SUPABASE_URL and NEXT_PUBLIC_SUPABASE_ANON_KEY.");
      return;
    }

    const supabase = getSupabaseClient();
    if (!supabase) return;

    setLoading(true);
    setError(null);
    try {
      let query = supabase
        .from("presets")
        .select("*, preset_subjects(*), preset_schedule_entries(*)")
        .eq("status", "published");

      if (sortBy === "popular") {
        query = query.order("download_count", { ascending: false }).order("created_at", { ascending: false });
      } else {
        query = query.order("created_at", { ascending: false });
      }

      const { data, error: dbErr } = await query.limit(60);
      if (dbErr) throw dbErr;
      setPresets((data || []) as PresetRow[]);
    } catch (err) {
      setError((err as Error).message || "Failed to fetch community presets.");
    } finally {
      setLoading(false);
    }
  }, [sortBy]);

  useEffect(() => {
    fetchPresets();
  }, [fetchPresets]);

  const institutions = useMemo(() => {
    return Array.from(new Set(presets.map((p) => p.institution).filter(Boolean))).sort();
  }, [presets]);

  const semesters = useMemo(() => {
    return Array.from(new Set(presets.map((p) => p.semester).filter(Boolean))).sort();
  }, [presets]);

  const filtered = useMemo(() => {
    const q = searchText.trim().toLowerCase();
    return presets.filter((p) => {
      if (institutionFilter && p.institution !== institutionFilter) return false;
      if (semesterFilter && p.semester !== semesterFilter) return false;
      if (!q) return true;
      return (
        p.title.toLowerCase().includes(q) ||
        p.institution.toLowerCase().includes(q) ||
        p.course.toLowerCase().includes(q) ||
        (p.tags || []).some((t) => t.toLowerCase().includes(q))
      );
    });
  }, [presets, searchText, institutionFilter, semesterFilter]);

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-10 space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-3xl font-extrabold tracking-tight">Discover Timetable Presets</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
            Browse verified college schedules uploaded by students and import them in one tap.
          </p>
        </div>
        <Link
          href="/presets/upload"
          className="rounded-xl bg-brand hover:bg-brand-dark text-white px-4 py-2.5 text-sm font-semibold inline-flex items-center gap-2 self-start sm:self-auto"
        >
          <Upload className="w-4 h-4" />
          <span>Upload Preset</span>
        </Link>
      </div>

      {/* Search & Filters */}
      <div className="card-surface rounded-2xl p-4 grid grid-cols-1 md:grid-cols-4 gap-3">
        <div className="md:col-span-2 relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            placeholder="Search by title, institution, course, or tag..."
            className="w-full chip-surface rounded-xl pl-10 pr-4 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
          />
        </div>

        <select
          value={institutionFilter}
          onChange={(e) => setInstitutionFilter(e.target.value)}
          aria-label="Filter by institution"
          className="chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
        >
          <option value="">All Institutions</option>
          {institutions.map((inst) => (
            <option key={inst} value={inst}>
              {inst}
            </option>
          ))}
        </select>

        <div className="flex gap-2">
          <select
            value={semesterFilter}
            onChange={(e) => setSemesterFilter(e.target.value)}
            aria-label="Filter by semester"
            className="flex-1 chip-surface rounded-xl px-3 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
          >
            <option value="">All Semesters</option>
            {semesters.map((sem) => (
              <option key={sem} value={sem}>
                {sem}
              </option>
            ))}
          </select>

          <select
            value={sortBy}
            onChange={(e) => setSortBy(e.target.value as "popular" | "newest")}
            aria-label="Sort presets"
            className="chip-surface rounded-xl px-3 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
          >
            <option value="popular">Popular</option>
            <option value="newest">Newest</option>
          </select>
        </div>
      </div>

      {/* States */}
      {loading && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {[1, 2, 3].map((n) => (
            <div key={n} className="card-surface rounded-2xl p-5 h-72 animate-pulse" />
          ))}
        </div>
      )}

      {!loading && error && (
        <div className="card-surface rounded-2xl p-8 text-center space-y-3 border-amber-500/30">
          <h2 className="text-lg font-bold">Community Backend Unavailable</h2>
          <p className="text-sm text-slate-500 dark:text-slate-400 max-w-xl mx-auto">{error}</p>
          <button
            type="button"
            onClick={fetchPresets}
            className="rounded-xl bg-brand text-white px-4 py-2 text-xs font-semibold"
          >
            Retry
          </button>
        </div>
      )}

      {!loading && !error && filtered.length === 0 && (
        <div className="card-surface rounded-2xl p-10 text-center space-y-3">
          <h2 className="text-lg font-bold">No Presets Found</h2>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            No published timetables match your search. Be the first to upload one for your class!
          </p>
          <Link
            href="/presets/upload"
            className="inline-block rounded-xl bg-brand text-white px-5 py-2.5 text-xs font-semibold"
          >
            Upload a Preset
          </Link>
        </div>
      )}

      {/* Preset Cards Grid */}
      {!loading && !error && filtered.length > 0 && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {filtered.map((row) => {
            const preset = rowToTimetablePreset(row);
            return (
              <article key={row.id} className="card-surface rounded-2xl p-5 flex flex-col justify-between gap-4 hover:border-brand/50 transition">
                <div className="space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <h3 className="font-bold text-base leading-snug line-clamp-2">{row.title}</h3>
                      <p className="text-xs text-brand-light font-medium mt-0.5 truncate">
                        {[row.institution, row.course, row.semester].filter(Boolean).join(" • ")}
                      </p>
                    </div>
                    <span className="shrink-0 inline-flex items-center gap-1 text-xs font-bold px-2.5 py-1 rounded-full bg-emerald-500/15 text-emerald-500">
                      <Download className="w-3 h-3" />
                      {row.download_count}
                    </span>
                  </div>

                  {/* Actual Mini Timetable Thumbnail */}
                  <MiniTimetableThumbnail subjects={preset.subjects} schedule={preset.schedule} />

                  <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
                    <span>By {row.creator_name || "Student"}</span>
                    <span>
                      {preset.subjects.length} subjects &bull; {preset.schedule.length} slots
                    </span>
                  </div>
                </div>

                <div className="flex gap-2 pt-1">
                  <Link
                    href={`/preset/${row.id}`}
                    className="flex-1 chip-surface rounded-xl py-2 text-xs font-semibold flex items-center justify-center gap-1.5 hover:border-brand/50"
                  >
                    <Eye className="w-3.5 h-3.5" />
                    <span>Preview</span>
                  </Link>
                  <Link
                    href={`/preset/${row.id}?apply=1`}
                    className="flex-1 rounded-xl bg-brand hover:bg-brand-dark text-white py-2 text-xs font-semibold flex items-center justify-center gap-1.5 transition"
                  >
                    <Smartphone className="w-3.5 h-3.5" />
                    <span>Apply</span>
                  </Link>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}
