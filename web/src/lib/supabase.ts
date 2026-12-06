import { createClient, SupabaseClient } from "@supabase/supabase-js";
import type { PresetRow, TimetablePreset } from "./types";

const supabaseUrl = (process.env.NEXT_PUBLIC_SUPABASE_URL || "").trim();
const supabaseAnonKey = (process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY || "").trim();

export const isSupabaseConfigured = Boolean(
  supabaseUrl.startsWith("https://") &&
  !supabaseUrl.includes("YOUR_PROJECT_REF") &&
  supabaseAnonKey.length > 20 &&
  !supabaseAnonKey.includes("YOUR_SUPABASE_ANON_KEY")
);

let cachedClient: SupabaseClient | null = null;

export function getSupabaseClient(): SupabaseClient | null {
  if (!isSupabaseConfigured) return null;
  if (!cachedClient) {
    cachedClient = createClient(supabaseUrl, supabaseAnonKey);
  }
  return cachedClient;
}

export function getAppLinksHost(): string {
  return (process.env.NEXT_PUBLIC_APP_LINKS_HOST || "attendly.app").trim();
}

export function getApkDownloadUrl(): string {
  return (
    process.env.NEXT_PUBLIC_APK_DOWNLOAD_URL ||
    "https://github.com/simplyyrosan/Atveyn/releases/latest/download/Atveyn.apk"
  ).trim();
}

export function rowToTimetablePreset(row: PresetRow): TimetablePreset {
  return {
    schemaVersion: 1,
    type: "atveyn_timetable_preset",
    metadata: {
      title: row.title,
      description: row.description,
      institution: row.institution,
      course: row.course,
      semester: row.semester,
      tags: row.tags || [],
      createdAt: row.created_at,
    },
    subjects: (row.preset_subjects || []).map((s) => ({
      key: s.subject_key,
      name: s.name,
      code: s.code,
      colorHex: s.color_hex,
    })),
    schedule: (row.preset_schedule_entries || [])
      .map((e) => ({
        subjectKey: e.subject_key,
        dayOfWeek: e.day_of_week,
        startTime: e.start_time.slice(0, 5),
        endTime: e.end_time.slice(0, 5),
        room: e.room || "",
        faculty: e.faculty || "",
        classType: e.class_type || "LECTURE",
      }))
      .sort((a, b) => a.dayOfWeek - b.dayOfWeek || a.startTime.localeCompare(b.startTime)),
  };
}
