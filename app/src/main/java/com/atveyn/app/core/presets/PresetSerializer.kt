package com.atveyn.app.core.presets

import android.content.Context
import android.net.Uri
import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.database.entity.TimetableEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Pure timetable preset serializer/deserializer.
 * Intentionally accepts ONLY SubjectEntity and TimetableEntryEntity lists so
 * personal attendance records, sessions, holidays, and credentials are never accessed.
 */
object PresetSerializer {

    fun buildPresetFromTimetable(
        subjects: List<SubjectEntity>,
        entries: List<TimetableEntryEntity>,
        metadata: PresetMetadata
    ): TimetablePreset {
        val activeEntries = entries.filter { it.isActive }
        val usedSubjectIds = activeEntries.map { it.subjectId }.toSet()
        // Include subjects that appear in active timetable slots (or all non-archived if none active yet)
        val exportSubjects = subjects.filter { !it.isArchived && (usedSubjectIds.isEmpty() || it.id in usedSubjectIds) }

        val keyMap = mutableMapOf<Long, String>()
        val presetSubjects = exportSubjects.mapIndexed { index, sub ->
            val key = "sub_${index + 1}"
            keyMap[sub.id] = key
            PresetSubject(
                key = key,
                name = sub.name.trim(),
                code = sub.code.trim(),
                colorHex = normalizeHexColor(sub.colorHex)
            )
        }

        val presetEntries = activeEntries.mapNotNull { entry ->
            val key = keyMap[entry.subjectId] ?: return@mapNotNull null
            PresetScheduleEntry(
                subjectKey = key,
                dayOfWeek = entry.dayOfWeek,
                startTime = entry.startTime.trim(),
                endTime = entry.endTime.trim(),
                room = entry.room.trim(),
                faculty = entry.faculty.trim(),
                classType = PresetClassType.fromString(entry.classType)
            )
        }.sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }))

        val finalMetadata = metadata.copy(
            createdAt = metadata.createdAt.ifBlank { Instant.now().toString() }
        )

        return TimetablePreset(
            schemaVersion = TimetablePreset.CURRENT_SCHEMA_VERSION,
            type = TimetablePreset.PRESET_TYPE_IDENTIFIER,
            metadata = finalMetadata,
            subjects = presetSubjects,
            schedule = presetEntries
        )
    }

    fun toJsonString(preset: TimetablePreset, prettyPrint: Boolean = true): String {
        val root = JSONObject()
        root.put("schemaVersion", preset.schemaVersion)
        root.put("type", preset.type)

        val metaObj = JSONObject().apply {
            put("title", preset.metadata.title.trim())
            put("description", preset.metadata.description.trim())
            put("institution", preset.metadata.institution.trim())
            put("course", preset.metadata.course.trim())
            put("semester", preset.metadata.semester.trim())
            put("tags", JSONArray(preset.metadata.tags.map { it.trim() }.filter { it.isNotEmpty() }))
            put("createdAt", preset.metadata.createdAt.ifBlank { Instant.now().toString() })
        }
        root.put("metadata", metaObj)

        val subjectsArr = JSONArray()
        for (sub in preset.subjects) {
            subjectsArr.put(
                JSONObject().apply {
                    put("key", sub.key.trim())
                    put("name", sub.name.trim())
                    put("code", sub.code.trim())
                    put("colorHex", normalizeHexColor(sub.colorHex))
                }
            )
        }
        root.put("subjects", subjectsArr)

        val scheduleArr = JSONArray()
        for (entry in preset.schedule) {
            scheduleArr.put(
                JSONObject().apply {
                    put("subjectKey", entry.subjectKey.trim())
                    put("dayOfWeek", entry.dayOfWeek)
                    put("startTime", entry.startTime.trim())
                    put("endTime", entry.endTime.trim())
                    if (entry.room.isNotBlank()) put("room", entry.room.trim())
                    if (entry.faculty.isNotBlank()) put("faculty", entry.faculty.trim())
                    put("classType", entry.classType.name)
                }
            )
        }
        root.put("schedule", scheduleArr)

        return if (prettyPrint) root.toString(2) else root.toString()
    }

    fun parseAndValidate(rawJson: String): Result<TimetablePreset> {
        val validation = PresetSchemaValidator.validateJsonString(rawJson)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errors.joinToString("\n")))
        }
        return try {
            val preset = parseJsonObjectUnsafe(JSONObject(rawJson))
            Result.success(preset)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseJsonObjectUnsafe(root: JSONObject): TimetablePreset {
        val metaObj = root.getJSONObject("metadata")
        val tagsArr = metaObj.optJSONArray("tags") ?: JSONArray()
        val tags = mutableListOf<String>()
        for (i in 0 until tagsArr.length()) {
            val t = tagsArr.optString(i, "").trim()
            if (t.isNotEmpty()) tags.add(t)
        }

        val metadata = PresetMetadata(
            title = metaObj.optString("title", "").trim(),
            description = metaObj.optString("description", "").trim(),
            institution = metaObj.optString("institution", "").trim(),
            course = metaObj.optString("course", "").trim(),
            semester = metaObj.optString("semester", "").trim(),
            tags = tags,
            createdAt = metaObj.optString("createdAt", "")
        )

        val subjectsArr = root.getJSONArray("subjects")
        val subjects = mutableListOf<PresetSubject>()
        for (i in 0 until subjectsArr.length()) {
            val sObj = subjectsArr.getJSONObject(i)
            subjects.add(
                PresetSubject(
                    key = sObj.getString("key").trim(),
                    name = sObj.getString("name").trim(),
                    code = sObj.optString("code", "").trim(),
                    colorHex = sObj.optString("colorHex", "#7059FE").trim()
                )
            )
        }

        val scheduleArr = root.getJSONArray("schedule")
        val schedule = mutableListOf<PresetScheduleEntry>()
        for (i in 0 until scheduleArr.length()) {
            val eObj = scheduleArr.getJSONObject(i)
            schedule.add(
                PresetScheduleEntry(
                    subjectKey = eObj.getString("subjectKey").trim(),
                    dayOfWeek = eObj.getInt("dayOfWeek"),
                    startTime = eObj.getString("startTime").trim(),
                    endTime = eObj.getString("endTime").trim(),
                    room = eObj.optString("room", "").trim(),
                    faculty = eObj.optString("faculty", "").trim(),
                    classType = PresetClassType.fromString(eObj.optString("classType", "LECTURE"))
                )
            )
        }

        return TimetablePreset(
            schemaVersion = root.optInt("schemaVersion", TimetablePreset.CURRENT_SCHEMA_VERSION),
            type = root.optString("type", TimetablePreset.PRESET_TYPE_IDENTIFIER),
            metadata = metadata,
            subjects = subjects,
            schedule = schedule
        )
    }

    suspend fun writePresetToUri(context: Context, uri: Uri, preset: TimetablePreset): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val json = toJsonString(preset, prettyPrint = true)
                val os = context.contentResolver.openOutputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open output stream"))
                os.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun readPresetFromUri(context: Context, uri: Uri): Result<TimetablePreset> =
        withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open file"))
                val raw = input.use { stream ->
                    val bytes = stream.readBytes()
                    if (bytes.size > PresetSchemaValidator.MAX_JSON_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException("File exceeds maximum allowed preset size (256 KB).")
                        )
                    }
                    String(bytes, Charsets.UTF_8)
                }
                parseAndValidate(raw)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun normalizeHexColor(raw: String): String {
        val cleaned = raw.trim()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(cleaned)) cleaned else "#7059FE"
    }
}
