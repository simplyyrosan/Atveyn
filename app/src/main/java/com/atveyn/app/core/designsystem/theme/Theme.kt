package com.atveyn.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

@Immutable
data class AtveynPalette(
    val accent: Color,
    val accentFill: Color,
    val onAccentFill: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val accentLight: Color,
    val statusPresent: Color,
    val statusAbsent: Color,
    val statusWarning: Color,
    val statusPending: Color,
    val statusCancelled: Color,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val isDark: Boolean
)

@Immutable
data class ExtendedGlassColors(
    val cardBackground: Color,
    val cardBackgroundElevated: Color,
    val cardBackgroundHighlight: Color,
    val cardBorder: Brush,
    val cardBorderSubtle: Brush,
    val brandGradient: Brush,
    val subtleOverlay: Color,
    val isDark: Boolean
)

val LocalAtveynPalette = staticCompositionLocalOf {
    AtveynPalette(
        accent = Color(0xFFB5F36D),
        accentFill = Color(0xFFB5F36D),
        onAccentFill = Color(0xFF090B0E),
        accentSoft = Color(0x24B5F36D),
        accentBorder = Color(0x55B5F36D),
        accentLight = Color(0xFFC8F78E),
        statusPresent = Color(0xFF7CEB4D),
        statusAbsent = Color(0xFFEF4444),
        statusWarning = Color(0xFFF59E0B),
        statusPending = Color(0xFFB5F36D),
        statusCancelled = Color(0xFF7B8499),
        bg = DarkBg,
        surface = DarkSurface,
        surfaceElevated = DarkSurfaceElevated,
        surfaceHighlight = DarkSurfaceHighlight,
        border = DarkSurfaceBorder,
        textPrimary = Color.White,
        textSecondary = Color(0xFF8E96A8),
        isDark = true
    )
}

val LocalGlassColors = staticCompositionLocalOf {
    ExtendedGlassColors(
        cardBackground = DarkSurface,
        cardBackgroundElevated = DarkSurfaceElevated,
        cardBackgroundHighlight = DarkSurfaceHighlight,
        cardBorder = CardBorderGradient,
        cardBorderSubtle = Brush.verticalGradient(listOf(DarkSurfaceBorder, Color.Transparent)),
        brandGradient = BrandGradient,
        subtleOverlay = GlassOverlayDark,
        isDark = true
    )
}

object AtveynTheme {
    val glass: ExtendedGlassColors
        @Composable
        get() = LocalGlassColors.current

    val palette: AtveynPalette
        @Composable
        get() = LocalAtveynPalette.current
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun AtveynTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    ThemePreferences.init(context)
    val customization by ThemePreferences.state.collectAsState()

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val rawAccent = customization.accentColor
    val accent = legibleAccent(rawAccent, darkTheme)
    val accentLight = lerp(rawAccent, Color.White, 0.30f)
    val onAccentFill = contrastTextOn(rawAccent)

    // Monochromatic & cohesive theme-blended status variants
    val statusPresent = accent
    val statusPending = if (darkTheme) accentLight else lerp(accent, Color.Black, 0.14f)
    val statusWarning = lerp(accent, Color(0xFFF59E0B), 0.38f)
    val statusAbsent = lerp(
        accent,
        if (darkTheme) Color(0xFFFF4D6D) else Color(0xFFDC2626),
        0.78f
    )
    val statusCancelled = if (darkTheme) Color(0xFF7B8499) else Color(0xFF64748B)

    val palette = if (darkTheme) {
        AtveynPalette(
            accent = accent,
            accentFill = rawAccent,
            onAccentFill = onAccentFill,
            accentSoft = accent.copy(alpha = 0.16f),
            accentBorder = accent.copy(alpha = 0.36f),
            accentLight = accentLight,
            statusPresent = statusPresent,
            statusAbsent = statusAbsent,
            statusWarning = statusWarning,
            statusPending = statusPending,
            statusCancelled = statusCancelled,
            bg = DarkBg,
            surface = DarkSurface,
            surfaceElevated = DarkSurfaceElevated,
            surfaceHighlight = DarkSurfaceHighlight,
            border = DarkSurfaceBorder,
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFF8E96A8),
            isDark = true
        )
    } else {
        AtveynPalette(
            accent = accent,
            accentFill = rawAccent,
            onAccentFill = onAccentFill,
            accentSoft = accent.copy(alpha = 0.13f),
            accentBorder = accent.copy(alpha = 0.32f),
            accentLight = accentLight,
            statusPresent = statusPresent,
            statusAbsent = statusAbsent,
            statusWarning = statusWarning,
            statusPending = statusPending,
            statusCancelled = statusCancelled,
            bg = LightBg,
            surface = LightSurface,
            surfaceElevated = LightSurfaceElevated,
            surfaceHighlight = LightSurfaceHighlight,
            border = LightBorder,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            isDark = false
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = rawAccent,
            onPrimary = onAccentFill,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = accentLight,
            secondary = Cyan500,
            onSecondary = Color.Black,
            secondaryContainer = CyanSubtle,
            onSecondaryContainer = Cyan400,
            background = DarkBg,
            onBackground = palette.textPrimary,
            surface = DarkSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = DarkSurfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = DarkSurfaceBorder,
            outlineVariant = DarkSurfaceHighlight
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = contrastTextOn(accent),
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = accent,
            secondary = Cyan500,
            onSecondary = Color.White,
            secondaryContainer = CyanSubtle,
            onSecondaryContainer = Cyan500,
            background = LightBg,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceElevated,
            onSurfaceVariant = LightTextSecondary,
            outline = LightBorder,
            outlineVariant = LightSurfaceHighlight
        )
    }

    val brandBrush = Brush.horizontalGradient(listOf(rawAccent, accentLight))
    val glassColors = if (darkTheme) {
        ExtendedGlassColors(
            cardBackground = DarkSurface,
            cardBackgroundElevated = DarkSurfaceElevated,
            cardBackgroundHighlight = DarkSurfaceHighlight,
            cardBorder = Brush.verticalGradient(
                listOf(
                    accent.copy(alpha = 0.24f),
                    DarkSurfaceBorder
                )
            ),
            cardBorderSubtle = Brush.verticalGradient(
                listOf(
                    DarkSurfaceBorder,
                    Color(0x18232734)
                )
            ),
            brandGradient = brandBrush,
            subtleOverlay = GlassOverlayDark,
            isDark = true
        )
    } else {
        ExtendedGlassColors(
            cardBackground = LightSurface,
            cardBackgroundElevated = LightSurfaceElevated,
            cardBackgroundHighlight = LightSurfaceHighlight,
            cardBorder = Brush.verticalGradient(
                listOf(
                    LightBorder,
                    Color(0xFFE2E8F0)
                )
            ),
            cardBorderSubtle = Brush.verticalGradient(
                listOf(
                    LightBorder,
                    Color(0x80E2E8F0)
                )
            ),
            brandGradient = brandBrush,
            subtleOverlay = GlassOverlayLight,
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalGlassColors provides glassColors,
        LocalAtveynPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
