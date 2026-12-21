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

private data class WeeklySegmentData(
    val label: String,
    val startFrac: Float,
    val endFrac: Float,
    val connectTop: Boolean,
    val connectBottom: Boolean,
    val status: SessionStatus?
)

private data class WeeklySlotRow(
    val hourStartMinutes: Int,
    val displayTime: String,
    val daySegments: Map<Int, List<WeeklySegmentData>>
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
                val label: String,
                val status: SessionStatus?,
                val labelHour: Int
            )

            val sessionsByDay = parsedWeekSessions.groupBy { it.dow }

            val parsed = entries.mapNotNull { e ->
                val sMin = toMinutes(e.startTime) ?: return@mapNotNull null
                val eMin = toMinutes(e.endTime) ?: return@mapNotNull null
                if (eMin <= sMin) return@mapNotNull null
                val subj = subjectsMap[e.subjectId]
                val rawLabel = (subj?.code?.ifBlank { null } ?: subj?.name ?: "CLS").trim().uppercase()
                val label = rawLabel.take(5)
                val sessionMatch = sessionsByDay[e.dayOfWeek].orEmpty().firstOrNull { s ->
                    s.timetableEntryId == e.id ||
                        (s.subjectId == e.subjectId && abs(s.startMin - sMin) <= 15)
                }

                // Choose the hour row where the event has the most room (preferring its first hour)
                val firstHour = sMin / 60
                val lastHour = (eMin - 1) / 60
                var bestHour = firstHour
                var bestOverlap = -1
                for (h in firstHour..lastHour) {
                    val overlap = minOf(eMin, (h + 1) * 60) - maxOf(sMin, h * 60)
                    if (overlap > bestOverlap) {
                        bestOverlap = overlap
                        bestHour = h
                    }
                    if (h == firstHour && overlap >= 28) {
                        bestHour = firstHour
                        break
                    }
                }

                ParsedEntry(e.id, e.subjectId, e.dayOfWeek, sMin, eMin, label, sessionMatch?.status, bestHour)
            }

            if (parsed.isEmpty()) {
                rows = emptyList()
                return@runBlocking
            }

            // Build a uniform clean hourly grid spanning from earliest class hour to latest class hour
            val minHour = parsed.minOf { it.startMin / 60 }.coerceIn(0, 23)
            val maxHour = parsed.maxOf { (it.endMin - 1) / 60 }.coerceIn(minHour, 23)
            val byDay = parsed.groupBy { it.dayOfWeek }

            rows = (minHour..maxHour).map { hour ->
                val hourStart = hour * 60
                val hourEnd = hourStart + 60
                val daySegments = mutableMapOf<Int, List<WeeklySegmentData>>()

                for (dow in 1..7) {
                    val overlapping = byDay[dow].orEmpty()
                        .filter { it.startMin < hourEnd && it.endMin > hourStart }
                        .sortedBy { it.startMin }

                    if (overlapping.isNotEmpty()) {
                        daySegments[dow] = overlapping.map { entry ->
                            val segStart = maxOf(entry.startMin, hourStart)
                            val segEnd = minOf(entry.endMin, hourEnd)
                            WeeklySegmentData(
                                label = if (hour == entry.labelHour) entry.label else "",
                                startFrac = (segStart - hourStart) / 60f,
                                endFrac = (segEnd - hourStart) / 60f,
                                connectTop = entry.startMin < hourStart,
                                connectBottom = entry.endMin > hourEnd,
                                status = entry.status
                            )
                        }
                    }
                }

                WeeklySlotRow(
                    hourStartMinutes = hourStart,
                    displayTime = formatCompactHour(hour),
                    daySegments = daySegments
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

    private fun formatCompactHour(hour24: Int): String {
        val h = hour24.coerceIn(0, 23)
        val hour12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val ampm = if (h >= 12) "P" else "A"
        return "${hour12}${ampm}"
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
            val segList = row.daySegments[dow].orEmpty()
            val isToday = dow == todayDow

            val renderSegs = segList.map { seg ->
                val (stripeColor, fillColor, textColor) = when (seg.status) {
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
                    else -> Triple(
                        if (isToday) palette.accentColor else tintFill(palette.accentColor, if (palette.isDark) 165 else 155),
                        if (isToday) {
                            tintFill(palette.accentColor, if (palette.isDark) 36 else 28)
                        } else {
                            if (palette.isDark) Color.parseColor("#181C26") else Color.parseColor("#EEF2F6")
                        },
                        if (isToday) palette.accentColor else palette.textPrimary
                    )
                }
                WidgetThemeHelper.CalendarSegment(
                    label = seg.label,
                    startFrac = seg.startFrac,
                    endFrac = seg.endFrac,
                    connectTop = seg.connectTop,
                    connectBottom = seg.connectBottom,
                    accentColor = stripeColor,
                    fillColor = fillColor,
                    textColor = textColor
                )
            }

            val bmp = WidgetThemeHelper.renderCalendarHourCell(
                segments = renderSegs,
                gridLineColor = gridLineColor,
                isDark = palette.isDark
            )
            rv.setImageViewBitmap(cellId, bmp)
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
