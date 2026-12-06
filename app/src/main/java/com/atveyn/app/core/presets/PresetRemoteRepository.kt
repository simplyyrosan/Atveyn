package com.atveyn.app.core.presets

import com.atveyn.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

enum class PresetSortOrder {
    POPULAR,
    NEWEST
}

@Singleton
class PresetRemoteRepository @Inject constructor() {

    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val supabaseAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val webBaseUrl: String
        get() = BuildConfig.PRESETS_WEB_BASE_URL.trim().trimEnd('/')

    fun isBackendConfigured(): Boolean {
        return supabaseUrl.startsWith("https://") && supabaseAnonKey.isNotBlank()
    }

    fun buildPresetWebUrl(presetId: String): String = "$webBaseUrl/preset/$presetId"

    fun buildWebPresetsGalleryUrl(): String = "$webBaseUrl/presets"

    fun buildWebUploadUrl(): String = "$webBaseUrl/presets/upload"

    suspend fun fetchPublishedPresets(
        query: String = "",
        institution: String = "",
        course: String = "",
        semester: String = "",
        sortOrder: PresetSortOrder = PresetSortOrder.POPULAR
    ): Result<List<CommunityPresetSummary>> = withContext(Dispatchers.IO) {
        if (!isBackendConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Community backend is not configured yet. Configure SUPABASE_URL and SUPABASE_ANON_KEY or browse presets on the web."
                )
            )
        }

        try {
            val params = mutableListOf<String>()
            params.add("select=id,title,description,institution,course,semester,tags,creator_name,download_count,created_at,updated_at,preset_subjects(count),preset_schedule_entries(count)")
            params.add("status=eq.published")

            if (query.isNotBlank()) {
                val safeQ = encodeIlike(query)
                params.add("or=(title.ilike.*$safeQ*,institution.ilike.*$safeQ*,course.ilike.*$safeQ*)")
            }
            if (institution.isNotBlank()) {
                params.add("institution=ilike.*${encodeIlike(institution)}*")
            }
            if (course.isNotBlank()) {
                params.add("course=ilike.*${encodeIlike(course)}*")
            }
            if (semester.isNotBlank()) {
                params.add("semester=eq.${urlEncode(semester.trim())}")
            }

            val orderClause = when (sortOrder) {
                PresetSortOrder.POPULAR -> "download_count.desc,created_at.desc"
                PresetSortOrder.NEWEST -> "created_at.desc"
            }
            params.add("order=$orderClause")
            params.add("limit=50")

            val endpoint = "$supabaseUrl/rest/v1/presets?${params.joinToString("&")}"
            val response = executeGet(endpoint)
            val arr = JSONArray(response)
            val list = mutableListOf<CommunityPresetSummary>()
            for (i in 0 until arr.length()) {
                list.add(parseSummaryJson(arr.getJSONObject(i)))
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPresetDetail(presetId: String): Result<CommunityPresetDetail> = withContext(Dispatchers.IO) {
        if (!isBackendConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Community backend is not configured. Please set SUPABASE_URL and SUPABASE_ANON_KEY, or import the preset JSON file locally."
                )
            )
        }

        val cleanId = presetId.trim()
        if (!Regex("^[0-9a-fA-F-]{32,36}$").matches(cleanId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid preset ID format."))
        }

        try {
            val endpoint = "$supabaseUrl/rest/v1/presets?id=eq.$cleanId&status=eq.published&select=*,preset_subjects(*),preset_schedule_entries(*)"
            val response = executeGet(endpoint)
            val arr = JSONArray(response)
            if (arr.length() == 0) {
                return@withContext Result.failure(IllegalStateException("Preset not found or no longer published."))
            }

            val row = arr.getJSONObject(0)
            val summary = parseSummaryJson(row)

            val subjectsArr = row.optJSONArray("preset_subjects") ?: JSONArray()
            val subjects = mutableListOf<PresetSubject>()
            for (i in 0 until subjectsArr.length()) {
                val s = subjectsArr.getJSONObject(i)
                subjects.add(
                    PresetSubject(
                        key = s.getString("subject_key"),
                        name = s.getString("name"),
                        code = s.optString("code", ""),
                        colorHex = s.optString("color_hex", "#7059FE")
                    )
                )
            }

            val entriesArr = row.optJSONArray("preset_schedule_entries") ?: JSONArray()
            val schedule = mutableListOf<PresetScheduleEntry>()
            for (i in 0 until entriesArr.length()) {
                val e = entriesArr.getJSONObject(i)
                schedule.add(
                    PresetScheduleEntry(
                        subjectKey = e.getString("subject_key"),
                        dayOfWeek = e.getInt("day_of_week"),
                        startTime = e.getString("start_time").take(5),
                        endTime = e.getString("end_time").take(5),
                        room = e.optString("room", ""),
                        faculty = e.optString("faculty", ""),
                        classType = PresetClassType.fromString(e.optString("class_type", "LECTURE"))
                    )
                )
            }

            val preset = TimetablePreset(
                schemaVersion = row.optInt("schema_version", TimetablePreset.CURRENT_SCHEMA_VERSION),
                type = TimetablePreset.PRESET_TYPE_IDENTIFIER,
                metadata = PresetMetadata(
                    title = summary.title,
                    description = summary.description,
                    institution = summary.institution,
                    course = summary.course,
                    semester = summary.semester,
                    tags = summary.tags,
                    createdAt = summary.createdAt
                ),
                subjects = subjects,
                schedule = schedule.sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }))
            )

            val validation = PresetSchemaValidator.validateModel(preset)
            if (!validation.isValid) {
                return@withContext Result.failure(
                    IllegalStateException("Remote preset failed validation: ${validation.errors.joinToString("; ")}")
                )
            }

            Result.success(CommunityPresetDetail(summary = summary, preset = preset))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordDownload(presetId: String) = withContext(Dispatchers.IO) {
        if (!isBackendConfigured()) return@withContext
        try {
            val endpoint = "$supabaseUrl/rest/v1/rpc/increment_preset_download"
            val body = JSONObject().put("preset_uuid", presetId).toString()
            executePost(endpoint, body, bearerToken = null)
        } catch (_: Exception) {
            // Non-fatal analytics counter failure should never block local apply
        }
    }

    suspend fun publishPresetDirect(
        preset: TimetablePreset,
        userAccessToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isBackendConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase backend URL/Key not configured."))
        }
        val validation = PresetSchemaValidator.validateModel(preset)
        if (!validation.isValid) {
            return@withContext Result.failure(IllegalArgumentException(validation.errors.joinToString("\n")))
        }
        try {
            val endpoint = "$supabaseUrl/functions/v1/publish-preset"
            val payload = PresetSerializer.toJsonString(preset, prettyPrint = false)
            val responseText = executePost(endpoint, payload, bearerToken = userAccessToken)
            val json = JSONObject(responseText)
            val createdId = json.optString("id", "")
            if (createdId.isBlank()) {
                Result.failure(IllegalStateException(json.optString("error", "Upload failed")))
            } else {
                Result.success(createdId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseSummaryJson(row: JSONObject): CommunityPresetSummary {
        val tagsArr = row.optJSONArray("tags") ?: JSONArray()
        val tags = mutableListOf<String>()
        for (i in 0 until tagsArr.length()) {
            val t = tagsArr.optString(i, "").trim()
            if (t.isNotEmpty()) tags.add(t)
        }

        val subjectsArr = row.optJSONArray("preset_subjects")
        val entriesArr = row.optJSONArray("preset_schedule_entries")
        val subCount = extractCount(subjectsArr)
        val entryCount = extractCount(entriesArr)

        return CommunityPresetSummary(
            id = row.getString("id"),
            title = row.getString("title"),
            description = row.optString("description", ""),
            institution = row.optString("institution", ""),
            course = row.optString("course", ""),
            semester = row.optString("semester", ""),
            tags = tags,
            creatorName = row.optString("creator_name", "Community Student"),
            downloadCount = row.optInt("download_count", 0),
            createdAt = row.optString("created_at", ""),
            updatedAt = row.optString("updated_at", ""),
            subjectCount = subCount,
            entryCount = entryCount
        )
    }

    private fun extractCount(arr: JSONArray?): Int {
        if (arr == null || arr.length() == 0) return 0
        val first = arr.optJSONObject(0)
        return if (first != null && first.has("count")) first.optInt("count", 0) else arr.length()
    }

    private fun executeGet(endpoint: String): String {
        val url = URL(endpoint)
        if (!url.protocol.equals("https", ignoreCase = true)) {
            throw SecurityException("HTTPS required")
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("apikey", supabaseAnonKey)
            setRequestProperty("Authorization", "Bearer $supabaseAnonKey")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                throw IllegalStateException("Server error HTTP $code: $body")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun executePost(endpoint: String, jsonBody: String, bearerToken: String?): String {
        val url = URL(endpoint)
        if (!url.protocol.equals("https", ignoreCase = true)) {
            throw SecurityException("HTTPS required")
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("apikey", supabaseAnonKey)
            setRequestProperty("Authorization", "Bearer ${bearerToken ?: supabaseAnonKey}")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                throw IllegalStateException("Server error HTTP $code: $body")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun encodeIlike(raw: String): String {
        val stripped = raw.trim().replace("*", "").replace(",", " ")
        return urlEncode(stripped)
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
