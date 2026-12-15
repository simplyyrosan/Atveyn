package com.atveyn.app.feature.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atveyn.app.core.database.entity.AppSettingsEntity
import com.atveyn.app.core.database.entity.ClassSessionEntity
import com.atveyn.app.core.database.entity.HolidayEntity
import com.atveyn.app.core.model.ClassScheduleItem
import com.atveyn.app.core.model.OverallAttendanceSummary
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.model.SubjectAttendanceSummary
import com.atveyn.app.core.util.AttendanceControlPreferences
import com.atveyn.app.core.util.DateTimeUtils
import com.atveyn.app.domain.repository.AttendanceRepository
import com.atveyn.app.domain.repository.HolidayRepository
import com.atveyn.app.domain.repository.SettingsRepository
import com.atveyn.app.domain.repository.SubjectRepository
import com.atveyn.app.domain.usecase.CalculateAttendanceUseCase
import com.atveyn.app.domain.usecase.GetTodayScheduleUseCase
import com.atveyn.app.domain.usecase.ReconcileScheduleUseCase
import com.atveyn.app.domain.usecase.StreakInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val overallSummary: OverallAttendanceSummary? = null,
    val subjectSummaries: List<SubjectAttendanceSummary> = emptyList(),
    val todayClasses: List<ClassScheduleItem> = emptyList(),
    val pendingSessions: List<ClassSessionEntity> = emptyList(),
    val settings: AppSettingsEntity? = null,
    val streak: StreakInfo = StreakInfo(),
    val isAttendancePaused: Boolean = false,
    val todayHoliday: HolidayEntity? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val attendanceRepository: AttendanceRepository,
    private val subjectRepository: SubjectRepository,
    private val settingsRepository: SettingsRepository,
    private val holidayRepository: HolidayRepository,
    private val getTodayScheduleUseCase: GetTodayScheduleUseCase,
    private val calculateAttendanceUseCase: CalculateAttendanceUseCase,
    private val reconcileScheduleUseCase: ReconcileScheduleUseCase
) : ViewModel() {

    init {
        AttendanceControlPreferences.init(context)
    }

    // For undo support
    private var lastUpdatedSessionId: Long? = null
    private var previousStatus: SessionStatus? = null

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    val uiState: StateFlow<DashboardUiState> = combine(
        subjectRepository.getActiveSubjects(),
        attendanceRepository.getAllSessions(),
        getTodayScheduleUseCase.invoke(DateTimeUtils.todayDate()),
        attendanceRepository.getPendingSessions(),
        settingsRepository.getSettings(),
        holidayRepository.getAllHolidays(),
        AttendanceControlPreferences.isPaused
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val activeSubjects = values[0] as List<com.atveyn.app.core.database.entity.SubjectEntity>
        @Suppress("UNCHECKED_CAST")
        val allSessions = values[1] as List<ClassSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val todaySchedule = values[2] as List<ClassScheduleItem>
        @Suppress("UNCHECKED_CAST")
        val pendingList = values[3] as List<ClassSessionEntity>
        val settings = values[4] as AppSettingsEntity
        @Suppress("UNCHECKED_CAST")
        val holidays = values[5] as List<com.atveyn.app.core.database.entity.HolidayEntity>
        val isPaused = values[6] as Boolean

        val target = settings.defaultThreshold
        val overall = calculateAttendanceUseCase.calculateOverall(activeSubjects, allSessions, target)
        val subjectSummaries = activeSubjects.map { subject ->
            calculateAttendanceUseCase.calculateForSubject(subject, allSessions)
        }
        val streak = calculateAttendanceUseCase.calculateStreak(allSessions, holidays)

        val pastPending = if (isPaused) {
            emptyList()
        } else {
            pendingList.filter { DateTimeUtils.isPastTime(it.date, it.endTime) }
        }

        val todayStr = DateTimeUtils.todayDate()
        val todayHoliday = holidays.firstOrNull { it.date == todayStr }

        DashboardUiState(
            overallSummary = overall,
            subjectSummaries = subjectSummaries,
            todayClasses = todaySchedule,
            pendingSessions = pastPending,
            settings = settings,
            streak = streak,
            isAttendancePaused = isPaused,
            todayHoliday = todayHoliday
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    fun toggleAttendancePause() {
        val nextPaused = !AttendanceControlPreferences.isAttendancePaused(context)
        AttendanceControlPreferences.setAttendancePaused(context, nextPaused)
        if (!nextPaused) {
            viewModelScope.launch {
                reconcileScheduleUseCase.invoke(daysPast = 0)
            }
        }
    }

    fun markSessionStatus(sessionId: Long, status: SessionStatus) {
        viewModelScope.launch {
            val session = attendanceRepository.getSessionByIdSync(sessionId)
            if (session != null) {
                lastUpdatedSessionId = sessionId
                previousStatus = session.status
                _canUndo.value = true
                attendanceRepository.updateStatus(sessionId, status)
            }
        }
    }

    fun undoLastAction() {
        val id = lastUpdatedSessionId ?: return
        val prev = previousStatus ?: return
        viewModelScope.launch {
            attendanceRepository.updateStatus(id, prev)
            lastUpdatedSessionId = null
            previousStatus = null
            _canUndo.value = false
        }
    }
}
