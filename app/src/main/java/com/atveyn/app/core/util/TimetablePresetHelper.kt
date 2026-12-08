package com.atveyn.app.core.util

import android.content.Context
import android.net.Uri
import com.atveyn.app.core.database.AtveynDatabase
import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.database.entity.TimetableEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

data class PresetSubject(
    val id: Long,
    val name: String,
    val code: String,
    val colorHex: String,
    val targetThreshold: Double
)

data class PresetSlot(
    val subjectId: Long,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val room: String
)

data class TimetablePreset(
    val id: String,
    val name: String,
    val institution: String,
    val semester: String,
    val author: String,
    val subjects: List<PresetSubject>,
    val timetableEntries: List<PresetSlot>
)

/**
 * Exports and imports timetable presets containing ONLY subjects and their class timings
 * (never attendance sessions or holidays).
 */
object TimetablePresetHelper {

    private val TIME_REGEX = Regex("""^([01]\d|2[0-3]):[0-5]\d$""")
    private val HEX_COLOR_REGEX = Regex("""^#[0-9A-Fa-f]{6}$""")

    suspend fun exportPresetToJson(
        context: Context,
        database: AtveynDatabase,
        outputUri: Uri,
        presetName: String = "My Atveyn Timetable",
        institution: String = "College / University",
        semester: String = "Current Semester"
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val subjects = database.subjectDao().getAllSubjects().filter { !it.isArchived }
            val activeSubjectIds = subjects.map { it.id }.toSet()
            val entries = database.timetableDao().getAllEntries()
                .filter { it.isActive && it.subjectId in activeSubjectIds }

            val root = JSONObject().apply {
                put("schemaVersion", 1)
                put("type", "atveyn-timetable-preset")
                put("name", presetName)
                put("institution", institution)
                put("semester", semester)
                put("createdAt", System.currentTimeMillis())

                val subjectsArr = JSONArray()
                for (s in subjects) {
                    subjectsArr.put(
                        JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("code", s.code)
                            put("colorHex", s.colorHex)
                            put("targetThreshold", s.targetAttendancePercentage)
                        }
                    )
                }
                put("subjects", subjectsArr)

                val entriesArr = JSONArray()
                for (e in entries) {
                    entriesArr.put(
                        JSONObject().apply {
                            put("subjectId", e.subjectId)
                            put("dayOfWeek", e.dayOfWeek)
                            put("startTime", e.startTime)
                            put("endTime", e.endTime)
                            put("room", e.room)
                        }
                    )
                }
                put("timetableEntries", entriesArr)
            }

            context.contentResolver.openOutputStream(outputUri)?.use { os: OutputStream ->
                os.write(root.toString(2).toByteArray(Charsets.UTF_8))
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun fetchPresetFromUrl(urlString: String): Result<TimetablePreset> = withContext(Dispatchers.IO) {
        try {
            val url = URL(urlString)
            if (!url.protocol.equals("https", ignoreCase = true)) {
                return@withContext Result.failure(SecurityException("Only HTTPS preset URLs are supported."))
            }

            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", "Atveyn-Android-App")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                connection.disconnect()
                return@withContext Result.failure(Exception("Failed to fetch preset (HTTP $code)."))
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            connection.disconnect()

            val parsed = parsePresetJson(body)
                ?: return@withContext Result.failure(Exception("Invalid timetable preset format."))
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parsePresetJson(jsonString: String): TimetablePreset? {
        return try {
            val root = JSONObject(jsonString)
            val subjectsArr = root.optJSONArray("subjects") ?: return null
            val entriesArr = root.optJSONArray("timetableEntries") ?: return null

            val subjects = mutableListOf<PresetSubject>()
            val validSubjectIds = mutableSetOf<Long>()
            for (i in 0 until subjectsArr.length()) {
                val obj = subjectsArr.getJSONObject(i)
                val id = obj.optLong("id", (i + 1).toLong())
                val name = obj.optString("name", "").trim()
                if (name.isBlank()) continue
                val code = obj.optString("code", "").trim()
                val rawColor = obj.optString("colorHex", "#7059FE").trim()
                val colorHex = if (HEX_COLOR_REGEX.matches(rawColor)) rawColor else "#7059FE"
                val threshold = obj.optDouble("targetThreshold", 75.0).coerceIn(1.0, 100.0)
                subjects.add(PresetSubject(id, name, code, colorHex, threshold))
                validSubjectIds.add(id)
            }

            if (subjects.isEmpty()) return null

            val entries = mutableListOf<PresetSlot>()
            for (i in 0 until entriesArr.length()) {
                val obj = entriesArr.getJSONObject(i)
                val sid = obj.optLong("subjectId", -1L)
                val dow = obj.optInt("dayOfWeek", -1)
                val start = obj.optString("startTime", "").trim()
                val end = obj.optString("endTime", "").trim()
                if (sid !in validSubjectIds || dow !in 1..7) continue
                if (!TIME_REGEX.matches(start) || !TIME_REGEX.matches(end)) continue
                val room = obj.optString("room", "").trim()
                entries.add(PresetSlot(sid, dow, start, end, room))
            }

            if (entries.isEmpty()) return null

            TimetablePreset(
                id = root.optString("id", "custom-preset"),
                name = root.optString("name", "Timetable Preset").ifBlank { "Timetable Preset" },
                institution = root.optString("institution", "Community").ifBlank { "Community" },
                semester = root.optString("semester", "").trim(),
                author = root.optString("author", "community").ifBlank { "community" },
                subjects = subjects,
                timetableEntries = entries
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Applies the preset's subjects and timetable timings into Room DB.
     * Attendance sessions are NOT imported from presets.
     */
    suspend fun applyPreset(
        database: AtveynDatabase,
        preset: TimetablePreset,
        replaceExisting: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            if (replaceExisting) {
                database.classSessionDao().clearAll()
                database.timetableDao().clearAll()
                database.subjectDao().clearAll()
            }

            val idMap = mutableMapOf<Long, Long>()
            for (sub in preset.subjects) {
                val newId = database.subjectDao().insert(
                    SubjectEntity(
                        name = sub.name,
                        code = sub.code,
                        colorHex = sub.colorHex,
                        targetAttendancePercentage = sub.targetThreshold,
                        isArchived = false,
                        createdAt = System.currentTimeMillis()
                    )
                )
                idMap[sub.id] = newId
            }

            val mappedEntries = preset.timetableEntries.mapNotNull { slot ->
                val newSubjectId = idMap[slot.subjectId] ?: return@mapNotNull null
                TimetableEntryEntity(
                    subjectId = newSubjectId,
                    dayOfWeek = slot.dayOfWeek,
                    startTime = slot.startTime,
                    endTime = slot.endTime,
                    room = slot.room,
                    isActive = true
                )
            }

            if (mappedEntries.isNotEmpty()) {
                database.timetableDao().insertAll(mappedEntries)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
