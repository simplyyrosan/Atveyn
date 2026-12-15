package com.atveyn.app.feature.holidays

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atveyn.app.core.database.entity.HolidayEntity
import com.atveyn.app.core.model.SessionSource
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.scheduler.AlarmScheduler
import com.atveyn.app.core.util.DateTimeUtils
import com.atveyn.app.domain.repository.AttendanceRepository
import com.atveyn.app.domain.repository.HolidayRepository
import com.atveyn.app.domain.usecase.ReconcileScheduleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.temporal.ChronoUnit
import javax.inject.Inject

@HiltViewModel
class HolidayViewModel @Inject constructor(
    private val holidayRepository: HolidayRepository,
    private val attendanceRepository: AttendanceRepository,
    private val alarmScheduler: AlarmScheduler,
    private val reconcileScheduleUseCase: ReconcileScheduleUseCase
) : ViewModel() {

    val holidays: StateFlow<List<HolidayEntity>> = holidayRepository.getAllHolidays()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private suspend fun pauseScheduledSessionsForDate(dateStr: String) {
        val sessions = attendanceRepository.getSessionsForDateSync(dateStr)
        for (session in sessions) {
            if (session.source == SessionSource.SCHEDULED &&
                (session.status == SessionStatus.PENDING ||
                    (session.status == SessionStatus.CANCELLED && session.notes == "Holiday"))
            ) {
                alarmScheduler.cancelAlarm(session.id)
                attendanceRepository.deleteSession(session.id)
            }
        }
    }

    fun addSingleHoliday(date: String, name: String) {
        viewModelScope.launch {
            val cleanDate = date.trim()
            val holiday = HolidayEntity(date = cleanDate, name = name.trim(), isFullDay = true)
            holidayRepository.saveHoliday(holiday)
            pauseScheduledSessionsForDate(cleanDate)
            reconcileScheduleUseCase.invoke()
        }
    }

    fun addHolidayRange(startDate: String, endDate: String, name: String) {
        viewModelScope.launch {
            try {
                val start = DateTimeUtils.parseDate(startDate)
                val end = DateTimeUtils.parseDate(endDate)
                val days = ChronoUnit.DAYS.between(start, end)

                val holidayList = mutableListOf<HolidayEntity>()
                for (i in 0..days) {
                    val d = start.plusDays(i)
                    val dateStr = DateTimeUtils.formatDate(d)
                    holidayList.add(
                        HolidayEntity(
                            date = dateStr,
                            name = name.trim(),
                            isFullDay = true
                        )
                    )
                    pauseScheduledSessionsForDate(dateStr)
                }
                holidayRepository.saveHolidays(holidayList)
                reconcileScheduleUseCase.invoke()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteHoliday(holiday: HolidayEntity) {
        viewModelScope.launch {
            holidayRepository.deleteHoliday(holiday)
            reconcileScheduleUseCase.invoke()
        }
    }
}

