package com.atveyn.app.core.presets

import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.database.entity.TimetableEntryEntity
import com.atveyn.app.domain.repository.AttendanceRepository
import com.atveyn.app.domain.repository.SettingsRepository
import com.atveyn.app.domain.repository.SubjectRepository
import com.atveyn.app.domain.repository.TimetableRepository
import com.atveyn.app.domain.usecase.ReconcileScheduleUseCase
import javax.inject.Inject

data class ApplyPresetResult(
    val subjectsLinkedOrCreated: Int,
    val entriesAdded: Int,
    val entriesSkipped: Int
)

class ApplyPresetUseCase internal constructor(
    private val subjectRepository: SubjectRepository,
    private val timetableRepository: TimetableRepository,
    private val attendanceRepository: AttendanceRepository,
    private val settingsRepository: SettingsRepository,
    private val reconcileAction: suspend () -> Unit
) {
    @Inject
    constructor(
        subjectRepository: SubjectRepository,
        timetableRepository: TimetableRepository,
        attendanceRepository: AttendanceRepository,
        settingsRepository: SettingsRepository,
        reconcileScheduleUseCase: ReconcileScheduleUseCase
    ) : this(
        subjectRepository = subjectRepository,
        timetableRepository = timetableRepository,
        attendanceRepository = attendanceRepository,
        settingsRepository = settingsRepository,
        reconcileAction = { reconcileScheduleUseCase.invoke() }
    )
    /**
     * Applies a validated [TimetablePreset] in either REPLACE or MERGE mode.
     * Attendance records (class_sessions) are NEVER overwritten or deleted.
     */
    suspend operator fun invoke(
        preset: TimetablePreset,
        mode: ApplyPresetMode,
        overlapResolution: OverlapResolution = OverlapResolution.SKIP_CONFLICTING,
        subjectResolution: SubjectConflictResolution = SubjectConflictResolution.USE_EXISTING_SUBJECT
    ): Result<ApplyPresetResult> {
        val validation = PresetSchemaValidator.validateModel(preset)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errors.joinToString("\n")))
        }

        val existingSubjects = subjectRepository.getAllSubjectsSync()
        val existingEntries = timetableRepository.getAllEntriesSync()
        val settings = settingsRepository.getSettingsSync()
        val conflictReport = PresetConflictDetector.analyze(preset, existingSubjects, existingEntries, mode)

        // 1. Resolve or create subjects cleanly (without deleting existing subjects or attendance!)
        val resolvedSubjectIdMap = mutableMapOf<String, Long>()
        var createdOrLinked = 0

        for (sub in preset.subjects) {
            val matchedId = conflictReport.matchedSubjectMap[sub.key]
            val existing = existingSubjects.firstOrNull { it.id == matchedId }

            if (existing != null && subjectResolution != SubjectConflictResolution.CREATE_NEW_SUBJECT) {
                // Reuse existing subject so historical attendance links remain intact
                if (existing.isArchived) {
                    subjectRepository.setArchived(existing.id, false)
                }
                if (subjectResolution == SubjectConflictResolution.UPDATE_EXISTING_CODE && sub.code.isNotBlank()) {
                    subjectRepository.updateSubject(existing.copy(code = sub.code))
                }
                resolvedSubjectIdMap[sub.key] = existing.id
                createdOrLinked++
            } else {
                // Check if another resolved preset subject in this same run already created same name+code (duplicate inside preset)
                val duplicateInBatch = preset.subjects.firstOrNull {
                    it.key != sub.key &&
                        resolvedSubjectIdMap.containsKey(it.key) &&
                        it.name.trim().equals(sub.name.trim(), ignoreCase = true)
                }
                if (duplicateInBatch != null && subjectResolution != SubjectConflictResolution.CREATE_NEW_SUBJECT) {
                    resolvedSubjectIdMap[sub.key] = resolvedSubjectIdMap.getValue(duplicateInBatch.key)
                } else {
                    val newId = subjectRepository.saveSubject(
                        SubjectEntity(
                            name = sub.name.trim(),
                            code = sub.code.trim(),
                            colorHex = sub.colorHex,
                            targetAttendancePercentage = settings.defaultThreshold
                        )
                    )
                    resolvedSubjectIdMap[sub.key] = newId
                    createdOrLinked++
                }
            }
        }

        // 2. If REPLACE mode, clear only active timetable_entries (class_sessions attendance history is preserved!)
        if (mode == ApplyPresetMode.REPLACE) {
            timetableRepository.clearAll()
        }

        // 3. Build active schedule baseline for duplicate & overlap filtering
        val baselineEntries = if (mode == ApplyPresetMode.REPLACE) {
            mutableListOf()
        } else {
            existingEntries.filter { it.isActive }.toMutableList()
        }

        val entriesToInsert = mutableListOf<TimetableEntryEntity>()
        var skipped = 0

        for (item in preset.schedule) {
            val targetSubjectId = resolvedSubjectIdMap[item.subjectKey] ?: continue

            // Always skip exact duplicates
            val isDuplicate = baselineEntries.any {
                it.subjectId == targetSubjectId &&
                    it.dayOfWeek == item.dayOfWeek &&
                    it.startTime == item.startTime &&
                    it.endTime == item.endTime
            }
            if (isDuplicate) {
                skipped++
                continue
            }

            // Handle overlaps according to user selection
            val hasOverlap = baselineEntries.any {
                it.dayOfWeek == item.dayOfWeek &&
                    PresetConflictDetector.timesOverlap(it.startTime, it.endTime, item.startTime, item.endTime)
            }
            if (hasOverlap && overlapResolution == OverlapResolution.SKIP_CONFLICTING) {
                skipped++
                continue
            }

            val newEntry = TimetableEntryEntity(
                subjectId = targetSubjectId,
                dayOfWeek = item.dayOfWeek,
                startTime = item.startTime,
                endTime = item.endTime,
                room = item.room,
                faculty = item.faculty,
                classType = item.classType.name,
                isActive = true
            )
            entriesToInsert.add(newEntry)
            baselineEntries.add(newEntry)
        }

        if (entriesToInsert.isNotEmpty()) {
            timetableRepository.saveEntries(entriesToInsert)
        }

        // 4. Deduplicate & reconcile today's sessions + class-end alarms without overwriting existing attendance
        timetableRepository.removeDuplicateEntries()
        reconcileAction()

        return Result.success(
            ApplyPresetResult(
                subjectsLinkedOrCreated = createdOrLinked,
                entriesAdded = entriesToInsert.size,
                entriesSkipped = skipped
            )
        )
    }
}
