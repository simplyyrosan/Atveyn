package com.atveyn.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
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
    val entryId: Long,
    val label: String,
    val span: WidgetThemeHelper.CalendarSpan,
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

            // First pass: resolve which entry occupies each (slotIndex, dayOfWeek)
            val rawGrid = sortedSlots.map { slotMin ->
                val dayMap = mutableMapOf<Int, Pair<ParsedEntry, SessionStatus?>>()
                for (dow in 1..7) {
                    val match = byDay[dow].orEmpty().firstOrNull { entry ->
                        entry.startMin <= slotMin + 10 && entry.endMin >= slotMin + 20
                    }
                    if (match != null) {
                        val sessionMatch = sessionsByDay[dow].orEmpty().firstOrNull { s ->
                            s.timetableEntryId == match.id ||
                                (s.subjectId == match.subjectId && abs(s.startMin - match.startMin) <= 15)
                        }
                        dayMap[dow] = match to sessionMatch?.status
                    }
                }
                dayMap
            }

            // Second pass: assign connected Google Calendar / Tasks span positions
            rows = sortedSlots.mapIndexed { idx, slotMin ->
                val curDayMap = rawGrid[idx]
                val prevDayMap = if (idx > 0) rawGrid[idx - 1] else emptyMap()
                val nextDayMap = if (idx < rawGrid.lastIndex) rawGrid[idx + 1] else emptyMap()

                val dayCells = mutableMapOf<Int, WeeklyCellData>()
                for (dow in 1..7) {
                    val pair = curDayMap[dow] ?: continue
                    val (entry, status) = pair
                    val samePrev = prevDayMap[dow]?.first?.id == entry.id
                    val sameNext = nextDayMap[dow]?.first?.id == entry.id
                    val span = when {
                        samePrev && sameNext -> WidgetThemeHelper.CalendarSpan.MIDDLE
                        samePrev -> WidgetThemeHelper.CalendarSpan.BOTTOM
                        sameNext -> WidgetThemeHelper.CalendarSpan.TOP
                        else -> WidgetThemeHelper.CalendarSpan.SINGLE
                    }
                    dayCells[dow] = WeeklyCellData(
                        entryId = entry.id,
                        label = entry.label.take(5).uppercase(),
                        span = span,
                        status = status
                    )
                }

                WeeklySlotRow(
                    startMinutes = slotMin,
                    displayTime = formatCompactMinutes(slotMin),
                    dayCells = dayCells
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

        val gridLineColor = if (palette.isDark) Color.argb(30, 255, 255, 255) else Color.argb(28, 15, 23, 42)

        for (dow in 1..7) {
            val cellId = cellIds[dow - 1]
            val cell = row.dayCells[dow]
            if (cell != null) {
                val isToday = dow == todayDow
                val (stripeColor, fillColor, textColor) = when (cell.status) {
                    SessionStatus.PRESENT -> Triple(
                        palette.presentColor,
                        tintFill(palette.presentColor, if (palette.isDark) 44 else 32),
                        palette.presentColor
                    )
                    SessionStatus.ABSENT -> Triple(
                        palette.absentColor,
                        tintFill(palette.absentColor, if (palette.isDark) 48 else 32),
                        palette.absentColor
                    )
                    SessionStatus.CANCELLED -> Triple(
                        palette.pendingColor,
                        tintFill(palette.pendingColor, if (palette.isDark) 34 else 26),
                        palette.pendingColor
                    )
                    else -> {
                        Triple(
                            if (isToday) palette.accentColor else tintFill(palette.accentColor, if (palette.isDark) 165 else 155),
                            if (isToday) {
                                tintFill(palette.accentColor, if (palette.isDark) 36 else 28)
                            } else {
                                if (palette.isDark) Color.parseColor("#181C26") else Color.parseColor("#EEF2F6")
                            },
                            if (isToday) palette.accentColor else palette.textPrimary
                        )
                    }
                }
                val bmp = WidgetThemeHelper.renderCalendarCell(
                    label = cell.label,
                    span = cell.span,
                    accentColor = stripeColor,
                    fillColor = fillColor,
                    textColor = textColor,
                    gridLineColor = gridLineColor,
                    isDark = palette.isDark
                )
                rv.setImageViewBitmap(cellId, bmp)
            } else {
                val bmp = WidgetThemeHelper.renderCalendarCell(
                    label = "",
                    span = WidgetThemeHelper.CalendarSpan.EMPTY,
                    accentColor = Color.TRANSPARENT,
                    fillColor = Color.TRANSPARENT,
                    textColor = palette.pendingColor,
                    gridLineColor = gridLineColor,
                    isDark = palette.isDark
                )
                rv.setImageViewBitmap(cellId, bmp)
            }
        }

        return rv
    }

    private fun tintFill(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
