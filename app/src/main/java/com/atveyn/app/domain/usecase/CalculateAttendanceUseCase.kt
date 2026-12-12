package com.atveyn.app.domain.usecase

import com.atveyn.app.core.database.entity.ClassSessionEntity
import com.atveyn.app.core.database.entity.HolidayEntity
import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.model.AttendanceStatusType
import com.atveyn.app.core.model.OverallAttendanceSummary
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.model.SubjectAttendanceSummary
import com.atveyn.app.core.util.AttendanceCalculator
import com.atveyn.app.core.util.DateTimeUtils
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

data class StreakInfo(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val isActiveToday: Boolean = false
)

class CalculateAttendanceUseCase @Inject constructor() {

    fun calculateForSubject(
        subject: SubjectEntity,
        sessions: List<ClassSessionEntity>
    ): SubjectAttendanceSummary {
        val subjectSessions = sessions.filter { it.subjectId == subject.id }
        var present = 0
        var absent = 0
        var pending = 0
        var cancelled = 0

        for (session in subjectSessions) {
            when (session.status) {
                SessionStatus.PRESENT -> present++
                SessionStatus.ABSENT -> absent++
                SessionStatus.PENDING -> {
                    // Only count as pending if the class has actually occurred / concluded
                    if (DateTimeUtils.isPastTime(session.date, session.endTime)) {
                        pending++
                    }
                }
                SessionStatus.CANCELLED -> cancelled++
            }
        }

        val conducted = AttendanceCalculator.calculateConducted(present, absent)
        val percentage = AttendanceCalculator.calculatePercentage(present, absent)
        val target = subject.targetAttendancePercentage
        val needed = AttendanceCalculator.calculateClassesNeeded(target, present, conducted)
        val margin = AttendanceCalculator.calculateMarginClasses(target, present, conducted)
        val status = AttendanceCalculator.calculateStatusType(percentage, target)

        return SubjectAttendanceSummary(
            subjectId = subject.id,
            subjectName = subject.name,
            subjectCode = subject.code,
            colorHex = subject.colorHex,
            targetThreshold = target,
            presentCount = present,
            absentCount = absent,
            conductedCount = conducted,
            pendingCount = pending,
            cancelledCount = cancelled,
            attendancePercentage = percentage,
            classesNeeded = needed,
            marginClasses = margin,
            statusType = status
        )
    }

    fun calculateOverall(
        subjects: List<SubjectEntity>,
        sessions: List<ClassSessionEntity>,
        overallTarget: Double = 75.0
    ): OverallAttendanceSummary {
        var totalPresent = 0
        var totalAbsent = 0
        var totalPending = 0
        var totalCancelled = 0

        val activeSubjectIds = subjects.filter { !it.isArchived }.map { it.id }.toSet()
        val relevantSessions = sessions.filter { it.subjectId in activeSubjectIds }

        for (session in relevantSessions) {
            when (session.status) {
                SessionStatus.PRESENT -> totalPresent++
                SessionStatus.ABSENT -> totalAbsent++
                SessionStatus.PENDING -> {
                    // Only count as pending if the class has actually occurred / concluded
                    if (DateTimeUtils.isPastTime(session.date, session.endTime)) {
                        totalPending++
                    }
                }
                SessionStatus.CANCELLED -> totalCancelled++
            }
        }

        val totalConducted = AttendanceCalculator.calculateConducted(totalPresent, totalAbsent)
        val overallPercentage = AttendanceCalculator.calculatePercentage(totalPresent, totalAbsent)
        val needed = AttendanceCalculator.calculateClassesNeeded(overallTarget, totalPresent, totalConducted)
        val status = AttendanceCalculator.calculateStatusType(overallPercentage, overallTarget)

        return OverallAttendanceSummary(
            totalConducted = totalConducted,
            totalPresent = totalPresent,
            totalAbsent = totalAbsent,
            totalPending = totalPending,
            totalCancelled = totalCancelled,
            overallPercentage = overallPercentage,
            overallTarget = overallTarget,
            classesNeededOverall = needed,
            statusType = status
        )
    }

    /**
     * Calculates consecutive days with attended classes.
     * - Sundays and Holidays never break the streak.
     * - Days with no logged sessions or only CANCELLED/PENDING sessions do not break the streak.
     * - Any ABSENT session on a day breaks the streak immediately.
     */
    fun calculateStreak(
        sessions: List<ClassSessionEntity>,
        holidays: List<HolidayEntity>,
        today: LocalDate = LocalDate.now()
    ): StreakInfo {
        if (sessions.isEmpty()) return StreakInfo()

        val holidayDates = holidays.map { it.date }.toSet()
        val sessionsByDate = sessions.groupBy { it.date }
        val earliestDate = sessions.mapNotNull { DateTimeUtils.parseDate(it.date) }.minOrNull() ?: today

        var currentStreak = 0
        var isActiveToday = false
        var cursor = today
        val minBound = if (earliestDate.isBefore(today.minusDays(365))) today.minusDays(365) else earliestDate

        while (!cursor.isBefore(minBound)) {
            val dateStr = DateTimeUtils.formatDate(cursor)
            val daySessions = sessionsByDate[dateStr].orEmpty()
            val hasAbsent = daySessions.any { it.status == SessionStatus.ABSENT }
            val hasPresent = daySessions.any { it.status == SessionStatus.PRESENT }

            if (cursor == today) {
                if (hasAbsent) {
                    currentStreak = 0
                    break
                } else if (hasPresent) {
                    currentStreak++
                    isActiveToday = true
                }
            } else {
                val isSundayOrHoliday = cursor.dayOfWeek == DayOfWeek.SUNDAY || dateStr in holidayDates
                if (!isSundayOrHoliday) {
                    if (hasAbsent) {
                        break
                    } else if (hasPresent) {
                        currentStreak++
                    }
                }
            }
            cursor = cursor.minusDays(1)
        }

        // Compute best streak chronologically
        var bestStreak = currentStreak
        var running = 0
        var walk = minBound
        while (!walk.isAfter(today)) {
            val dateStr = DateTimeUtils.formatDate(walk)
            val daySessions = sessionsByDate[dateStr].orEmpty()
            val hasAbsent = daySessions.any { it.status == SessionStatus.ABSENT }
            val hasPresent = daySessions.any { it.status == SessionStatus.PRESENT }
            val isSundayOrHoliday = walk.dayOfWeek == DayOfWeek.SUNDAY || dateStr in holidayDates

            if (!isSundayOrHoliday) {
                if (hasAbsent) {
                    running = 0
                } else if (hasPresent) {
                    running++
                    if (running > bestStreak) bestStreak = running
                }
            }
            walk = walk.plusDays(1)
        }

        return StreakInfo(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            isActiveToday = isActiveToday
        )
    }
}
