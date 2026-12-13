package com.atveyn.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.atveyn.app.MainActivity
import com.atveyn.app.R
import com.atveyn.app.core.database.AtveynDatabase
import com.atveyn.app.core.database.entity.ClassSessionEntity
import com.atveyn.app.core.model.SessionSource
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.util.AttendanceControlPreferences
import com.atveyn.app.core.util.DateTimeUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class TodayClassesWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var database: AtveynDatabase

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_MARK_ATTENDANCE -> {
                val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                val statusName = intent.getStringExtra(EXTRA_STATUS) ?: return
                val status = runCatching { SessionStatus.valueOf(statusName) }.getOrNull() ?: return
                if (sessionId == -1L) return

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        database.classSessionDao().updateStatus(sessionId, status)
                        val manager = AppWidgetManager.getInstance(context)
                        val ids = manager.getAppWidgetIds(
                            ComponentName(context, TodayClassesWidgetProvider::class.java)
                        )
                        if (ids.isNotEmpty()) {
                            updateWidgets(context, manager, ids)
                        }
                        WidgetUpdateHelper.refreshWeeklyWidget(context)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_REFRESH -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val manager = AppWidgetManager.getInstance(context)
                        val ids = manager.getAppWidgetIds(
                            ComponentName(context, TodayClassesWidgetProvider::class.java)
                        )
                        if (ids.isNotEmpty()) {
                            updateWidgets(context, manager, ids)
                        }
                        WidgetUpdateHelper.refreshWeeklyWidget(context)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val settings = database.appSettingsDao().getSettings()
        val palette = WidgetThemeHelper.resolvePalette(context, settings?.themeMode)
        val todayDate = DateTimeUtils.todayDate()
        var sessions = database.classSessionDao().getSessionsForDate(todayDate)
        if (sessions.isEmpty() && database.holidayDao().getHolidayForDate(todayDate) == null) {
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

        val sortedSessions = sessions.sortedBy { it.startTime }
        val subjectsMap = database.subjectDao().getAllSubjects().associateBy { it.id }
        val timetableMap = database.timetableDao().getAllEntries().associateBy { it.id }
        val allSessions = database.classSessionDao().getAllSessions()
        val isPaused = AttendanceControlPreferences.isAttendancePaused(context)

        val totalConducted = allSessions.count {
            it.status == SessionStatus.PRESENT || it.status == SessionStatus.ABSENT
        }
        val totalPresent = allSessions.count { it.status == SessionStatus.PRESENT }
        val overallPct = if (totalConducted > 0) (totalPresent * 100.0 / totalConducted) else 100.0

        val todayPresent = sortedSessions.count { it.status == SessionStatus.PRESENT }
        val todayTotal = sortedSessions.size

        val dateLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        val ringBitmap = WidgetThemeHelper.renderDotMatrixRing(
            percent = overallPct,
            accentColor = palette.accentColor,
            trackColor = palette.trackColor,
            textColor = palette.textPrimary
        )
        val dividerBitmap = WidgetThemeHelper.renderDotDivider(palette.textSecondary)

        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_today_classes)

            views.setInt(
                R.id.widget_today_root,
                "setBackgroundResource",
                if (palette.isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
            )
            views.setTextColor(R.id.widget_today_kicker, palette.accentColor)
            views.setTextColor(R.id.widget_today_date, palette.textPrimary)
            views.setTextColor(R.id.widget_today_summary, palette.textSecondary)
            views.setTextColor(R.id.widget_today_empty, palette.textSecondary)

            views.setTextViewText(
                R.id.widget_today_kicker,
                if (isPaused) "01 PAUSED MODE" else "01 TODAY'S CLASSES"
            )
            views.setTextViewText(R.id.widget_today_date, dateLabel)
            views.setTextViewText(R.id.widget_today_summary, "$todayPresent/$todayTotal")

            views.setImageViewBitmap(R.id.widget_today_ring, ringBitmap)
            views.setImageViewBitmap(R.id.widget_today_divider, dividerBitmap)

            views.removeAllViews(R.id.widget_today_container)

            if (todayTotal == 0) {
                views.setViewVisibility(R.id.widget_today_empty, View.VISIBLE)
                views.setViewVisibility(R.id.widget_today_container, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_today_empty, View.GONE)
                views.setViewVisibility(R.id.widget_today_container, View.VISIBLE)

                sortedSessions.take(8).forEach { s ->
                    val subj = subjectsMap[s.subjectId]
                    val tt = s.timetableEntryId?.let { timetableMap[it] }
                    val timeRange = DateTimeUtils.formatTimeRange12h(s.startTime, s.endTime)
                    val room = tt?.room.orEmpty()
                    val subtitle = if (room.isNotBlank()) "$timeRange • $room" else timeRange

                    val itemRv = RemoteViews(context.packageName, R.layout.widget_today_item)
                    itemRv.setInt(
                        R.id.item_card,
                        "setBackgroundResource",
                        if (palette.isDark) R.drawable.widget_card_dark else R.drawable.widget_card_light
                    )
                    itemRv.setTextColor(R.id.item_subject, palette.textPrimary)
                    itemRv.setTextColor(R.id.item_time, palette.textSecondary)
                    itemRv.setTextViewText(R.id.item_subject, subj?.name ?: "Class")
                    itemRv.setTextViewText(R.id.item_time, subtitle)

                    val (statusText, statusColor, activeDots) = when (s.status) {
                        SessionStatus.PRESENT -> Triple("PRESENT", palette.presentColor, 4)
                        SessionStatus.ABSENT -> Triple("ABSENT", palette.absentColor, 2)
                        SessionStatus.CANCELLED -> Triple("CANCELLED", palette.pendingColor, 1)
                        SessionStatus.PENDING -> Triple("PENDING", palette.textSecondary, 3)
                    }
                    itemRv.setTextViewText(R.id.item_status_label, statusText)
                    itemRv.setTextColor(R.id.item_status_label, statusColor)
                    itemRv.setImageViewBitmap(
                        R.id.item_status_dot,
                        WidgetThemeHelper.renderStatusDots(statusColor, palette.trackColor, activeDots)
                    )

                    val isPresent = s.status == SessionStatus.PRESENT
                    val presentFill = if (isPresent) palette.presentColor else Color.TRANSPARENT
                    val presentText = if (isPresent) {
                        if (palette.isDark) Color.parseColor("#08090C") else Color.WHITE
                    } else {
                        palette.presentColor
                    }
                    itemRv.setImageViewBitmap(
                        R.id.btn_mark_present,
                        WidgetThemeHelper.renderActionButton("✓", presentFill, palette.presentColor, presentText)
                    )

                    val isAbsent = s.status == SessionStatus.ABSENT
                    val absentFill = if (isAbsent) palette.absentColor else Color.TRANSPARENT
                    val absentText = if (isAbsent) Color.WHITE else palette.absentColor
                    itemRv.setImageViewBitmap(
                        R.id.btn_mark_absent,
                        WidgetThemeHelper.renderActionButton("✕", absentFill, palette.absentColor, absentText)
                    )

                    val presentIntent = Intent(context, TodayClassesWidgetProvider::class.java).apply {
                        action = ACTION_MARK_ATTENDANCE
                        putExtra(EXTRA_SESSION_ID, s.id)
                        putExtra(EXTRA_STATUS, SessionStatus.PRESENT.name)
                    }
                    val presentPending = PendingIntent.getBroadcast(
                        context,
                        (s.id * 4L + 1L).toInt(),
                        presentIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    itemRv.setOnClickPendingIntent(R.id.btn_mark_present, presentPending)

                    val absentIntent = Intent(context, TodayClassesWidgetProvider::class.java).apply {
                        action = ACTION_MARK_ATTENDANCE
                        putExtra(EXTRA_SESSION_ID, s.id)
                        putExtra(EXTRA_STATUS, SessionStatus.ABSENT.name)
                    }
                    val absentPending = PendingIntent.getBroadcast(
                        context,
                        (s.id * 4L + 2L).toInt(),
                        absentIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    itemRv.setOnClickPendingIntent(R.id.btn_mark_absent, absentPending)

                    views.addView(R.id.widget_today_container, itemRv)
                }
            }

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_today_header, openAppPendingIntent)

            val refreshIntent = Intent(context, TodayClassesWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1001,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_today_refresh, refreshPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    companion object {
        const val ACTION_MARK_ATTENDANCE = "com.atveyn.app.widget.ACTION_MARK_ATTENDANCE"
        const val ACTION_REFRESH = "com.atveyn.app.widget.ACTION_REFRESH_TODAY"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_STATUS = "extra_status"
    }
}
