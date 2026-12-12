package com.atveyn.app.domain.usecase

import com.atveyn.app.core.database.entity.ClassSessionEntity
import com.atveyn.app.core.database.entity.HolidayEntity
import com.atveyn.app.core.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakCalculationTest {

    private val useCase = CalculateAttendanceUseCase()

    private fun session(date: LocalDate, status: SessionStatus) = ClassSessionEntity(
        subjectId = 1L,
        date = date.toString(),
        startTime = "09:00",
        endTime = "10:00",
        status = status
    )

    @Test
    fun `streak bridges across Sundays and holidays without breaking`() {
        // Monday 2026-12-14 -> Sunday 2026-12-13 -> Saturday 2026-12-12 (Holiday) -> Friday 2026-12-11
        val monday = LocalDate.of(2026, 12, 14)
        val friday = LocalDate.of(2026, 12, 11)
        val saturdayHoliday = LocalDate.of(2026, 12, 12)

        val sessions = listOf(
            session(friday, SessionStatus.PRESENT),
            session(monday, SessionStatus.PRESENT)
        )
        val holidays = listOf(
            HolidayEntity(date = saturdayHoliday.toString(), name = "Holiday")
        )

        val streak = useCase.calculateStreak(sessions, holidays, today = monday)
        assertEquals(2, streak.currentStreak)
        assertEquals(2, streak.bestStreak)
        assertTrue(streak.isActiveToday)
    }

    @Test
    fun `absent breaks current streak while preserving best streak`() {
        val mon = LocalDate.of(2026, 12, 14)
        val tue = LocalDate.of(2026, 12, 15)
        val wed = LocalDate.of(2026, 12, 16)
        val thu = LocalDate.of(2026, 12, 17)

        val sessions = listOf(
            session(mon, SessionStatus.PRESENT),
            session(tue, SessionStatus.PRESENT),
            session(wed, SessionStatus.ABSENT),
            session(thu, SessionStatus.PENDING)
        )

        val streak = useCase.calculateStreak(sessions, emptyList(), today = thu)
        assertEquals(0, streak.currentStreak)
        assertEquals(2, streak.bestStreak)
        assertFalse(streak.isActiveToday)
    }

    @Test
    fun `today pending does not break yesterday streak`() {
        val mon = LocalDate.of(2026, 12, 14)
        val tue = LocalDate.of(2026, 12, 15)

        val sessions = listOf(
            session(mon, SessionStatus.PRESENT),
            session(tue, SessionStatus.PENDING)
        )

        val streak = useCase.calculateStreak(sessions, emptyList(), today = tue)
        assertEquals(1, streak.currentStreak)
        assertFalse(streak.isActiveToday)
    }
}
