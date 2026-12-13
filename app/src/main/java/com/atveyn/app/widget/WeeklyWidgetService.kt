package com.atveyn.app.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.atveyn.app.R
import com.atveyn.app.core.database.AtveynDatabase
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.util.DateTimeUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.abs

@AndroidEntryPoint
class WeeklyWidgetService : RemoteViewsService() {

    @Inject
    lateinit var database: AtveynDatabase

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return WeeklyRemoteViewsFactory(applicationContext, database)
    }
}

private data class WeeklyCellData(
    val label: String,
    val isContinuation: Boolean,
    val status: SessionStatus?
)

private data class WeeklySlotRow(
    val startMinutes: Int,
    val displayTime: String,
    val dayCells: Map<Int, WeeklyCellData>
)

private class WeeklyRemoteViewsFactory(
    private val context: Context,
    private val database: AtveynDatabase
) : RemoteViewsService.RemoteViewsFactory {

    private var rows: List<WeeklySlotRow> = emptyList()
    private var palette: WidgetPalette = WidgetThemeHelper.resolvePalette(context)
    private var todayDow: Int = DateTimeUtils.dayOfWeekInt(LocalDate.now())

    private val cellIds = intArrayOf(
        R.id.cell_1, R.id.cell_2, R.id.cell_3, R.id.cell_4,
        R.id.cell_5, R.id.cell_6, R.id.cell_7
    )

    override fun onCreate() {}

    override fun onDataSetChanged() {
        runBlocking(Dispatchers.IO) {
            val settings = database.appSettingsDao().getSettings()
            palette = WidgetThemeHelper.resolvePalette(context, settings?.themeMode)
            val today = LocalDate.now()
            todayDow = DateTimeUtils.dayOfWeekInt(today)

            val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekEnd = weekStart.plusDays(6)
            val weekSessions = database.classSessionDao().getSessionsBetweenDates(
                DateTimeUtils.formatDate(weekStart),
                DateTimeUtils.formatDate(weekEnd)
            )

            data class ParsedSession(
                val dow: Int,
                val subjectId: Long,
                val timetableEntryId: Long?,
                val startMin: Int,
                val endMin: Int,
                val status: SessionStatus
            )

            val parsedWeekSessions = weekSessions.mapNotNull { s ->
                val d = runCatching { DateTimeUtils.parseDate(s.date) }.getOrNull() ?: return@mapNotNull null
                val sMin = toMinutes(s.startTime) ?: return@mapNotNull null
                val eMin = toMinutes(s.endTime) ?: return@mapNotNull null
                ParsedSession(
                    dow = DateTimeUtils.dayOfWeekInt(d),
                    subjectId = s.subjectId,
                    timetableEntryId = s.timetableEntryId,
                    startMin = sMin,
                    endMin = eMin,
                    status = s.status
                )
            }

            val entries = database.timetableDao().getAllEntries().filter { it.isActive }
            val subjectsMap = database.subjectDao().getAllSubjects().associateBy { it.id }

            data class ParsedEntry(
                val id: Long,
                val subjectId: Long,
                val dayOfWeek: Int,
                val startMin: Int,
                val endMin: Int,
                val label: String
            )

            val parsed = entries.mapNotNull { e ->
                val sMin = toMinutes(e.startTime) ?: return@mapNotNull null
                val eMin = toMinutes(e.endTime) ?: return@mapNotNull null
                if (eMin <= sMin) return@mapNotNull null
                val subj = subjectsMap[e.subjectId]
                val label = (subj?.name ?: subj?.code ?: "CLS").trim().take(6)
                ParsedEntry(e.id, e.subjectId, e.dayOfWeek, sMin, eMin, label)
            }

            val slotSet = parsed.map { it.startMin }.toMutableSet()
            parsed.forEach { entry ->
                val duration = entry.endMin - entry.startMin
                if (duration >= 85) {
                    var tick = entry.startMin + 60
                    while (tick + 25 <= entry.endMin) {
                        val hasNearby = slotSet.any { abs(it - tick) <= 20 }
                        if (!hasNearby) {
                            slotSet.add(tick)
                        }
                        tick += 60
                    }
                }
            }

            val sortedSlots = slotSet.sorted()
            val byDay = parsed.groupBy { it.dayOfWeek }
            val sessionsByDay = parsedWeekSessions.groupBy { it.dow }

            rows = sortedSlots.map { slotMin ->
                val dayMap = mutableMapOf<Int, WeeklyCellData>()
                for (dow in 1..7) {
                    val match = byDay[dow].orEmpty().firstOrNull { entry ->
                        entry.startMin <= slotMin + 10 && entry.endMin >= slotMin + 20
                    }
                    if (match != null) {
                        val isCont = match.startMin < slotMin - 10
                        val sessionMatch = sessionsByDay[dow].orEmpty().firstOrNull { s ->
                            s.timetableEntryId == match.id ||
                                (s.subjectId == match.subjectId && abs(s.startMin - match.startMin) <= 15)
                        }
                        val status = sessionMatch?.status
                        val prefix = when {
                            isCont && status == SessionStatus.PRESENT -> "│✓"
                            isCont && status == SessionStatus.ABSENT -> "│✕"
                            isCont -> "│"
                            status == SessionStatus.PRESENT -> "✓"
                            status == SessionStatus.ABSENT -> "✕"
                            else -> ""
                        }
                        val maxLen = (6 - prefix.length).coerceAtLeast(3)
                        val text = "$prefix${match.label.take(maxLen)}"
                        dayMap[dow] = WeeklyCellData(
                            label = text,
                            isContinuation = isCont,
                            status = status
                        )
                    }
                }
                WeeklySlotRow(
                    startMinutes = slotMin,
                    displayTime = formatCompactMinutes(slotMin),
                    dayCells = dayMap
                )
            }
        }
    }

    private fun toMinutes(hhmm: String): Int? = try {
        val t = DateTimeUtils.parseTime(hhmm)
        t.hour * 60 + t.minute
    } catch (_: Exception) {
        null
    }

    private fun formatCompactMinutes(totalMinutes: Int): String {
        val t = LocalTime.of((totalMinutes / 60).coerceIn(0, 23), (totalMinutes % 60).coerceIn(0, 59))
        val hour12 = when {
            t.hour == 0 -> 12
            t.hour > 12 -> t.hour - 12
            else -> t.hour
        }
        val ampm = if (t.hour >= 12) "P" else "A"
        return if (t.minute == 0) "${hour12}${ampm}" else String.format("%d:%02d", hour12, t.minute)
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_weekly_row)
        if (position < 0 || position >= rows.size) return rv

        val row = rows[position]
        rv.setTextViewText(R.id.week_slot_time, row.displayTime)
        rv.setTextColor(R.id.week_slot_time, palette.textSecondary)

        for (dow in 1..7) {
            val cellId = cellIds[dow - 1]
            val cell = row.dayCells[dow]
            if (cell != null) {
                rv.setTextViewText(cellId, cell.label)
                val bgRes = when (cell.status) {
                    SessionStatus.PRESENT -> if (palette.isDark) R.drawable.widget_cell_present_dark else R.drawable.widget_cell_present_light
                    SessionStatus.ABSENT -> if (palette.isDark) R.drawable.widget_cell_absent_dark else R.drawable.widget_cell_absent_light
                    else -> if (palette.isDark) R.drawable.widget_cell_filled_dark else R.drawable.widget_cell_filled_light
                }
                rv.setInt(cellId, "setBackgroundResource", bgRes)

                val textColor = when (cell.status) {
                    SessionStatus.PRESENT -> palette.presentColor
                    SessionStatus.ABSENT -> palette.absentColor
                    SessionStatus.CANCELLED -> palette.pendingColor
                    else -> when {
                        dow == todayDow -> palette.accentColor
                        cell.isContinuation -> palette.textSecondary
                        else -> palette.textPrimary
                    }
                }
                rv.setTextColor(cellId, textColor)
            } else {
                rv.setTextViewText(cellId, "·")
                rv.setInt(cellId, "setBackgroundResource", R.drawable.widget_cell_empty)
                rv.setTextColor(cellId, palette.pendingColor)
            }
        }

        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
