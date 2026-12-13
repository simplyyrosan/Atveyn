package com.atveyn.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.atveyn.app.R

object WidgetUpdateHelper {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            refreshTodayWidget(appContext)
            refreshWeeklyWidget(appContext)
        }
    }

    fun refreshTodayWidget(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val todayComponent = ComponentName(appContext, TodayClassesWidgetProvider::class.java)
        val todayIds = manager.getAppWidgetIds(todayComponent)
        if (todayIds.isNotEmpty()) {
            val intent = Intent(appContext, TodayClassesWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, todayIds)
            }
            appContext.sendBroadcast(intent)
        }
    }

    fun refreshWeeklyWidget(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            val manager = AppWidgetManager.getInstance(appContext)
            val weeklyComponent = ComponentName(appContext, WeeklyTimetableWidgetProvider::class.java)
            val weeklyIds = manager.getAppWidgetIds(weeklyComponent)
            if (weeklyIds.isNotEmpty()) {
                val intent = Intent(appContext, WeeklyTimetableWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, weeklyIds)
                }
                appContext.sendBroadcast(intent)
                manager.notifyAppWidgetViewDataChanged(weeklyIds, R.id.widget_weekly_list)
                mainHandler.postDelayed({
                    manager.notifyAppWidgetViewDataChanged(weeklyIds, R.id.widget_weekly_list)
                }, 180L)
            }
        }
    }
}
