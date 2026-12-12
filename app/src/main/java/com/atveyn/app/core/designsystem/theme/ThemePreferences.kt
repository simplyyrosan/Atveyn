package com.atveyn.app.core.designsystem.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.atveyn.app.widget.WidgetUpdateHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AtveynThemePreset(
    val id: String,
    val label: String,
    val accentHex: String
) {
    KALO_LIME("kalo_lime", "Kalo Lime", "#B5F36D"),
    PULSE_ROSE("pulse_rose", "Pulse Rose", "#FF3B6B"),
    SOLARIS_AMBER("solaris_amber", "Solaris Amber", "#FF7A2F"),
    TELEMETRY_RED("telemetry_red", "Telemetry Red", "#EF4444"),
    AETHER_VIOLET("aether_violet", "Aether Violet", "#7C5CFC"),
    EMERALD_MINT("emerald_mint", "Emerald Mint", "#22C55E"),
    CUSTOM("custom", "Custom", "#B5F36D");

    companion object {
        fun fromId(id: String): AtveynThemePreset =
            entries.firstOrNull { it.id == id } ?: KALO_LIME

        val curated: List<AtveynThemePreset>
            get() = listOf(KALO_LIME, PULSE_ROSE, SOLARIS_AMBER, TELEMETRY_RED, AETHER_VIOLET, EMERALD_MINT)
    }
}

data class ThemeCustomization(
    val presetId: String = AtveynThemePreset.KALO_LIME.id,
    val accentHex: String = AtveynThemePreset.KALO_LIME.accentHex
) {
    val accentColor: Color
        get() = parseHexColor(accentHex, Color(0xFFB5F36D))
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFFB5F36D)): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun Color.toHexString(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

object ThemePreferences {
    private const val PREFS_NAME = "atveyn_theme_prefs"
    private const val KEY_PRESET_ID = "theme_preset_id"
    private const val KEY_ACCENT_HEX = "theme_accent_hex"

    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(ThemeCustomization())
    val state: StateFlow<ThemeCustomization> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        val presetId = p.getString(KEY_PRESET_ID, AtveynThemePreset.KALO_LIME.id) ?: AtveynThemePreset.KALO_LIME.id
        val hex = p.getString(KEY_ACCENT_HEX, AtveynThemePreset.KALO_LIME.accentHex) ?: AtveynThemePreset.KALO_LIME.accentHex
        _state.value = ThemeCustomization(presetId = presetId, accentHex = hex)
    }

    fun selectPreset(context: Context, preset: AtveynThemePreset) {
        init(context)
        prefs?.edit()
            ?.putString(KEY_PRESET_ID, preset.id)
            ?.putString(KEY_ACCENT_HEX, preset.accentHex)
            ?.apply()
        _state.value = ThemeCustomization(presetId = preset.id, accentHex = preset.accentHex)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }

    fun setCustomColor(context: Context, hex: String) {
        init(context)
        val normalized = parseHexColor(hex).toHexString()
        prefs?.edit()
            ?.putString(KEY_PRESET_ID, AtveynThemePreset.CUSTOM.id)
            ?.putString(KEY_ACCENT_HEX, normalized)
            ?.apply()
        _state.value = ThemeCustomization(presetId = AtveynThemePreset.CUSTOM.id, accentHex = normalized)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }
}
