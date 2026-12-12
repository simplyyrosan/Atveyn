package com.atveyn.app.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.atveyn.app.R
import com.atveyn.app.core.database.AtveynDatabase
import com.atveyn.app.core.util.DateTimeUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class WeeklyWidgetService : RemoteViewsService() {

    @Inject
    lateinit var database: AtveynDatabase

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return WeeklyRemoteViewsFactory(applicationContext, database)
    }
}

private data class WeeklySlotRow(
    val startTime: String,
    val displayTime: String,
    val dayCells: Map<Int, String> // dayOfWeek (1..7) -> short subject label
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
            todayDow = DateTimeUtils.dayOfWeekInt(LocalDate.now())

            val entries = database.timetableDao().getAllEntries().filter { it.isActive }
            val subjectsMap = database.subjectDao().getAllSubjects().associateBy { it.id }

            val uniqueTimes = entries.map { it.startTime }.distinct().sorted()
            val byTimeAndDay = entries.groupBy { it.startTime }

            rows = uniqueTimes.map { time ->
                val dayMap = mutableMapOf<Int, String>()
                byTimeAndDay[time].orEmpty().forEach { entry ->
                    val subj = subjectsMap[entry.subjectId]
                    val label = (subj?.name ?: subj?.code ?: "CLS")
                        .trim()
                        .take(6)
                    dayMap[entry.dayOfWeek] = label
                }
                val compactTime = formatCompactTime(time)
                WeeklySlotRow(startTime = time, displayTime = compactTime, dayCells = dayMap)
            }
        }
    }

    private fun formatCompactTime(hhmm: String): String {
        return try {
            val t = DateTimeUtils.parseTime(hhmm)
            val hour12 = when {
                t.hour == 0 -> 12
                t.hour > 12 -> t.hour - 12
                else -> t.hour
            }
            val ampm = if (t.hour >= 12) "P" else "A"
            if (t.minute == 0) "${hour12}${ampm}" else String.format("%d:%02d", hour12, t.minute)
        } catch (_: Exception) {
            hhmm
        }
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
            val subjectLabel = row.dayCells[dow]
            if (subjectLabel != null) {
                rv.setTextViewText(cellId, subjectLabel)
                rv.setInt(
                    cellId,
                    "setBackgroundResource",
                    if (palette.isDark) R.drawable.widget_cell_filled_dark else R.drawable.widget_cell_filled_light
                )
                rv.setTextColor(
                    cellId,
                    if (dow == todayDow) palette.accentColor else palette.textPrimary
                )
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
    override fun hasStableIds(): Boolean = true
}
