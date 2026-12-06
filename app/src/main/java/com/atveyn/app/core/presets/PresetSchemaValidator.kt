package com.atveyn.app.core.presets

import com.atveyn.app.core.util.DateTimeUtils
import org.json.JSONArray
import org.json.JSONObject

data class PresetValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

object PresetSchemaValidator {

    const val MAX_JSON_BYTES = 256 * 1024 // 256 KB limit

    private val TIME_24H_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    // Personal, attendance, and auth keys strictly prohibited in any preset
    private val FORBIDDEN_KEYS = setOf(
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
        "phonenumber"
    )

    fun validateJsonString(rawJson: String): PresetValidationResult {
        val bytes = rawJson.toByteArray(Charsets.UTF_8).size
        if (bytes == 0) {
            return PresetValidationResult(false, listOf("Preset JSON is empty."))
        }
        if (bytes > MAX_JSON_BYTES) {
            return PresetValidationResult(false, listOf("Preset file exceeds maximum allowed size of 256 KB."))
        }

        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            return PresetValidationResult(false, listOf("Malformed JSON: ${e.localizedMessage ?: "parse error"}"))
        }

        // Check for prohibited personal/attendance/credential keys recursively
        val forbiddenFound = mutableListOf<String>()
        scanForbiddenKeys(root, "", forbiddenFound)
        if (forbiddenFound.isNotEmpty()) {
            return PresetValidationResult(
                false,
                listOf("Preset contains prohibited personal or attendance fields: ${forbiddenFound.joinToString(", ")}")
            )
        }

        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion != TimetablePreset.CURRENT_SCHEMA_VERSION) {
            return PresetValidationResult(false, listOf("Unsupported preset schemaVersion: $schemaVersion"))
        }

        val type = root.optString("type", "")
        if (type != TimetablePreset.PRESET_TYPE_IDENTIFIER) {
            return PresetValidationResult(false, listOf("Invalid preset type '$type'. Expected '${TimetablePreset.PRESET_TYPE_IDENTIFIER}'."))
        }

        val parsed = try {
            PresetSerializer.parseJsonObjectUnsafe(root)
        } catch (e: Exception) {
            return PresetValidationResult(false, listOf("Invalid preset structure: ${e.localizedMessage ?: "missing fields"}"))
        }

        return validateModel(parsed)
    }

    fun validateModel(preset: TimetablePreset): PresetValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (preset.schemaVersion != TimetablePreset.CURRENT_SCHEMA_VERSION) {
            errors.add("Unsupported schema version ${preset.schemaVersion}.")
        }
        if (preset.metadata.title.isBlank()) {
            errors.add("Preset title is required.")
        }
        if (preset.metadata.institution.isBlank()) {
            errors.add("Institution name is required.")
        }
        if (preset.subjects.isEmpty()) {
            errors.add("Preset must contain at least one subject.")
        }
        if (preset.schedule.isEmpty()) {
            errors.add("Preset must contain at least one schedule entry.")
        }

        val subjectKeys = mutableSetOf<String>()
        for ((index, sub) in preset.subjects.withIndex()) {
            if (sub.key.isBlank()) {
                errors.add("Subject at index $index has an empty key.")
            } else if (!subjectKeys.add(sub.key)) {
                errors.add("Duplicate subject key '${sub.key}'.")
            }
            if (sub.name.isBlank()) {
                errors.add("Subject '${sub.key}' must have a non-empty name.")
            }
            if (!HEX_COLOR_REGEX.matches(sub.colorHex.trim())) {
                errors.add("Subject '${sub.name}' has invalid colorHex '${sub.colorHex}'. Expected #RRGGBB.")
            }
        }

        // Validate schedule entries and detect overlaps per day
        val entriesByDay = mutableMapOf<Int, MutableList<PresetScheduleEntry>>()
        for ((index, entry) in preset.schedule.withIndex()) {
            if (entry.subjectKey !in subjectKeys) {
                errors.add("Schedule entry #$index references unknown subjectKey '${entry.subjectKey}'.")
            }
            if (entry.dayOfWeek !in 1..7) {
                errors.add("Schedule entry #$index has unsupported dayOfWeek ${entry.dayOfWeek} (expected 1..7).")
            }
            if (!TIME_24H_REGEX.matches(entry.startTime)) {
                errors.add("Schedule entry #$index has invalid startTime '${entry.startTime}' (expected HH:mm).")
            }
            if (!TIME_24H_REGEX.matches(entry.endTime)) {
                errors.add("Schedule entry #$index has invalid endTime '${entry.endTime}' (expected HH:mm).")
            }
            if (TIME_24H_REGEX.matches(entry.startTime) && TIME_24H_REGEX.matches(entry.endTime)) {
                val start = DateTimeUtils.parseTime(entry.startTime)
                val end = DateTimeUtils.parseTime(entry.endTime)
                if (!start.isBefore(end)) {
                    errors.add("Schedule entry #$index has invalid range ${entry.startTime}-${entry.endTime}: start must be earlier than end.")
                }
            }
            entriesByDay.getOrPut(entry.dayOfWeek) { mutableListOf() }.add(entry)
        }

        for ((day, dayEntries) in entriesByDay) {
            val validTimeEntries = dayEntries.filter {
                TIME_24H_REGEX.matches(it.startTime) && TIME_24H_REGEX.matches(it.endTime)
            }
            for (i in validTimeEntries.indices) {
                for (j in i + 1 until validTimeEntries.size) {
                    val a = validTimeEntries[i]
                    val b = validTimeEntries[j]
                    val s1 = DateTimeUtils.parseTime(a.startTime)
                    val e1 = DateTimeUtils.parseTime(a.endTime)
                    val s2 = DateTimeUtils.parseTime(b.startTime)
                    val e2 = DateTimeUtils.parseTime(b.endTime)
                    if (s1.isBefore(e2) && s2.isBefore(e1)) {
                        warnings.add(
                            "Overlapping schedule on ${DateTimeUtils.dayOfWeekName(day)}: " +
                                "${a.startTime}-${a.endTime} and ${b.startTime}-${b.endTime}."
                        )
                    }
                }
            }
        }

        return PresetValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }

    private fun scanForbiddenKeys(node: Any?, path: String, found: MutableList<String>) {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val normalized = k.lowercase().replace("_", "").replace("-", "")
                    val currentPath = if (path.isEmpty()) k else "$path.$k"
                    if (normalized in FORBIDDEN_KEYS) {
                        // Allow metadata.status if ever present only outside forbidden personal context? No, status is never in preset schema!
                        found.add(currentPath)
                    }
                    scanForbiddenKeys(node.opt(k), currentPath, found)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    scanForbiddenKeys(node.opt(i), "$path[$i]", found)
                }
            }
        }
    }
}
