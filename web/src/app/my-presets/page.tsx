"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { Edit3, ExternalLink, Plus, Trash2 } from "lucide-react";
import { getSupabaseClient, isSupabaseConfigured } from "@/lib/supabase";
import { AuthPanel } from "@/components/AuthPanel";
import type { PresetRow } from "@/lib/types";
import type { User } from "@supabase/supabase-js";

export default function MyPresetsPage() {
  const [user, setUser] = useState<User | null>(null);
  const [authChecked, setAuthChecked] = useState(false);
  const [presets, setPresets] = useState<PresetRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadMine = useCallback(async (uid: string) => {
    const supabase = getSupabaseClient();
    if (!supabase) return;
    setLoading(true);
    setError(null);
    try {
      const { data, error: dbErr } = await supabase
        .from("presets")
        .select("*")
        .eq("owner_id", uid)
        .order("updated_at", { ascending: false });
      if (dbErr) throw dbErr;
      setPresets((data || []) as PresetRow[]);
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const supabase = getSupabaseClient();
    if (!supabase) {
      setAuthChecked(true);
      setLoading(false);
      return;
    }
    supabase.auth.getUser().then(({ data }) => {
      setUser(data.user);
      setAuthChecked(true);
      if (data.user) loadMine(data.user.id);
      else setLoading(false);
    });
  }, [loadMine]);

  const handleDelete = async (id: string) => {
    if (!window.confirm("Delete this preset permanently? This cannot be undone.")) return;
    const supabase = getSupabaseClient();
    if (!supabase) return;
    const { error: delErr } = await supabase.from("presets").delete().eq("id", id);
    if (delErr) {
      setError(delErr.message);
    } else {
      setPresets((prev) => prev.filter((p) => p.id !== id));
    }
  };

  if (!isSupabaseConfigured) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-12">
        <div className="card-surface rounded-2xl p-6 text-sm text-amber-500">
          Supabase backend is not configured yet.
        </div>
      </div>
    );
  }

  if (!authChecked) {
    return <div className="max-w-4xl mx-auto px-4 py-16 text-center text-sm text-slate-400">Checking account...</div>;
  }

  if (!user) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-12">
        <AuthPanel onSuccess={() => window.location.reload()} />
      </div>
    );
  }

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-10 space-y-6">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-extrabold tracking-tight">My Presets</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">Manage timetable presets you published to the community.</p>
        </div>
        <Link
          href="/presets/upload"
          className="rounded-xl bg-brand hover:bg-brand-dark text-white px-4 py-2.5 text-sm font-semibold inline-flex items-center gap-1.5"
        >
          <Plus className="w-4 h-4" />
          <span>New Preset</span>
        </Link>
      </div>

      {error && (
        <div className="rounded-xl bg-red-500/10 border border-red-500/30 p-3.5 text-xs text-red-500">{error}</div>
      )}

      {loading ? (
        <div className="card-surface rounded-2xl p-8 text-center text-sm text-slate-400">Loading your presets...</div>
      ) : presets.length === 0 ? (
        <div className="card-surface rounded-2xl p-10 text-center space-y-3">
          <h2 className="text-lg font-bold">No Presets Uploaded Yet</h2>
          <p className="text-sm text-slate-500 dark:text-slate-400">Export a preset from the Android app and share it with classmates.</p>
          <Link href="/presets/upload" className="inline-block rounded-xl bg-brand text-white px-5 py-2.5 text-xs font-semibold">
            Upload Your First Preset
          </Link>
        </div>
      ) : (
        <div className="space-y-3">
          {presets.map((p) => (
            <div key={p.id} className="card-surface rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="font-bold text-base">{p.title}</h3>
                  <span
                    className={`text-[10px] font-bold uppercase px-2 py-0.5 rounded-full ${
                      p.status === "published"
                        ? "bg-emerald-500/15 text-emerald-500"
                        : "bg-amber-500/15 text-amber-500"
                    }`}
                  >
                    {p.status}
                  </span>
                </div>
                <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                  {[p.institution, p.course, p.semester].filter(Boolean).join(" • ")} &bull; {p.download_count} downloads
                </p>
              </div>

              <div className="flex items-center gap-2">
                <Link href={`/preset/${p.id}`} className="chip-surface rounded-xl px-3 py-2 text-xs font-semibold inline-flex items-center gap-1">
                  <ExternalLink className="w-3.5 h-3.5" /> View
                </Link>
                <Link href={`/preset/${p.id}/edit`} className="chip-surface rounded-xl px-3 py-2 text-xs font-semibold inline-flex items-center gap-1">
                  <Edit3 className="w-3.5 h-3.5" /> Edit
                </Link>
                <button
                  type="button"
                  onClick={() => handleDelete(p.id)}
                  className="chip-surface rounded-xl px-3 py-2 text-xs font-semibold text-red-500 inline-flex items-center gap-1 hover:border-red-500/40"
                >
                  <Trash2 className="w-3.5 h-3.5" /> Delete
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
