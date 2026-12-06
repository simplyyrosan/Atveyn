import Link from "next/link";
import { ArrowRight, Download, Layers, ShieldCheck, Upload } from "lucide-react";
import { getApkDownloadUrl } from "@/lib/supabase";

export default function HomePage() {
  const apkUrl = getApkDownloadUrl();

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-14 sm:py-20 space-y-16">
      {/* Hero */}
      <section className="text-center max-w-3xl mx-auto space-y-6">
        <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-emerald-500/10 border border-emerald-500/30 text-emerald-600 dark:text-emerald-400 text-xs font-semibold">
          <ShieldCheck className="w-4 h-4" />
          100% Reusable Schedules &bull; Zero Personal Attendance Data
        </div>

        <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight leading-tight">
          Community Timetable Presets for <span className="text-brand-light">Atveyn</span>
        </h1>

        <p className="text-base sm:text-lg text-slate-600 dark:text-slate-400">
          Stop entering classes by hand. Discover verified weekly schedules uploaded by classmates, inspect every slot interactively, and apply them directly to your Android app in one tap.
        </p>

        <div className="flex flex-wrap items-center justify-center gap-3 pt-2">
          <Link
            href="/presets"
            className="rounded-full bg-brand hover:bg-brand-dark text-white px-6 py-3 font-semibold text-sm flex items-center gap-2 shadow-lg shadow-brand/25 transition"
          >
            <Layers className="w-4 h-4" />
            <span>Browse Presets</span>
            <ArrowRight className="w-4 h-4" />
          </Link>
          <Link
            href="/presets/upload"
            className="chip-surface rounded-full px-6 py-3 font-semibold text-sm flex items-center gap-2 hover:border-brand/50 transition"
          >
            <Upload className="w-4 h-4" />
            <span>Upload Preset</span>
          </Link>
          <a
            href={apkUrl}
            className="chip-surface rounded-full px-6 py-3 font-semibold text-sm flex items-center gap-2 hover:border-emerald-500/40 transition"
          >
            <Download className="w-4 h-4 text-emerald-500" />
            <span>Download APK</span>
          </a>
        </div>
      </section>

      {/* Feature Highlights */}
      <section className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <div className="card-surface rounded-2xl p-6 space-y-2">
          <h3 className="font-bold text-base">Interactive Timetable Preview</h3>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Inspect color-coded lectures, multi-period labs, room numbers, and faculty schedules across desktop and mobile before importing.
          </p>
        </div>
        <div className="card-surface rounded-2xl p-6 space-y-2">
          <h3 className="font-bold text-base">One-Tap Android App Links</h3>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Tap &ldquo;Apply to Attendly&rdquo; to open directly inside the installed Android app, resolve conflicts, and merge or replace safely.
          </p>
        </div>
        <div className="card-surface rounded-2xl p-6 space-y-2">
          <h3 className="font-bold text-base">Strict Privacy &amp; Validation</h3>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Both client and server automatically reject any JSON containing attendance history, registration IDs, or personal credentials.
          </p>
        </div>
      </section>
    </div>
  );
}
