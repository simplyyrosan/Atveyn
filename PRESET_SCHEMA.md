# Atveyn / Attendly Community Timetable Preset Schema (`v1`)

## 1. Full Backup vs. Timetable Preset

| Feature | Full Backup (`FileBackupHelper`) | Community Preset (`PresetSerializer`) |
| :--- | :--- | :--- |
| **Identifier** | `"type": "atveyn_full_backup"` | `"type": "atveyn_timetable_preset"` |
| **Subjects & Weekly Slots** | Included | Included |
| **Present / Absent Sessions** | Included | **Strictly Prohibited** |
| **Holidays & Personal Settings** | Included | **Strictly Prohibited** |
| **Registration IDs / Auth Tokens** | Never Included | **Strictly Prohibited** |

---

## 2. Preset JSON Schema (`schemaVersion: 1`)

Maximum file size: **256 KB** (`262144` bytes UTF-8).

```json
{
  "schemaVersion": 1,
  "type": "atveyn_timetable_preset",
  "metadata": {
    "title": "B.Tech CSE 3rd Sem — Section 25E1U2",
    "description": "Odd semester regular + lab schedule",
    "institution": "ITER / SOA University",
    "course": "CSE",
    "semester": "Sem 3",
    "tags": ["cse", "sem3", "2026"],
    "createdAt": "2026-12-07T00:00:00Z"
  },
  "subjects": [
    {
      "key": "sub_1",
      "name": "Circuit Theory",
      "code": "EET2111",
      "colorHex": "#7059FE"
    }
  ],
  "schedule": [
    {
      "subjectKey": "sub_1",
      "dayOfWeek": 1,
      "startTime": "12:00",
      "endTime": "13:00",
      "room": "E-301",
      "faculty": "Prof. Tarakant Jena",
      "classType": "LECTURE"
    }
  ]
}
```

### Field Validation Rules (Enforced on Android, Web Client, PostgreSQL, and Edge Functions)
- `schemaVersion`: Integer `1`.
- `type`: Must equal `"atveyn_timetable_preset"`.
- `metadata.title`: Non-empty string (3–140 chars).
- `metadata.institution`: Non-empty string (2–160 chars).
- `subjects[]`: 1 to 50 items; unique non-empty `key`, non-empty `name`, `colorHex` matching `^#[0-9A-Fa-f]{6}$`.
- `schedule[]`: 1 to 200 items; `subjectKey` must exist in `subjects`; `dayOfWeek` in `1..7` (`1 = Monday ... 7 = Sunday`); 24-hour `HH:mm` `startTime < endTime`; `classType` in `LECTURE | PRACTICAL | TUTORIAL | LAB`.
- **Forbidden Keys:** Any object containing `classSessions`, `attendance`, `sessions`, `holidays`, `appSettings`, `registrationNumber`, `regNo`, `rollNumber`, `studentId`, `token`, `accessToken`, `refreshToken`, `password`, `credentials`, `cookie`, `presentCount`, `absentCount`, `status`, `email`, or `phoneNumber` is rejected.

---

## 3. Android App Links & Deep Linking

- **Manifest (`app/src/main/AndroidManifest.xml`):**
  - HTTPS App Links (`android:autoVerify="true"`): `https://${appLinksHost}/preset/{presetId}`
  - Custom Scheme Fallbacks: `atveyn://preset/{presetId}` and `attendly://preset/{presetId}`
  - Local JSON File Handler: `ACTION_VIEW` for `application/json`
- **Web Verification (`web/public/.well-known/assetlinks.json`):**
  - Package: `com.atveyn.app`
  - Release Keystore SHA-256 Fingerprint:
    `E4:24:F4:34:1E:E7:E3:C0:E4:E6:A8:09:21:1E:E5:CF:0A:AD:35:F3:A2:A0:4A:F3:1F:B0:3A:92:27:EC:28:A2`
- **Deferred Deep-Link Recovery:**
  - Clicking **Apply to Attendly** on `/preset/{id}` stores `{ id, title, savedAt }` in `localStorage` under `atveyn_pending_preset` before attempting `atveyn://preset/{id}`. If the app is not installed, the user sees the APK download modal and a persistent **Resume Preset** banner on future visits.
