"use client";

import React, { useState } from "react";
import { getSupabaseClient, isSupabaseConfigured } from "@/lib/supabase";

export function AuthPanel({ onSuccess }: { onSuccess?: () => void }) {
  const [mode, setMode] = useState<"signin" | "signup">("signin");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [fullName, setFullName] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  if (!isSupabaseConfigured) {
    return (
      <div className="card-surface rounded-2xl p-6 text-sm text-amber-600 dark:text-amber-400">
        Supabase environment variables (<code>NEXT_PUBLIC_SUPABASE_URL</code>,{" "}
        <code>NEXT_PUBLIC_SUPABASE_ANON_KEY</code>) are not configured yet. See <code>SUPABASE_DEPLOYMENT.md</code>.
      </div>
    );
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const supabase = getSupabaseClient();
    if (!supabase) return;

    setLoading(true);
    setError(null);
    setNotice(null);

    try {
      if (mode === "signin") {
        const { error: signInErr } = await supabase.auth.signInWithPassword({ email, password });
        if (signInErr) throw signInErr;
        onSuccess?.();
      } else {
        const { data, error: signUpErr } = await supabase.auth.signUp({
          email,
          password,
          options: {
            data: { full_name: fullName.trim() || "Atveyn Student" },
          },
        });
        if (signUpErr) throw signUpErr;
        if (data.session) {
          onSuccess?.();
        } else {
          setNotice("Account created! Please check your email inbox to confirm your address before signing in.");
        }
      }
    } catch (err) {
      setError((err as Error).message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="card-surface rounded-2xl p-6 max-w-md mx-auto shadow-sm">
      <h2 className="text-xl font-bold mb-1">
        {mode === "signin" ? "Sign in to publish & manage presets" : "Create a Community Account"}
      </h2>
      <p className="text-sm text-slate-500 dark:text-slate-400 mb-5">
        Only verified creators can upload, edit, or delete presets. Your timetable remains free of personal attendance data.
      </p>

      <form onSubmit={handleSubmit} className="space-y-4">
        {mode === "signup" && (
          <div>
            <label className="block text-xs font-semibold uppercase tracking-wide mb-1.5 text-slate-500 dark:text-slate-400">
              Display Name
            </label>
            <input
              type="text"
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              placeholder="e.g., Alex Kumar"
              className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
            />
          </div>
        )}

        <div>
          <label className="block text-xs font-semibold uppercase tracking-wide mb-1.5 text-slate-500 dark:text-slate-400">
            Email
          </label>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="student@university.edu"
            className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold uppercase tracking-wide mb-1.5 text-slate-500 dark:text-slate-400">
            Password
          </label>
          <input
            type="password"
            required
            minLength={6}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
            className="w-full chip-surface rounded-xl px-3.5 py-2.5 text-sm outline-none focus:ring-2 focus:ring-brand"
          />
        </div>

        {error && (
          <div className="rounded-xl bg-red-500/10 border border-red-500/30 px-3.5 py-2.5 text-xs text-red-500 font-medium">
            {error}
          </div>
        )}
        {notice && (
          <div className="rounded-xl bg-emerald-500/10 border border-emerald-500/30 px-3.5 py-2.5 text-xs text-emerald-500 font-medium">
            {notice}
          </div>
        )}

        <button
          type="submit"
          disabled={loading}
          className="w-full rounded-xl bg-brand hover:bg-brand-dark text-white font-semibold py-2.5 text-sm transition disabled:opacity-60"
        >
          {loading ? "Please wait..." : mode === "signin" ? "Sign In" : "Create Account"}
        </button>
      </form>

      <div className="mt-4 text-center text-xs text-slate-500 dark:text-slate-400">
        {mode === "signin" ? (
          <>
            Need an account?{" "}
            <button type="button" onClick={() => setMode("signup")} className="text-brand-light font-semibold hover:underline">
              Sign up
            </button>
          </>
        ) : (
          <>
            Already have an account?{" "}
            <button type="button" onClick={() => setMode("signin")} className="text-brand-light font-semibold hover:underline">
              Sign in
            </button>
          </>
        )}
      </div>
    </div>
  );
}
