import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const MAX_BYTES = 256 * 1024;
const RATE_LIMIT_WINDOW_MS = 60 * 60 * 1000; // 1 hour
const MAX_UPLOADS_PER_WINDOW = 10;

const FORBIDDEN_KEYS = new Set([
  "classsessions",
  "attendance",
  "attendancerecords",
  "sessions",
  "holidays",
  "appsettings",
  "registrationnumber",
  "regno",
  "rollnumber",
  "rollno",
  "studentid",
  "token",
  "accesstoken",
  "refreshtoken",
  "sessiontoken",
  "password",
  "credentials",
  "cookie",
  "cookies",
  "presentcount",
  "absentcount",
  "conductedcount",
  "attendedclasses",
  "status",
  "email",
  "phonenumber",
]);

const TIME_REGEX = /^([01]\d|2[0-3]):[0-5]\d$/;
const HEX_REGEX = /^#[0-9A-Fa-f]{6}$/;
const ALLOWED_CLASS_TYPES = new Set(["LECTURE", "PRACTICAL", "TUTORIAL", "LAB"]);

function sanitizeText(value: unknown, maxLen: number): string {
  if (typeof value !== "string") return "";
  return value
    .replace(/[<>]/g, "")
    .replace(/[\u0000-\u001F\u007F]/g, " ")
    .trim()
    .slice(0, maxLen);
}

function scanForbiddenKeys(node: unknown, path = "", hits: string[] = []): string[] {
  if (Array.isArray(node)) {
    node.forEach((item, idx) => scanForbiddenKeys(item, `${path}[${idx}]`, hits));
  } else if (node !== null && typeof node === "object") {
    for (const [key, val] of Object.entries(node as Record<string, unknown>)) {
      const normalized = key.toLowerCase().replace(/[_-]/g, "");
      const currentPath = path ? `${path}.${key}` : key;
      if (FORBIDDEN_KEYS.has(normalized)) {
        hits.push(currentPath);
      }
      scanForbiddenKeys(val, currentPath, hits);
    }
  }
  return hits;
}

