import test from "node:test";
import assert from "node:assert/strict";
import { validatePresetJsonString, sanitizeText } from "../src/lib/presetValidation.mjs";

const VALID_PRESET = {
  schemaVersion: 1,
  type: "atveyn_timetable_preset",
  metadata: {
    title: "B.Tech CSE 3rd Sem — Sec 25E1U2",
    description: "Official odd semester schedule",
    institution: "ITER / SOA University",
    course: "CSE",
    semester: "Sem 3",
    tags: ["cse", "sem3", "2026"],
  },
  subjects: [
    { key: "sub_1", name: "Circuit Theory", code: "EET2111", colorHex: "#7059FE" },
    { key: "sub_2", name: "SCWP 1 Lab", code: "MTH4087", colorHex: "#10B981" },
  ],
  schedule: [
    {
      subjectKey: "sub_1",
      dayOfWeek: 1,
      startTime: "12:00",
      endTime: "13:00",
      room: "E-301",
      faculty: "Prof. Jena",
      classType: "LECTURE",
    },
    {
      subjectKey: "sub_2",
      dayOfWeek: 4,
      startTime: "10:00",
      endTime: "12:00",
      room: "Lab 2",
      classType: "LAB",
    },
  ],
};

test("accepts valid v1 timetable preset JSON", () => {
  const res = validatePresetJsonString(JSON.stringify(VALID_PRESET));
  assert.equal(res.valid, true);
  assert.equal(res.errors.length, 0);
});

test("rejects full backup or personal attendance/token fields", () => {
  const withAttendance = {
    ...VALID_PRESET,
    classSessions: [{ date: "2026-10-01", status: "PRESENT" }],
    registrationNumber: "2341011223",
  };
  const res = validatePresetJsonString(JSON.stringify(withAttendance));
  assert.equal(res.valid, false);
  assert.match(res.errors[0], /prohibited/i);
});

test("rejects malformed JSON and oversized payloads", () => {
  const bad = validatePresetJsonString("{ not valid json");
  assert.equal(bad.valid, false);
  assert.match(bad.errors[0], /Malformed JSON/i);

  const huge = "x".repeat(260 * 1024);
  const resHuge = validatePresetJsonString(huge);
  assert.equal(resHuge.valid, false);
  assert.match(resHuge.errors[0], /256 KB/i);
});

test("rejects invalid time ranges, overlaps, unsupported days, and broken subjectKey", () => {
  const invalid = {
    ...VALID_PRESET,
    schedule: [
      { subjectKey: "sub_1", dayOfWeek: 1, startTime: "10:00", endTime: "12:00", classType: "LECTURE" },
      { subjectKey: "sub_2", dayOfWeek: 1, startTime: "11:00", endTime: "13:00", classType: "LAB" },
      { subjectKey: "missing_sub", dayOfWeek: 9, startTime: "15:00", endTime: "14:00", classType: "LECTURE" },
    ],
  };
  const res = validatePresetJsonString(JSON.stringify(invalid));
  assert.equal(res.valid, false);
  assert.ok(res.errors.some((e) => /Overlapping/i.test(e)));
  assert.ok(res.errors.some((e) => /unknown subjectKey/i.test(e)));
  assert.ok(res.errors.some((e) => /dayOfWeek/i.test(e)));
  assert.ok(res.errors.some((e) => /must precede endTime/i.test(e)));
});

test("sanitizes HTML angle brackets and control characters", () => {
  assert.equal(sanitizeText("<script>alert(1)</script>  CSE Sem 3  ", 50), "scriptalert(1)/script  CSE Sem 3");
});
