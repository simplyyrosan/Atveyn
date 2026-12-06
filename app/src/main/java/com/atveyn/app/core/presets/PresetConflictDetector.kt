package com.atveyn.app.core.presets

import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.database.entity.TimetableEntryEntity
import com.atveyn.app.core.util.DateTimeUtils

object PresetConflictDetector {

    fun analyze(
        preset: TimetablePreset,
        existingSubjects: List<SubjectEntity>,
        existingEntries: List<TimetableEntryEntity>,
        mode: ApplyPresetMode
    ): PresetConflictReport {
        val conflicts = mutableListOf<PresetConflict>()
        val matchedSubjectMap = mutableMapOf<String, Long>()

        // 1. Check duplicate subjects inside preset
        val seenNames = mutableSetOf<String>()
        val seenCodes = mutableSetOf<String>()
        for (sub in preset.subjects) {
            val normName = sub.name.trim().lowercase()
            val normCode = sub.code.trim().lowercase()
            if (!seenNames.add(normName) || (normCode.isNotEmpty() && !seenCodes.add(normCode))) {
                conflicts.add(
                    PresetConflict(
                        type = PresetConflictType.DUPLICATE_SUBJECT_IN_PRESET,
                        message = "Duplicate subject in preset: '${sub.name}' (${sub.code.ifBlank { "No code" }})",
                        subjectKey = sub.key
                    )
                )
            }
        }

        // 2. Match against existing non-archived (or all) local subjects
        val activeSubjects = existingSubjects.filter { !it.isArchived }
        for (sub in preset.subjects) {
            val normName = sub.name.trim().lowercase()
            val normCode = sub.code.trim().lowercase()

            val byName = activeSubjects.firstOrNull { it.name.trim().lowercase() == normName }
            val byCode = if (normCode.isNotEmpty()) {
                activeSubjects.firstOrNull { it.code.trim().lowercase() == normCode }
            } else {
                null
            }

            when {
                byName != null && byCode != null && byName.id == byCode.id -> {
                    matchedSubjectMap[sub.key] = byName.id
                    conflicts.add(
                        PresetConflict(
                            type = PresetConflictType.MATCHING_EXISTING_SUBJECT,
                            message = "Matches existing subject '${byName.name}' (${byName.code}).",
                            subjectKey = sub.key,
                            existingSubjectId = byName.id
                        )
                    )
                }
                byName != null -> {
                    matchedSubjectMap[sub.key] = byName.id
                    val existingCode = byName.code.trim()
                    if (existingCode.isNotEmpty() && normCode.isNotEmpty() && !existingCode.equals(sub.code.trim(), ignoreCase = true)) {
                        conflicts.add(
                            PresetConflict(
                                type = PresetConflictType.SUBJECT_CODE_CONFLICT,
                                message = "Subject '${sub.name}' already exists with code '$existingCode' (preset has '${sub.code}').",
                                subjectKey = sub.key,
                                existingSubjectId = byName.id
                            )
                        )
                    } else {
                        conflicts.add(
                            PresetConflict(
                                type = PresetConflictType.MATCHING_EXISTING_SUBJECT,
                                message = "Matches existing subject by name '${byName.name}'.",
                                subjectKey = sub.key,
                                existingSubjectId = byName.id
                            )
                        )
                    }
                }
                byCode != null -> {
                    matchedSubjectMap[sub.key] = byCode.id
                    conflicts.add(
                        PresetConflict(
                            type = PresetConflictType.SUBJECT_CODE_CONFLICT,
                            message = "Subject code '${sub.code}' is already used by '${byCode.name}' (preset names it '${sub.name}').",
                            subjectKey = sub.key,
                            existingSubjectId = byCode.id
                        )
                    )
                }
            }
        }

        // 3. Check overlaps inside preset itself
        val presetByDay = preset.schedule.groupBy { it.dayOfWeek }
        for ((day, entries) in presetByDay) {
            for (i in entries.indices) {
                for (j in i + 1 until entries.size) {
                    val a = entries[i]
                    val b = entries[j]
                    if (timesOverlap(a.startTime, a.endTime, b.startTime, b.endTime)) {
                        conflicts.add(
                            PresetConflict(
                                type = PresetConflictType.OVERLAPPING_WITHIN_PRESET,
                                message = "Overlapping slots inside preset on ${DateTimeUtils.dayOfWeekName(day)}: ${a.startTime}-${a.endTime} & ${b.startTime}-${b.endTime}.",
                                dayOfWeek = day,
                                timeRange = "${a.startTime}-${a.endTime}"
                            )
                        )
                    }
                }
            }
        }

        // 4. In MERGE mode, check duplicate timetable entries and overlaps against existing active schedule
        if (mode == ApplyPresetMode.MERGE) {
            val activeEntries = existingEntries.filter { it.isActive }
            for (incoming in preset.schedule) {
                val matchedId = matchedSubjectMap[incoming.subjectKey]
                val sameDayExisting = activeEntries.filter { it.dayOfWeek == incoming.dayOfWeek }

                for (existing in sameDayExisting) {
                    val isSameSubject = matchedId != null && existing.subjectId == matchedId
                    if (isSameSubject &&
                        existing.startTime == incoming.startTime &&
                        existing.endTime == incoming.endTime
                    ) {
                        conflicts.add(
                            PresetConflict(
                                type = PresetConflictType.DUPLICATE_TIMETABLE_ENTRY,
                                message = "Duplicate entry on ${DateTimeUtils.dayOfWeekName(incoming.dayOfWeek)} (${incoming.startTime}-${incoming.endTime}) already exists.",
                                subjectKey = incoming.subjectKey,
                                dayOfWeek = incoming.dayOfWeek,
                                timeRange = "${incoming.startTime}-${incoming.endTime}"
                            )
                        )
                    } else if (timesOverlap(incoming.startTime, incoming.endTime, existing.startTime, existing.endTime)) {
                        val subName = preset.subjects.firstOrNull { it.key == incoming.subjectKey }?.name ?: incoming.subjectKey
                        conflicts.add(
                            PresetConflict(
                                type = PresetConflictType.OVERLAPPING_WITH_EXISTING,
                                message = "'$subName' (${incoming.startTime}-${incoming.endTime}) overlaps with an existing class (${existing.startTime}-${existing.endTime}) on ${DateTimeUtils.dayOfWeekName(incoming.dayOfWeek)}.",
                                subjectKey = incoming.subjectKey,
                                dayOfWeek = incoming.dayOfWeek,
                                timeRange = "${incoming.startTime}-${incoming.endTime}"
                            )
                        )
                    }
                }
            }
        }

        return PresetConflictReport(
            conflicts = conflicts,
            matchedSubjectMap = matchedSubjectMap
        )
    }

    fun timesOverlap(startA: String, endA: String, startB: String, endB: String): Boolean {
        return try {
            val s1 = DateTimeUtils.parseTime(startA)
            val e1 = DateTimeUtils.parseTime(endA)
            val s2 = DateTimeUtils.parseTime(startB)
            val e2 = DateTimeUtils.parseTime(endB)
            s1.isBefore(e2) && s2.isBefore(e1)
        } catch (e: Exception) {
            false
        }
    }
}
