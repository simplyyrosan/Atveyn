package com.atveyn.app.core.util

import android.content.Context
import android.content.SharedPreferences
import com.atveyn.app.widget.WidgetUpdateHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores lightweight operational controls (such as Attendance Pause mode)
 * accessible synchronously by BroadcastReceivers, Workers, and ViewModels.
 */
object AttendanceControlPreferences {
    private const val PREFS_NAME = "atveyn_control_prefs"
    private const val KEY_ATTENDANCE_PAUSED = "attendance_paused"

    private var prefs: SharedPreferences? = null
    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        _isPaused.value = p.getBoolean(KEY_ATTENDANCE_PAUSED, false)
    }

    fun isAttendancePaused(context: Context): Boolean {
        init(context)
        return _isPaused.value
    }

    fun setAttendancePaused(context: Context, paused: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_ATTENDANCE_PAUSED, paused)?.apply()
        _isPaused.value = paused
        WidgetUpdateHelper.refreshAllWidgets(context)
    }
}
