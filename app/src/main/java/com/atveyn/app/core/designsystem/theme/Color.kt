package com.atveyn.app.core.designsystem.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// ============================================================================
// Atveyn Dynamic Obsidian & Daylight Palette
// Deep obsidian dark mode (#07080B -> #111319 -> #171A22)
// Crisp daylight light mode (#F3F5F8 -> #FFFFFF -> #EEF2F6)
// Dynamic user-selectable accent with automatic contrast & surface tinting.
// ============================================================================

val DarkBg = Color(0xFF07080B)
val DarkSurface = Color(0xFF111319)
val DarkSurfaceElevated = Color(0xFF171A22)
val DarkSurfaceHighlight = Color(0xFF1E222D)
val DarkSurfaceBorder = Color(0xFF232734)
val DarkSurfaceBorderSubtle = Color(0x14FFFFFF)

// Backwards-compatible aliases
val Navy950 = DarkBg
val Navy900 = DarkSurface
val Navy850 = DarkSurfaceElevated
val Navy800 = DarkSurfaceHighlight
val Navy700 = DarkSurfaceBorder

// Default Brand Accents (used as fallbacks/compatibility)
val BrandViolet = Color(0xFFB5F36D)
val BrandVioletLight = Color(0xFFC8F78E)
val BrandVioletDark = Color(0xFF5D9E18)
val BrandVioletGlow = Color(0x35B5F36D)
val BrandVioletSubtle = Color(0x1CB5F36D)

val Indigo600 = BrandVioletDark
val Indigo500 = BrandViolet
val Indigo400 = BrandVioletLight

// Secondary Cyan / Electric Sky
val Cyan500 = Color(0xFF06B6D4)
val Cyan400 = Color(0xFF22D3EE)
val CyanGlow = Color(0x2806B6D4)
val CyanSubtle = Color(0x1806B6D4)

// First-Class Light Palette (Crisp Paper + Alabaster + Subtle Hairlines)
val LightBg = Color(0xFFF3F5F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceTranslucent = Color(0xF2FFFFFF)
val LightSurfaceElevated = Color(0xFFF8FAFC)
val LightSurfaceHighlight = Color(0xFFEEF2F6)
val LightSurfaceBorder = Color(0xFFE2E8F0)
val LightBorder = Color(0xFFE2E8F0)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF64748B)

// Attendance Status Colors
val StatusGreen = Color(0xFF10B981)
val StatusGreenBg = Color(0x2210B981)
val StatusGreenBorder = Color(0x4510B981)
val StatusGreenGlow = Color(0x3510B981)

val StatusAmber = Color(0xFFF59E0B)
val StatusAmberBg = Color(0x22F59E0B)
val StatusAmberBorder = Color(0x45F59E0B)
val StatusAmberGlow = Color(0x35F59E0B)

val StatusRed = Color(0xFFEF4444)
val StatusRedBg = Color(0x22EF4444)
val StatusRedBorder = Color(0x45EF4444)
val StatusRedGlow = Color(0x35EF4444)

val StatusPending = Color(0xFF8B5CF6)
val StatusPendingBg = Color(0x228B5CF6)
val StatusCancelled = Color(0xFF64748B)
val StatusCancelledBg = Color(0x1F64748B)

// Glass Borders & Overlays
val GlassBorderDark = Color(0x30FFFFFF)
val GlassBorderLight = Color(0x40CBD5E1)
val GlassOverlayDark = Color(0x10FFFFFF)
val GlassOverlayLight = Color(0x70FFFFFF)

// Default Gradients
val BrandGradient = Brush.horizontalGradient(listOf(BrandViolet, BrandVioletLight))
val BrandGradientVertical = Brush.verticalGradient(listOf(BrandViolet, BrandVioletLight))
val GreenGradient = Brush.horizontalGradient(listOf(Color(0xFF10B981), Color(0xFF34D399)))
val AmberGradient = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)))
val RedGradient = Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFFF87171)))
val CardBorderGradient = Brush.verticalGradient(
    listOf(
        Color(0x28FFFFFF),
        Color(0x0AFFFFFF)
    )
)

/**
 * Computes WCAG-aware foreground color (dark obsidian or pure white) for any accent fill.
 */
fun contrastTextOn(background: Color): Color =
    if (background.luminance() > 0.44f) Color(0xFF090B0E) else Color.White

/**
 * Ensures text/icon accent colors remain legible in Light Mode even for bright colors like Lime or Mint.
 */
fun legibleAccent(accent: Color, isDark: Boolean): Color {
    if (isDark) return accent
    return if (accent.luminance() > 0.48f) lerp(accent, Color.Black, 0.36f) else accent
}

// Subject Palette Colors for user selection
val SubjectPalette = listOf(
    Color(0xFFB5F36D), // Lime
    Color(0xFF7C5CFC), // Electric Violet
    Color(0xFF06B6D4), // Cyan
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber
    Color(0xFFFF3B6B), // Pulse Rose
    Color(0xFF3B82F6), // Royal Blue
    Color(0xFF14B8A6), // Teal
    Color(0xFFFF7A2F), // Solaris Orange
    Color(0xFFE11D48), // Crimson
    Color(0xFF84CC16), // Acid Green
    Color(0xFF6366F1)  // Blurple
)
