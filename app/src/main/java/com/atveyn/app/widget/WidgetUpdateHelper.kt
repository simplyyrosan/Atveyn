package com.atveyn.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.atveyn.app.R

object WidgetUpdateHelper {

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)

        val todayComponent = ComponentName(appContext, TodayClassesWidgetProvider::class.java)
        val todayIds = manager.getAppWidgetIds(todayComponent)
        if (todayIds.isNotEmpty()) {
            manager.notifyAppWidgetViewDataChanged(todayIds, R.id.widget_today_list)
            val intent = Intent(appContext, TodayClassesWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, todayIds)
            }
            appContext.sendBroadcast(intent)
        }

        val weeklyComponent = ComponentName(appContext, WeeklyTimetableWidgetProvider::class.java)
        val weeklyIds = manager.getAppWidgetIds(weeklyComponent)
        if (weeklyIds.isNotEmpty()) {
            manager.notifyAppWidgetViewDataChanged(weeklyIds, R.id.widget_weekly_list)
            val intent = Intent(appContext, WeeklyTimetableWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, weeklyIds)
            }
            appContext.sendBroadcast(intent)
        }
    }
}
