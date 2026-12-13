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
import com.atveyn.app.core.util.DateTimeUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

@AndroidEntryPoint
class WeeklyTimetableWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var database: AtveynDatabase

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            WidgetUpdateHelper.refreshAllWidgets(context)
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
                val activeEntries = database.timetableDao().getAllEntries().filter { it.isActive }
                val today = LocalDate.now()
                val todayDow = DateTimeUtils.dayOfWeekInt(today)
                val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekEnd = weekStart.plusDays(6)
                val weekSessions = database.classSessionDao().getSessionsBetweenDates(
                    DateTimeUtils.formatDate(weekStart),
                    DateTimeUtils.formatDate(weekEnd)
                )
                val weekPresent = weekSessions.count { it.status == SessionStatus.PRESENT }
                val weekAbsent = weekSessions.count { it.status == SessionStatus.ABSENT }
                val dividerBitmap = WidgetThemeHelper.renderDotDivider(palette.textSecondary)

                val dayViews = listOf(
                    1 to R.id.day_mon to "MON",
                    2 to R.id.day_tue to "TUE",
                    3 to R.id.day_wed to "WED",
                    4 to R.id.day_thu to "THU",
                    5 to R.id.day_fri to "FRI",
                    6 to R.id.day_sat to "SAT",
                    7 to R.id.day_sun to "SUN"
                )

                appWidgetIds.forEach { appWidgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_weekly_timetable)

                    views.setInt(
                        R.id.widget_weekly_root,
                        "setBackgroundResource",
                        if (palette.isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
                    )
                    views.setTextColor(R.id.widget_weekly_kicker, palette.accentColor)
                    views.setTextColor(R.id.widget_weekly_count, palette.textSecondary)
                    views.setTextColor(R.id.widget_weekly_empty, palette.textSecondary)
                    views.setTextViewText(R.id.widget_weekly_count, "${weekPresent}P • ${weekAbsent}A")
                    views.setImageViewBitmap(R.id.widget_weekly_divider, dividerBitmap)

                    dayViews.forEach { (pair, label) ->
                        val (dow, viewId) = pair
                        val isToday = dow == todayDow
                        views.setTextViewText(viewId, if (isToday) "•$label" else label)
                        views.setTextColor(viewId, if (isToday) palette.accentColor else palette.textSecondary)
                    }

                    if (activeEntries.isEmpty()) {
                        views.setViewVisibility(R.id.widget_weekly_empty, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_weekly_list, View.GONE)
                    } else {
                        views.setViewVisibility(R.id.widget_weekly_empty, View.GONE)
                        views.setViewVisibility(R.id.widget_weekly_list, View.VISIBLE)
                    }

                    val serviceIntent = Intent(context, WeeklyWidgetService::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                    }
                    views.setRemoteAdapter(R.id.widget_weekly_list, serviceIntent)

                    val openAppIntent = Intent(context, MainActivity::class.java)
                    val openAppPendingIntent = PendingIntent.getActivity(
                        context,
                        1,
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_weekly_header, openAppPendingIntent)

                    val refreshIntent = Intent(context, WeeklyTimetableWidgetProvider::class.java).apply {
                        action = ACTION_REFRESH
                    }
                    val refreshPendingIntent = PendingIntent.getBroadcast(
                        context,
                        1002,
                        refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_weekly_refresh, refreshPendingIntent)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                    appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_weekly_list)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.atveyn.app.widget.ACTION_REFRESH_WEEKLY"
    }
}
