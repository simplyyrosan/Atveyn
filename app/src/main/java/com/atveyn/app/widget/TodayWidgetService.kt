package com.atveyn.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.atveyn.app.R
import com.atveyn.app.core.database.AtveynDatabase
import com.atveyn.app.core.database.entity.ClassSessionEntity
import com.atveyn.app.core.model.SessionSource
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.util.DateTimeUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class TodayWidgetService : RemoteViewsService() {

    @Inject
    lateinit var database: AtveynDatabase

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TodayRemoteViewsFactory(applicationContext, database)
    }
}

private data class TodayWidgetItem(
    val sessionId: Long,
    val subjectName: String,
    val timeRange: String,
    val room: String,
    val status: SessionStatus
)

private class TodayRemoteViewsFactory(
    private val context: Context,
    private val database: AtveynDatabase
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<TodayWidgetItem> = emptyList()
    private var palette: WidgetPalette = WidgetThemeHelper.resolvePalette(context)

    override fun onCreate() {}

    override fun onDataSetChanged() {
        runBlocking(Dispatchers.IO) {
            val settings = database.appSettingsDao().getSettings()
            palette = WidgetThemeHelper.resolvePalette(context, settings?.themeMode)

            val todayDate = DateTimeUtils.todayDate()
            val holiday = database.holidayDao().getHolidayForDate(todayDate)
            var sessions = database.classSessionDao().getSessionsForDate(todayDate)

            // Ensure today's scheduled timetable entries have ClassSession rows if not a holiday
            if (sessions.isEmpty() && holiday == null) {
                val dow = DateTimeUtils.dayOfWeekInt(LocalDate.now())
                val entries = database.timetableDao().getEntriesForDay(dow)
                if (entries.isNotEmpty()) {
                    val toInsert = entries.map { entry ->
                        ClassSessionEntity(
                            subjectId = entry.subjectId,
                            timetableEntryId = entry.id,
                            date = todayDate,
                            startTime = entry.startTime,
                            endTime = entry.endTime,
                            status = SessionStatus.PENDING,
                            source = SessionSource.SCHEDULED
                        )
                    }
                    database.classSessionDao().insertAll(toInsert)
                    sessions = database.classSessionDao().getSessionsForDate(todayDate)
                }
            }

            val subjectsMap = database.subjectDao().getAllSubjects().associateBy { it.id }
            val timetableMap = database.timetableDao().getAllEntries().associateBy { it.id }

            items = sessions.sortedBy { it.startTime }.map { s ->
                val subj = subjectsMap[s.subjectId]
                val tt = s.timetableEntryId?.let { timetableMap[it] }
                TodayWidgetItem(
                    sessionId = s.id,
                    subjectName = subj?.name ?: "Class",
                    timeRange = DateTimeUtils.formatTimeRange12h(s.startTime, s.endTime),
                    room = tt?.room.orEmpty(),
                    status = s.status
                )
            }
        }
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        if (position < 0 || position >= items.size) {
            return RemoteViews(context.packageName, R.layout.widget_today_item)
        }
        val item = items[position]
        val rv = RemoteViews(context.packageName, R.layout.widget_today_item)

        rv.setInt(
            R.id.item_card,
            "setBackgroundResource",
            if (palette.isDark) R.drawable.widget_card_dark else R.drawable.widget_card_light
        )
        rv.setTextColor(R.id.item_subject, palette.textPrimary)
        rv.setTextColor(R.id.item_time, palette.textSecondary)

        val subtitle = if (item.room.isNotBlank()) "${item.timeRange} • ${item.room}" else item.timeRange
        rv.setTextViewText(R.id.item_subject, item.subjectName)
        rv.setTextViewText(R.id.item_time, subtitle)

        val (statusText, statusColor, activeDots) = when (item.status) {
            SessionStatus.PRESENT -> Triple("PRESENT", palette.presentColor, 4)
            SessionStatus.ABSENT -> Triple("ABSENT", palette.absentColor, 2)
            SessionStatus.CANCELLED -> Triple("CANCELLED", palette.pendingColor, 1)
            SessionStatus.PENDING -> Triple("PENDING", palette.textSecondary, 3)
        }
        rv.setTextViewText(R.id.item_status_label, statusText)
        rv.setTextColor(R.id.item_status_label, statusColor)
        rv.setImageViewBitmap(
            R.id.item_status_dot,
            WidgetThemeHelper.renderStatusDots(statusColor, palette.trackColor, activeDots)
        )

        // Present button bitmap
        val isPresent = item.status == SessionStatus.PRESENT
        val presentFill = if (isPresent) palette.presentColor else Color.TRANSPARENT
        val presentText = if (isPresent) {
            if (palette.isDark) Color.parseColor("#08090C") else Color.WHITE
        } else {
            palette.presentColor
        }
        rv.setImageViewBitmap(
            R.id.btn_mark_present,
            WidgetThemeHelper.renderActionButton("✓", presentFill, palette.presentColor, presentText)
        )

        // Absent button bitmap
        val isAbsent = item.status == SessionStatus.ABSENT
        val absentFill = if (isAbsent) palette.absentColor else Color.TRANSPARENT
        val absentText = if (isAbsent) Color.WHITE else palette.absentColor
        rv.setImageViewBitmap(
            R.id.btn_mark_absent,
            WidgetThemeHelper.renderActionButton("✕", absentFill, palette.absentColor, absentText)
        )

        // Fill-in intents for Present & Absent
        val presentFillIntent = Intent().apply {
            putExtra(TodayClassesWidgetProvider.EXTRA_SESSION_ID, item.sessionId)
            putExtra(TodayClassesWidgetProvider.EXTRA_STATUS, SessionStatus.PRESENT.name)
        }
        rv.setOnClickFillInIntent(R.id.btn_mark_present, presentFillIntent)

        val absentFillIntent = Intent().apply {
            putExtra(TodayClassesWidgetProvider.EXTRA_SESSION_ID, item.sessionId)
            putExtra(TodayClassesWidgetProvider.EXTRA_STATUS, SessionStatus.ABSENT.name)
        }
        rv.setOnClickFillInIntent(R.id.btn_mark_absent, absentFillIntent)

        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long {
        val item = items.getOrNull(position) ?: return position.toLong()
        return item.sessionId * 10L + item.status.ordinal
    }
    override fun hasStableIds(): Boolean = false
}
