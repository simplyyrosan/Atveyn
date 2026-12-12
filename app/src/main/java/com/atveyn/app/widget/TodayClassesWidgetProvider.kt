package com.atveyn.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.atveyn.app.MainActivity
import com.atveyn.app.R
import com.atveyn.app.core.database.AtveynDatabase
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
                        WidgetUpdateHelper.refreshAllWidgets(context)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_REFRESH -> {
                WidgetUpdateHelper.refreshAllWidgets(context)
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
                val settings = database.appSettingsDao().getSettings()
                val palette = WidgetThemeHelper.resolvePalette(context, settings?.themeMode)
                val todayDate = DateTimeUtils.todayDate()
                val sessions = database.classSessionDao().getSessionsForDate(todayDate)
                val allSessions = database.classSessionDao().getAllSessions()
                val isPaused = AttendanceControlPreferences.isAttendancePaused(context)

                val totalConducted = allSessions.count {
                    it.status == SessionStatus.PRESENT || it.status == SessionStatus.ABSENT
                }
                val totalPresent = allSessions.count { it.status == SessionStatus.PRESENT }
                val overallPct = if (totalConducted > 0) (totalPresent * 100.0 / totalConducted) else 100.0

                val todayPresent = sessions.count { it.status == SessionStatus.PRESENT }
                val todayTotal = sessions.size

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

                    // Empty state visibility
                    if (todayTotal == 0) {
                        views.setViewVisibility(R.id.widget_today_empty, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_today_list, View.GONE)
                    } else {
                        views.setViewVisibility(R.id.widget_today_empty, View.GONE)
                        views.setViewVisibility(R.id.widget_today_list, View.VISIBLE)
                    }

                    // Bind RemoteViewsService
                    val serviceIntent = Intent(context, TodayWidgetService::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                    }
                    views.setRemoteAdapter(R.id.widget_today_list, serviceIntent)

                    // PendingIntent template for Present/Absent buttons inside ListView
                    val actionTemplateIntent = Intent(context, TodayClassesWidgetProvider::class.java).apply {
                        action = ACTION_MARK_ATTENDANCE
                    }
                    val actionTemplatePendingIntent = PendingIntent.getBroadcast(
                        context,
                        appWidgetId,
                        actionTemplateIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    )
                    views.setPendingIntentTemplate(R.id.widget_today_list, actionTemplatePendingIntent)

                    // Header tap opens MainActivity
                    val openAppIntent = Intent(context, MainActivity::class.java)
                    val openAppPendingIntent = PendingIntent.getActivity(
                        context,
                        0,
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_today_header, openAppPendingIntent)

                    // Refresh button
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
                    appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_today_list)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_ATTENDANCE = "com.atveyn.app.widget.ACTION_MARK_ATTENDANCE"
        const val ACTION_REFRESH = "com.atveyn.app.widget.ACTION_REFRESH_TODAY"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_STATUS = "extra_status"
    }
}
