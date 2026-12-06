package com.atveyn.app.core.presets

enum class PresetClassType(val label: String) {
    LECTURE("Lecture"),
    PRACTICAL("Practical"),
    TUTORIAL("Tutorial"),
    LAB("Lab");

    companion object {
        fun fromString(raw: String?): PresetClassType {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LECTURE
        }
    }
}

data class PresetMetadata(
    val title: String,
    val description: String = "",
    val institution: String,
    val course: String,
    val semester: String,
    val tags: List<String> = emptyList(),
    val createdAt: String = ""
)

data class PresetSubject(
    val key: String,
    val name: String,
    val code: String,
    val colorHex: String = "#7059FE"
)

data class PresetScheduleEntry(
    val subjectKey: String,
    val dayOfWeek: Int, // 1 = Monday ... 7 = Sunday
    val startTime: String, // "HH:mm"
    val endTime: String,   // "HH:mm"
    val room: String = "",
    val faculty: String = "",
    val classType: PresetClassType = PresetClassType.LECTURE
)

data class TimetablePreset(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val type: String = PRESET_TYPE_IDENTIFIER,
    val metadata: PresetMetadata,
    val subjects: List<PresetSubject>,
    val schedule: List<PresetScheduleEntry>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val PRESET_TYPE_IDENTIFIER = "atveyn_timetable_preset"
    }
}

data class CommunityPresetSummary(
    val id: String,
    val title: String,
    val description: String,
    val institution: String,
    val course: String,
    val semester: String,
    val tags: List<String>,
    val creatorName: String,
    val downloadCount: Int,
    val createdAt: String,
    val updatedAt: String,
    val subjectCount: Int = 0,
    val entryCount: Int = 0
)

data class CommunityPresetDetail(
    val summary: CommunityPresetSummary,
    val preset: TimetablePreset
)

enum class ApplyPresetMode {
    REPLACE,
    MERGE
}

enum class PresetConflictType {
    DUPLICATE_SUBJECT_IN_PRESET,
    MATCHING_EXISTING_SUBJECT,
    SUBJECT_CODE_CONFLICT,
    DUPLICATE_TIMETABLE_ENTRY,
    OVERLAPPING_WITH_EXISTING,
    OVERLAPPING_WITHIN_PRESET
}

enum class OverlapResolution {
    SKIP_CONFLICTING,
    KEEP_BOTH
}

enum class SubjectConflictResolution {
    USE_EXISTING_SUBJECT,
    UPDATE_EXISTING_CODE,
    CREATE_NEW_SUBJECT
}

data class PresetConflict(
    val type: PresetConflictType,
    val message: String,
    val subjectKey: String? = null,
    val existingSubjectId: Long? = null,
    val dayOfWeek: Int? = null,
    val timeRange: String? = null
)

data class PresetConflictReport(
    val conflicts: List<PresetConflict>,
    val matchedSubjectMap: Map<String, Long> // preset subjectKey -> existing subjectId
) {
    val hasConflicts: Boolean get() = conflicts.isNotEmpty()
    val hasOverlaps: Boolean
        get() = conflicts.any {
            it.type == PresetConflictType.OVERLAPPING_WITH_EXISTING ||
                it.type == PresetConflictType.OVERLAPPING_WITHIN_PRESET
        }
    val hasCodeConflicts: Boolean
        get() = conflicts.any { it.type == PresetConflictType.SUBJECT_CODE_CONFLICT }
}
