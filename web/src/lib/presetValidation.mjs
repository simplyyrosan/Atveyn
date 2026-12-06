export const MAX_PRESET_BYTES = 256 * 1024;
export const PRESET_TYPE_IDENTIFIER = "atveyn_timetable_preset";
export const CURRENT_SCHEMA_VERSION = 1;

const TIME_24H_REGEX = /^([01]\d|2[0-3]):[0-5]\d$/;
const HEX_COLOR_REGEX = /^#[0-9A-Fa-f]{6}$/;
const ALLOWED_CLASS_TYPES = new Set(["LECTURE", "PRACTICAL", "TUTORIAL", "LAB"]);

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

export function sanitizeText(value, maxLen = 200) {
  if (typeof value !== "string") return "";
  return value
    .replace(/[<>]/g, "")
    .replace(/[\u0000-\u001F\u007F]/g, " ")
    .trim()
    .slice(0, maxLen);
}

export function scanForbiddenKeys(node, path = "", hits = []) {
  if (Array.isArray(node)) {
    node.forEach((item, idx) => scanForbiddenKeys(item, `${path}[${idx}]`, hits));
  } else if (node !== null && typeof node === "object") {
    for (const [key, val] of Object.entries(node)) {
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

function toMinutes(hhmm) {
  const [h, m] = hhmm.split(":").map(Number);
  return h * 60 + m;
}

export function validatePresetJsonString(rawJson) {
  if (typeof rawJson !== "string" || !rawJson.trim()) {
    return { valid: false, errors: ["Preset JSON is empty."], preset: null };
  }
  const byteSize = new TextEncoder().encode(rawJson).length;
  if (byteSize > MAX_PRESET_BYTES) {
    return { valid: false, errors: ["Preset file exceeds 256 KB maximum limit."], preset: null };
  }

  let parsed;
  try {
    parsed = JSON.parse(rawJson);
  } catch (err) {
    return { valid: false, errors: [`Malformed JSON: ${err.message}`], preset: null };
  }

  return validatePresetObject(parsed);
}

export function validatePresetObject(parsed) {
  const errors = [];
  if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
    return { valid: false, errors: ["Preset root must be a JSON object."], preset: null };
  }

  const forbidden = scanForbiddenKeys(parsed);
  if (forbidden.length > 0) {
    return {
      valid: false,
      errors: [
        `Rejected: Preset contains prohibited personal or attendance fields (${forbidden.join(", ")}). Use Full Backup for personal attendance data.`,
      ],
      preset: null,
    };
  }

  if (parsed.schemaVersion !== CURRENT_SCHEMA_VERSION) {
    errors.push(`Unsupported schemaVersion '${parsed.schemaVersion}'. Expected ${CURRENT_SCHEMA_VERSION}.`);
  }
  if (parsed.type !== PRESET_TYPE_IDENTIFIER) {
    errors.push(`Invalid preset type '${parsed.type}'. Expected '${PRESET_TYPE_IDENTIFIER}'.`);
  }

  const meta = parsed.metadata;
  if (!meta || typeof meta !== "object") {
    errors.push("Missing 'metadata' object.");
  } else {
    if (!sanitizeText(meta.title, 140)) errors.push("Metadata title is required.");
    if (!sanitizeText(meta.institution, 160)) errors.push("Metadata institution is required.");
  }

  if (!Array.isArray(parsed.subjects) || parsed.subjects.length === 0) {
    errors.push("Preset must contain at least one subject.");
  }
  if (!Array.isArray(parsed.schedule) || parsed.schedule.length === 0) {
    errors.push("Preset must contain at least one schedule entry.");
  }

  const subjectKeys = new Set();
  if (Array.isArray(parsed.subjects)) {
    parsed.subjects.forEach((sub, idx) => {
      const key = sanitizeText(sub?.key, 64);
      const name = sanitizeText(sub?.name, 140);
      const hex = typeof sub?.colorHex === "string" ? sub.colorHex.trim() : "#7059FE";
      if (!key) errors.push(`Subject #${idx + 1} has an empty key.`);
      else if (subjectKeys.has(key)) errors.push(`Duplicate subject key '${key}'.`);
      else subjectKeys.add(key);

      if (!name) errors.push(`Subject '${key || idx + 1}' requires a name.`);
      if (!HEX_COLOR_REGEX.test(hex)) {
        errors.push(`Subject '${name || key}' has invalid colorHex '${hex}'. Expected #RRGGBB.`);
      }
    });
  }

  const daySlots = new Map();
  if (Array.isArray(parsed.schedule)) {
    parsed.schedule.forEach((entry, idx) => {
      const subjectKey = sanitizeText(entry?.subjectKey, 64);
      const day = Number(entry?.dayOfWeek);
      const startTime = typeof entry?.startTime === "string" ? entry.startTime.trim() : "";
      const endTime = typeof entry?.endTime === "string" ? entry.endTime.trim() : "";
      const rawType = typeof entry?.classType === "string" ? entry.classType.trim().toUpperCase() : "LECTURE";

      if (!subjectKeys.has(subjectKey)) {
        errors.push(`Schedule entry #${idx + 1} references unknown subjectKey '${subjectKey}'.`);
      }
      if (!Number.isInteger(day) || day < 1 || day > 7) {
        errors.push(`Schedule entry #${idx + 1} has unsupported dayOfWeek '${entry?.dayOfWeek}'.`);
      }
      if (!TIME_24H_REGEX.test(startTime) || !TIME_24H_REGEX.test(endTime)) {
        errors.push(`Schedule entry #${idx + 1} has invalid HH:mm time (${startTime}-${endTime}).`);
      } else {
        const s = toMinutes(startTime);
        const e = toMinutes(endTime);
        if (s >= e) {
          errors.push(`Schedule entry #${idx + 1} startTime (${startTime}) must precede endTime (${endTime}).`);
        } else if (Number.isInteger(day) && day >= 1 && day <= 7) {
          const prevList = daySlots.get(day) || [];
          for (const prev of prevList) {
            if (s < prev.e && prev.s < e) {
              errors.push(
                `Overlapping schedule on day ${day}: ${startTime}-${endTime} conflicts with ${prev.startTime}-${prev.endTime}.`,
              );
            }
          }
          prevList.push({ s, e, startTime, endTime });
          daySlots.set(day, prevList);
        }
      }
      if (!ALLOWED_CLASS_TYPES.has(rawType)) {
        errors.push(`Schedule entry #${idx + 1} has invalid classType '${rawType}'.`);
      }
    });
  }

  return {
    valid: errors.length === 0,
    errors,
    preset: errors.length === 0 ? parsed : null,
  };
}