function timeToMinutes(t: string): number {
  const [h, m] = t.split(":").map(Number);
  return h * 60 + m;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }

  try {
    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(JSON.stringify({ error: "Authentication required." }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY")!;

    // Verify user JWT using anon client + Authorization header
    const userClient = createClient(supabaseUrl, anonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const { data: userData, error: userErr } = await userClient.auth.getUser();
    if (userErr || !userData.user) {
      return new Response(JSON.stringify({ error: "Invalid or expired user session." }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }
    const user = userData.user;

    // Enforce max upload size
    const rawBody = await req.text();
    if (new TextEncoder().encode(rawBody).length > MAX_BYTES) {
      return new Response(JSON.stringify({ error: "Payload exceeds 256 KB limit." }), {
        status: 413,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    let payload: Record<string, unknown>;
    try {
      payload = JSON.parse(rawBody);
    } catch {
      return new Response(JSON.stringify({ error: "Malformed JSON body." }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Reject personal, attendance, or credential fields
    const presetInput = (payload.preset ?? payload) as Record<string, unknown>;
    const forbiddenHits = scanForbiddenKeys(presetInput);
    if (forbiddenHits.length > 0) {
      return new Response(
        JSON.stringify({
          error: `Upload rejected: prohibited personal or attendance fields found (${forbiddenHits.join(", ")}).`,
        }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } },
      );
    }

    // Schema Validation
    if (presetInput.schemaVersion !== 1 || presetInput.type !== "atveyn_timetable_preset") {
      return new Response(
        JSON.stringify({ error: "Unsupported schemaVersion or invalid preset type." }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } },
      );
    }

    const meta = presetInput.metadata as Record<string, unknown> | undefined;
    const rawSubjects = presetInput.subjects as Array<Record<string, unknown>> | undefined;
    const rawSchedule = presetInput.schedule as Array<Record<string, unknown>> | undefined;

    if (!meta || !Array.isArray(rawSubjects) || !Array.isArray(rawSchedule)) {
      return new Response(JSON.stringify({ error: "Missing metadata, subjects, or schedule arrays." }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const title = sanitizeText(meta.title, 140);
    const description = sanitizeText(meta.description, 2000);
    const institution = sanitizeText(meta.institution, 160);
    const course = sanitizeText(meta.course, 120);
    const semester = sanitizeText(meta.semester, 60);
    const tags = Array.isArray(meta.tags)
      ? meta.tags.map((t) => sanitizeText(t, 32)).filter(Boolean).slice(0, 10)
      : [];

    if (title.length < 3 || institution.length < 2) {
      return new Response(JSON.stringify({ error: "Title (min 3 chars) and institution (min 2 chars) are required." }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }
    if (rawSubjects.length === 0 || rawSubjects.length > 50) {
      return new Response(JSON.stringify({ error: "Subjects count must be between 1 and 50." }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }
    if (rawSchedule.length === 0 || rawSchedule.length > 200) {
      return new Response(JSON.stringify({ error: "Schedule entries count must be between 1 and 200." }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Validate Subjects
    const subjectKeys = new Set<string>();
    const subjects = [];
    for (const s of rawSubjects) {
      const key = sanitizeText(s.key, 64);
      const name = sanitizeText(s.name, 140);
      const code = sanitizeText(s.code ?? "", 40);
      const colorHex = typeof s.colorHex === "string" && HEX_REGEX.test(s.colorHex.trim())
        ? s.colorHex.trim()
        : "#7059FE";

      if (!key || !name) {
        return new Response(JSON.stringify({ error: "Every subject must have a non-empty key and name." }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }
      if (subjectKeys.has(key)) {
        return new Response(JSON.stringify({ error: `Duplicate subject key '${key}'.` }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }
      subjectKeys.add(key);
      subjects.push({ subject_key: key, name, code, color_hex: colorHex });
    }

    // Validate Schedule & Reject Overlaps
    const entriesByDay = new Map<number, Array<{ start: number; end: number; rawStart: string; rawEnd: string }>>();
    const scheduleEntries = [];
    for (const e of rawSchedule) {
      const subjectKey = sanitizeText(e.subjectKey, 64);
      const dayOfWeek = Number(e.dayOfWeek);
      const startTime = typeof e.startTime === "string" ? e.startTime.trim() : "";
      const endTime = typeof e.endTime === "string" ? e.endTime.trim() : "";
      const room = sanitizeText(e.room ?? "", 80);
      const faculty = sanitizeText(e.faculty ?? "", 100);
      const rawType = typeof e.classType === "string" ? e.classType.trim().toUpperCase() : "LECTURE";
      const classType = ALLOWED_CLASS_TYPES.has(rawType) ? rawType : "LECTURE";

      if (!subjectKeys.has(subjectKey)) {
        return new Response(JSON.stringify({ error: `Invalid subjectKey reference '${subjectKey}'.` }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }
      if (!Number.isInteger(dayOfWeek) || dayOfWeek < 1 || dayOfWeek > 7) {
        return new Response(JSON.stringify({ error: `Unsupported dayOfWeek: ${e.dayOfWeek}` }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }
      if (!TIME_REGEX.test(startTime) || !TIME_REGEX.test(endTime)) {
        return new Response(JSON.stringify({ error: `Invalid HH:mm time range ${startTime}-${endTime}` }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }
      const startMin = timeToMinutes(startTime);
      const endMin = timeToMinutes(endTime);
      if (startMin >= endMin) {
        return new Response(JSON.stringify({ error: `Start time must precede end time (${startTime}-${endTime}).` }), {
          status: 400,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }

      const dayList = entriesByDay.get(dayOfWeek) ?? [];
      for (const prev of dayList) {
        if (startMin < prev.end && prev.start < endMin) {
          return new Response(
            JSON.stringify({
              error: `Overlapping schedule on day ${dayOfWeek}: ${startTime}-${endTime} conflicts with ${prev.rawStart}-${prev.rawEnd}.`,
            }),
            { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } },
          );
        }
      }
      dayList.push({ start: startMin, end: endMin, rawStart: startTime, rawEnd: endTime });
      entriesByDay.set(dayOfWeek, dayList);

      scheduleEntries.push({
        subject_key: subjectKey,
        day_of_week: dayOfWeek,
        start_time: startTime,
        end_time: endTime,
        room,
        faculty,
        class_type: classType,
      });
    }

    const adminClient = createClient(supabaseUrl, serviceRoleKey);

    // Server-side Rate Limiting check
    const { data: rl } = await adminClient
      .from("preset_upload_rate_limits")
      .select("window_start, upload_count")
      .eq("user_id", user.id)
      .maybeSingle();

    const now = Date.now();
    if (rl) {
      const windowAge = now - new Date(rl.window_start).getTime();
      if (windowAge < RATE_LIMIT_WINDOW_MS && rl.upload_count >= MAX_UPLOADS_PER_WINDOW) {
        return new Response(
          JSON.stringify({ error: "Rate limit exceeded. Maximum 10 preset uploads/updates per hour." }),
          { status: 429, headers: { ...corsHeaders, "Content-Type": "application/json" } },
        );
      }
      const nextCount = windowAge < RATE_LIMIT_WINDOW_MS ? rl.upload_count + 1 : 1;
      const nextWindow = windowAge < RATE_LIMIT_WINDOW_MS ? rl.window_start : new Date(now).toISOString();
      await adminClient
        .from("preset_upload_rate_limits")
        .update({ window_start: nextWindow, upload_count: nextCount })
        .eq("user_id", user.id);
    } else {
      await adminClient
        .from("preset_upload_rate_limits")
        .insert({ user_id: user.id, window_start: new Date(now).toISOString(), upload_count: 1 });
    }

    const creatorName = sanitizeText(
      user.user_metadata?.full_name || user.user_metadata?.user_name || "Atveyn Student",
      80,
    );

    const editPresetId = typeof payload.presetId === "string" && payload.presetId.trim() ? payload.presetId.trim() : null;
    let targetId: string;

    if (editPresetId) {
      const { data: existing, error: fetchErr } = await adminClient
        .from("presets")
        .select("id, owner_id")
        .eq("id", editPresetId)
        .single();
      if (fetchErr || !existing || existing.owner_id !== user.id) {
        return new Response(JSON.stringify({ error: "Preset not found or unauthorized to edit." }), {
          status: 403,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }

      const { error: updErr } = await adminClient
        .from("presets")
        .update({ title, description, institution, course, semester, tags })
        .eq("id", editPresetId);
      if (updErr) throw updErr;

      await adminClient.from("preset_schedule_entries").delete().eq("preset_id", editPresetId);
      await adminClient.from("preset_subjects").delete().eq("preset_id", editPresetId);
      targetId = editPresetId;
    } else {
      const { data: created, error: insErr } = await adminClient
        .from("presets")
        .insert({
          owner_id: user.id,
          schema_version: 1,
          title,
          description,
          institution,
          course,
          semester,
          tags,
          creator_name: creatorName,
          status: "published",
        })
        .select("id")
        .single();
      if (insErr || !created) throw insErr ?? new Error("Insert failed");
      targetId = created.id;
    }

    const { error: subErr } = await adminClient
      .from("preset_subjects")
      .insert(subjects.map((s) => ({ ...s, preset_id: targetId })));
    if (subErr) throw subErr;

    const { error: schErr } = await adminClient
      .from("preset_schedule_entries")
      .insert(scheduleEntries.map((e) => ({ ...e, preset_id: targetId })));
    if (schErr) throw schErr;

    return new Response(JSON.stringify({ id: targetId, status: "published" }), {
      status: 200,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: (err as Error).message || "Internal server error" }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
