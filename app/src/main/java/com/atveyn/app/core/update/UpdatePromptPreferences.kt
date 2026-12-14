package com.atveyn.app.core.update

import android.content.Context

object UpdatePromptPreferences {
    private const val PREFS_NAME = "atveyn_update_prompt_prefs"
    private const val KEY_SNOOZED_UNTIL = "snoozed_until_ms"
    private const val KEY_LAST_PROMPTED_VER = "last_prompted_version"
    private const val KEY_SKIPPED_VER = "skipped_version"
    private const val SNOOZE_DURATION_MS = 24L * 60L * 60L * 1000L // 24 hours

    fun shouldShowStartupPrompt(context: Context, remoteVersion: String): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val skipped = prefs.getString(KEY_SKIPPED_VER, null)
        if (skipped != null && skipped.equals(remoteVersion, ignoreCase = true)) {
            return false
        }
        val lastPrompted = prefs.getString(KEY_LAST_PROMPTED_VER, null)
        if (lastPrompted == null || !lastPrompted.equals(remoteVersion, ignoreCase = true)) {
            return true
        }
        val snoozedUntil = prefs.getLong(KEY_SNOOZED_UNTIL, 0L)
        return System.currentTimeMillis() >= snoozedUntil
    }

    fun remindLater(context: Context, remoteVersion: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_SNOOZED_UNTIL, System.currentTimeMillis() + SNOOZE_DURATION_MS)
            .putString(KEY_LAST_PROMPTED_VER, remoteVersion)
            .apply()
    }

    fun skipVersion(context: Context, remoteVersion: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SKIPPED_VER, remoteVersion)
            .putString(KEY_LAST_PROMPTED_VER, remoteVersion)
            .apply()
    }
}
