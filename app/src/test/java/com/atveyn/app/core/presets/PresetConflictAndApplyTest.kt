package com.atveyn.app.core.presets

import com.atveyn.app.core.database.entity.AppSettingsEntity
import com.atveyn.app.core.database.entity.ClassSessionEntity
import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.database.entity.TimetableEntryEntity
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.domain.repository.AttendanceRepository
import com.atveyn.app.domain.repository.SettingsRepository
import com.atveyn.app.domain.repository.SubjectRepository
import com.atveyn.app.domain.repository.TimetableRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetConflictAndApplyTest {

    private class InMemorySubjectRepo(initial: List<SubjectEntity> = emptyList()) : SubjectRepository {
        val list = initial.toMutableList()
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun getActiveSubjects(): Flow<List<SubjectEntity>> = flowOf(list.filter { !it.isArchived })
        override fun getAllSubjects(): Flow<List<SubjectEntity>> = flowOf(list)
        override fun getSubjectById(id: Long): Flow<SubjectEntity?> = flowOf(list.find { it.id == id })
        override suspend fun getSubjectByIdSync(id: Long) = list.find { it.id == id }
        override suspend fun findExistingSubject(name: String, code: String) =
            list.firstOrNull { it.name.equals(name, true) || (code.isNotEmpty() && it.code.equals(code, true)) }

        override suspend fun saveSubject(subject: SubjectEntity): Long {
            val id = if (subject.id == 0L) nextId++ else subject.id
            list.add(subject.copy(id = id))
            return id
        }

        override suspend fun saveSubjects(subjects: List<SubjectEntity>) = subjects.map { saveSubject(it) }
        override suspend fun updateSubject(subject: SubjectEntity) {
            val idx = list.indexOfFirst { it.id == subject.id }
            if (idx >= 0) list[idx] = subject
        }

        override suspend fun setArchived(id: Long, isArchived: Boolean) {
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) list[idx] = list[idx].copy(isArchived = isArchived)
        }

        override suspend fun deleteSubject(subject: SubjectEntity) { list.remove(subject) }
        override suspend fun getAllSubjectsSync() = list.toList()
        override suspend fun clearAll() = list.clear()
    }

    private class InMemoryTimetableRepo(initial: List<TimetableEntryEntity> = emptyList()) : TimetableRepository {
        val entries = initial.toMutableList()
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun getAllActiveEntries(): Flow<List<TimetableEntryEntity>> = flowOf(entries.filter { it.isActive })
        override fun getEntriesForDay(dayOfWeek: Int): Flow<List<TimetableEntryEntity>> =
            flowOf(entries.filter { it.dayOfWeek == dayOfWeek && it.isActive })

        override suspend fun getEntriesForDaySync(dayOfWeek: Int) =
            entries.filter { it.dayOfWeek == dayOfWeek && it.isActive }

        override suspend fun saveEntry(entry: TimetableEntryEntity): Long {
            val id = if (entry.id == 0L) nextId++ else entry.id
            entries.add(entry.copy(id = id))
            return id
        }

        override suspend fun saveEntries(entries: List<TimetableEntryEntity>) = entries.map { saveEntry(it) }
        override suspend fun updateEntry(entry: TimetableEntryEntity) {
            val idx = entries.indexOfFirst { it.id == entry.id }
            if (idx >= 0) entries[idx] = entry
        }

        override suspend fun deleteEntry(id: Long) { entries.removeAll { it.id == id } }
        override suspend fun removeDuplicateEntries() {
            val unique = entries.distinctBy { Triple(it.dayOfWeek, it.startTime, it.subjectId) }
            entries.clear()
            entries.addAll(unique)
        }

        override suspend fun getAllEntriesSync() = entries.toList()
        override suspend fun clearAll() = entries.clear()
    }

    private class InMemoryAttendanceRepo(initial: List<ClassSessionEntity> = emptyList()) : AttendanceRepository {
        val sessions = initial.toMutableList()
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun getAllSessions(): Flow<List<ClassSessionEntity>> = flowOf(sessions)
        override fun getSessionsForDate(date: String) = flowOf(sessions.filter { it.date == date })
        override suspend fun getSessionsForDateSync(date: String) = sessions.filter { it.date == date }
        override fun getSessionsForSubject(subjectId: Long) = flowOf(sessions.filter { it.subjectId == subjectId })
        override suspend fun getSessionsForSubjectSync(subjectId: Long) = sessions.filter { it.subjectId == subjectId }
        override fun getSessionsBetweenDates(startDate: String, endDate: String) = flowOf(sessions)
        override suspend fun getSessionsBetweenDatesSync(startDate: String, endDate: String) = sessions.toList()
        override fun getPendingSessions() = flowOf(sessions.filter { it.status == SessionStatus.PENDING })
        override suspend fun getPendingSessionsSync() = sessions.filter { it.status == SessionStatus.PENDING }
        override fun getSessionById(id: Long) = flowOf(sessions.find { it.id == id })
        override suspend fun getSessionByIdSync(id: Long) = sessions.find { it.id == id }
        override suspend fun saveSession(session: ClassSessionEntity): Long {
            val id = if (session.id == 0L) nextId++ else session.id
            sessions.add(session.copy(id = id))
            return id
        }
        override suspend fun saveSessions(sessions: List<ClassSessionEntity>) = sessions.map { saveSession(it) }
        override suspend fun updateStatus(id: Long, status: SessionStatus) {}
        override suspend fun updateSession(session: ClassSessionEntity) {}
        override suspend fun deleteSession(id: Long) {}
        override suspend fun findExistingScheduledSession(subjectId: Long, date: String, startTime: String) =
            sessions.firstOrNull { it.subjectId == subjectId && it.date == date && it.startTime == startTime }
        override suspend fun getAllSessionsSync() = sessions.toList()
        override suspend fun getSessionByTimetableEntryAndDate(entryId: Long, date: String) =
            sessions.firstOrNull { it.timetableEntryId == entryId && it.date == date }
        override suspend fun deletePendingSessionsForTimetableEntry(entryId: Long) {}
        override suspend fun deleteOrphanedPendingSessions(date: String, activeEntryIds: List<Long>) {}
        override suspend fun deleteAllPendingScheduledSessionsForDate(date: String) {}
        override suspend fun removeDuplicateSessions() {}
        override suspend fun deleteFuturePendingSessions(todayDate: String) {}
        override suspend fun clearAll() = sessions.clear()
    }

    @Test
    fun `conflict detector identifies subject code conflict and overlap in MERGE mode`() {
        val existingSubjects = listOf(
            SubjectEntity(id = 1, name = "Circuit Theory", code = "EET2111")
        )
        val existingEntries = listOf(
            TimetableEntryEntity(id = 10, subjectId = 1, dayOfWeek = 1, startTime = "10:00", endTime = "11:00")
        )

        val preset = TimetablePreset(
            metadata = PresetMetadata(title = "Test", institution = "ITER", course = "ECE", semester = "Sem 3"),
            subjects = listOf(
                PresetSubject(key = "sub_1", name = "Circuit Theory", code = "EE9999"),
                PresetSubject(key = "sub_2", name = "PSD Lab", code = "EET2081")
            ),
            schedule = listOf(
                PresetScheduleEntry(subjectKey = "sub_1", dayOfWeek = 1, startTime = "10:00", endTime = "11:00"),
                PresetScheduleEntry(subjectKey = "sub_2", dayOfWeek = 1, startTime = "10:30", endTime = "12:30", classType = PresetClassType.LAB)
            )
        )

        val report = PresetConflictDetector.analyze(preset, existingSubjects, existingEntries, ApplyPresetMode.MERGE)
        assertTrue(report.hasConflicts)
        assertTrue(report.hasCodeConflicts)
        assertTrue(report.hasOverlaps)
        assertTrue(report.conflicts.any { it.type == PresetConflictType.DUPLICATE_TIMETABLE_ENTRY })
        assertTrue(report.conflicts.any { it.type == PresetConflictType.OVERLAPPING_WITH_EXISTING })
    }

    @Test
    fun `apply preset in REPLACE and MERGE modes preserves existing attendance records`() = runBlocking {
        val pastPresentSession = ClassSessionEntity(
            id = 500L,
            subjectId = 1L,
            timetableEntryId = 10L,
            date = "2026-10-15",
            startTime = "09:00",
            endTime = "10:00",
            status = SessionStatus.PRESENT
        )

        val subjectRepo = InMemorySubjectRepo(
            listOf(SubjectEntity(id = 1L, name = "Circuit Theory", code = "EET2111"))
        )
        val timetableRepo = InMemoryTimetableRepo(
            listOf(TimetableEntryEntity(id = 10L, subjectId = 1L, dayOfWeek = 1, startTime = "09:00", endTime = "10:00"))
        )
        val attendanceRepo = InMemoryAttendanceRepo(listOf(pastPresentSession))
        val settingsRepo = object : SettingsRepository {
            override fun getSettings(): Flow<AppSettingsEntity> = flowOf(AppSettingsEntity())
            override suspend fun getSettingsSync() = AppSettingsEntity()
            override suspend fun updateSettings(settings: AppSettingsEntity) {}
            override suspend fun setDefaultThreshold(threshold: Double) {}
            override suspend fun setNotificationsEnabled(enabled: Boolean) {}
            override suspend fun setReminderDelayMinutes(minutes: Int) {}
            override suspend fun setThemeMode(themeMode: String) {}
            override suspend fun setSemesterDates(startDate: String?, endDate: String?) {}
            override suspend fun setOnboardingCompleted(completed: Boolean) {}
        }

        // Verify REPLACE behavior on repositories directly: clearing timetable entries leaves attendance untouched
        val preset = TimetablePreset(
            metadata = PresetMetadata(title = "New Sem", institution = "ITER", course = "ECE", semester = "Sem 4"),
            subjects = listOf(
                PresetSubject(key = "sub_1", name = "Circuit Theory", code = "EET2111"),
                PresetSubject(key = "sub_2", name = "SCWP 1", code = "MTH4087")
            ),
            schedule = listOf(
                PresetScheduleEntry(subjectKey = "sub_2", dayOfWeek = 4, startTime = "11:00", endTime = "12:00"),
                PresetScheduleEntry(subjectKey = "sub_1", dayOfWeek = 4, startTime = "12:00", endTime = "13:00")
            )
        )

        var reconciledCount = 0
        val useCase = ApplyPresetUseCase(
            subjectRepository = subjectRepo,
            timetableRepository = timetableRepo,
            attendanceRepository = attendanceRepo,
            settingsRepository = settingsRepo,
            reconcileAction = { reconciledCount++ }
        )

        val mergeResult = useCase(preset, ApplyPresetMode.MERGE, OverlapResolution.SKIP_CONFLICTING)
        assertTrue(mergeResult.isSuccess)
        assertEquals(2, mergeResult.getOrNull()?.entriesAdded)
        assertEquals(1, reconciledCount)
        // Old entry 10 + 2 new = 3 entries in MERGE mode
        assertEquals(3, timetableRepo.entries.size)
        // Attendance record 500 MUST remain intact!
        assertTrue(attendanceRepo.sessions.any { it.id == 500L && it.status == SessionStatus.PRESENT })

        val replaceResult = useCase(preset, ApplyPresetMode.REPLACE)
        assertTrue(replaceResult.isSuccess)
        assertEquals(2, mergeResult.getOrNull()?.entriesAdded)
        assertEquals(2, reconciledCount)
        assertEquals(2, timetableRepo.entries.size)
        // Attendance record 500 STILL untouched after REPLACE!
        assertTrue(attendanceRepo.sessions.any { it.id == 500L && it.status == SessionStatus.PRESENT })
    }
}
