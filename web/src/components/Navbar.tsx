"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Moon, Sun, Upload, Layers, FolderHeart, LogOut, Smartphone, X } from "lucide-react";
import { useTheme } from "./ThemeProvider";
import { getSupabaseClient } from "@/lib/supabase";
import { AuthPanel } from "./AuthPanel";
import type { User } from "@supabase/supabase-js";

export function Navbar() {
  const pathname = usePathname();
  const { theme, toggleTheme } = useTheme();
  const [user, setUser] = useState<User | null>(null);
  const [showAuthModal, setShowAuthModal] = useState(false);
  const [pendingPreset, setPendingPreset] = useState<{ id: string; title: string } | null>(null);

  useEffect(() => {
    const raw = window.localStorage.getItem("atveyn_pending_preset");
    if (raw) {
      try {
        setPendingPreset(JSON.parse(raw));
      } catch {
        window.localStorage.removeItem("atveyn_pending_preset");
      }
    }

    const supabase = getSupabaseClient();
    if (!supabase) return;
    supabase.auth.getUser().then(({ data }) => setUser(data.user));
    const { data: sub } = supabase.auth.onAuthStateChange((_event, session) => {
      setUser(session?.user ?? null);
    });
    return () => sub.subscription.unsubscribe();
  }, []);

  const handleSignOut = async () => {
    const supabase = getSupabaseClient();
    if (supabase) await supabase.auth.signOut();
  };

  const clearPendingPreset = () => {
    window.localStorage.removeItem("atveyn_pending_preset");
    setPendingPreset(null);
  };

  const navLinkClass = (href: string) =>
    `px-3 py-1.5 rounded-xl text-sm font-medium transition flex items-center gap-1.5 ${
      pathname?.startsWith(href)
        ? "bg-brand/15 text-brand-light font-semibold"
        : "text-slate-600 dark:text-slate-300 hover:text-slate-900 dark:hover:text-white"
    }`;

  return (
    <>
      <header className="sticky top-0 z-40 backdrop-blur-lg bg-white/80 dark:bg-obsidian/80 border-b border-slate-200 dark:border-rim">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <Link href="/" className="flex items-center gap-2.5 font-bold text-lg tracking-tight">
            <span className="w-8 h-8 rounded-xl bg-brand text-white flex items-center justify-center font-extrabold text-sm shadow-sm">
              A
            </span>
            <span>Atveyn</span>
            <span className="hidden sm:inline-block text-[11px] font-semibold px-2 py-0.5 rounded-full bg-brand/15 text-brand-light">
              Presets
            </span>
          </Link>

          <nav className="flex items-center gap-1 sm:gap-2">
            <Link href="/presets" className={navLinkClass("/presets")}>
              <Layers className="w-4 h-4" />
              <span>Discover</span>
            </Link>
            <Link href="/presets/upload" className={navLinkClass("/presets/upload")}>
              <Upload className="w-4 h-4" />
              <span className="hidden sm:inline">Upload</span>
            </Link>
            <Link href="/my-presets" className={navLinkClass("/my-presets")}>
              <FolderHeart className="w-4 h-4" />
              <span className="hidden sm:inline">My Presets</span>
            </Link>
          </nav>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={toggleTheme}
              className="chip-surface p-2 rounded-xl text-slate-600 dark:text-slate-300 hover:border-brand/50 transition"
              aria-label="Toggle theme"
            >
              {theme === "dark" ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>

            {user ? (
              <button
                type="button"
                onClick={handleSignOut}
                className="chip-surface px-3 py-1.5 rounded-xl text-xs font-semibold flex items-center gap-1.5 hover:border-red-500/40"
              >
                <LogOut className="w-3.5 h-3.5" />
                <span className="hidden sm:inline">Sign Out</span>
              </button>
            ) : (
              <button
                type="button"
                onClick={() => setShowAuthModal(true)}
                className="rounded-xl bg-brand hover:bg-brand-dark text-white px-3.5 py-1.5 text-xs font-semibold transition"
              >
                Sign In
              </button>
            )}
          </div>
        </div>
      </header>

      {/* Deferred Deep-Link Recovery Banner */}
      {pendingPreset && (
        <div className="bg-brand/10 border-b border-brand/25">
          <div className="max-w-6xl mx-auto px-4 sm:px-6 py-2.5 flex flex-wrap items-center justify-between gap-2 text-xs">
            <div className="flex items-center gap-2">
              <Smartphone className="w-4 h-4 text-brand-light" />
              <span>
                Installed Atveyn? Resume your selected preset: <strong>{pendingPreset.title}</strong>
              </span>
            </div>
            <div className="flex items-center gap-2">
              <Link
                href={`/preset/${pendingPreset.id}`}
                className="rounded-lg bg-brand text-white px-3 py-1 font-semibold hover:bg-brand-dark transition"
              >
                Open Preset
              </Link>
              <button
                type="button"
                onClick={clearPendingPreset}
                className="p-1 text-slate-500 hover:text-slate-800 dark:hover:text-white"
                aria-label="Dismiss saved preset reminder"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        </div>
      )}

      {showAuthModal && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={() => setShowAuthModal(false)}
        >
          <div className="w-full max-w-md relative" onClick={(e) => e.stopPropagation()}>
            <button
              type="button"
              onClick={() => setShowAuthModal(false)}
              className="absolute right-4 top-4 chip-surface p-1.5 rounded-lg"
              aria-label="Close"
            >
              <X className="w-4 h-4" />
            </button>
            <AuthPanel onSuccess={() => setShowAuthModal(false)} />
          </div>
        </div>
      )}
    </>
  );
}
