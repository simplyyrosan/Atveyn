package com.atveyn.app.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.atveyn.app.core.designsystem.theme.ThemePreferences
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class WidgetPalette(
    val isDark: Boolean,
    val accentColor: Int,
    val presentColor: Int,
    val absentColor: Int,
    val pendingColor: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val trackColor: Int
)

object WidgetThemeHelper {

    fun resolvePalette(context: Context, themeMode: String? = "SYSTEM"): WidgetPalette {
        ThemePreferences.init(context)
        val accentHex = ThemePreferences.state.value.accentHex
        val accent = parseColorSafe(accentHex, Color.parseColor("#B5F36D"))

        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (themeMode?.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> systemDark
        }

        val effectiveAccent = if (!isDark && accentHex.equals("#B5F36D", ignoreCase = true)) {
            Color.parseColor("#4D7C0F")
        } else {
            accent
        }

        return if (isDark) {
            WidgetPalette(
                isDark = true,
                accentColor = effectiveAccent,
                presentColor = effectiveAccent,
                absentColor = Color.parseColor("#FB7185"),
                pendingColor = Color.parseColor("#667085"),
                textPrimary = Color.parseColor("#F5F7FA"),
                textSecondary = Color.parseColor("#98A2B3"),
                trackColor = Color.parseColor("#232836")
            )
        } else {
            WidgetPalette(
                isDark = false,
                accentColor = effectiveAccent,
                presentColor = effectiveAccent,
                absentColor = Color.parseColor("#E11D48"),
                pendingColor = Color.parseColor("#64748B"),
                textPrimary = Color.parseColor("#10131A"),
                textSecondary = Color.parseColor("#475467"),
                trackColor = Color.parseColor("#DDE3EC")
            )
        }
    }

    fun parseColorSafe(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(if (hex.startsWith("#")) hex else "#$hex")
        } catch (_: Exception) {
            fallback
        }
    }

    /**
     * Renders a 2-ring concentric dot-matrix attendance ring with percentage text in the center.
     */
    fun renderDotMatrixRing(
        percent: Double,
        accentColor: Int,
        trackColor: Int,
        textColor: Int,
        sizePx: Int = 128
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val outerCount = 22
        val innerCount = 14
        val outerR = sizePx * 0.41f
        val innerR = sizePx * 0.31f

        val clampedPct = percent.coerceIn(0.0, 100.0)
        val litOuter = ((clampedPct / 100.0) * outerCount).roundToInt()
        val litInner = ((clampedPct / 100.0) * innerCount).roundToInt()

        for (i in 0 until outerCount) {
            val angle = Math.toRadians((i.toDouble() / outerCount) * 360.0 - 90.0)
            val x = cx + (cos(angle) * outerR).toFloat()
            val y = cy + (sin(angle) * outerR).toFloat()
            dotPaint.color = if (i < litOuter) accentColor else trackColor
            dotPaint.alpha = if (i < litOuter) 255 else 140
            canvas.drawCircle(x, y, sizePx * 0.032f, dotPaint)
        }

        for (i in 0 until innerCount) {
            val angle = Math.toRadians((i.toDouble() / innerCount) * 360.0 - 90.0)
            val x = cx + (cos(angle) * innerR).toFloat()
            val y = cy + (sin(angle) * innerR).toFloat()
            dotPaint.color = if (i < litInner) accentColor else trackColor
            dotPaint.alpha = if (i < litInner) 165 else 90
            canvas.drawCircle(x, y, sizePx * 0.024f, dotPaint)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = sizePx * 0.21f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText("${clampedPct.roundToInt()}%", cx, textY, textPaint)

        return bmp
    }

    /**
     * Renders a horizontal dotted telemetry divider line.
     */
    fun renderDotDivider(color: Int, widthPx: Int = 480, heightPx: Int = 8): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 85
        }
        val cy = heightPx / 2f
        var x = 6f
        while (x < widthPx - 4f) {
            canvas.drawCircle(x, cy, 2.2f, paint)
            x += 12f
        }
        return bmp
    }

    /**
     * Renders a 4-dot vertical pulse column for each class row.
     */
    fun renderStatusDots(activeColor: Int, trackColor: Int, activeDots: Int = 4): Bitmap {
        val w = 24
        val h = 52
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 4) {
            val cy = 8f + i * 12f
            val isLit = (3 - i) < activeDots
            paint.color = if (isLit) activeColor else trackColor
            paint.alpha = if (isLit) 255 else 110
            canvas.drawCircle(w / 2f, cy, 3.8f, paint)
        }
        return bmp
    }

    /**
     * Renders a crisp rounded action button (✓ or ✕) with dot-matrix aesthetic.
     */
    fun renderActionButton(
        symbol: String,
        fillColor: Int,
        strokeColor: Int,
        textColor: Int,
        sizePx: Int = 72
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val r = sizePx * 0.28f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(2f, 2f, sizePx - 2f, sizePx - 2f, r, r, fillPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(2f, 2f, sizePx - 2f, sizePx - 2f, r, r, strokePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = sizePx * 0.44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val textY = sizePx / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(symbol, sizePx / 2f, textY, textPaint)
        return bmp
    }

    /**
     * Connected span position for Google Calendar / Tasks style multi-hour timetable blocks.
     */
    enum class CalendarSpan {
        EMPTY,
        SINGLE,
        TOP,
        MIDDLE,
        BOTTOM
    }

    /**
     * Renders a theme-aware connected Google Calendar / Tasks style cell bitmap.
     * TOP connects seamlessly downward, MIDDLE connects both ways, BOTTOM connects upward.
     */
    fun renderCalendarCell(
        label: String,
        span: CalendarSpan,
        accentColor: Int,
        fillColor: Int,
        textColor: Int,
        gridLineColor: Int,
        isDark: Boolean,
        widthPx: Int = 112,
        heightPx: Int = 84
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()

        // Subtle horizontal hour guide line (Google Calendar feel)
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridLineColor
            strokeWidth = 1.5f
        }
        if (span == CalendarSpan.EMPTY || span == CalendarSpan.SINGLE || span == CalendarSpan.TOP) {
            canvas.drawLine(0f, 1f, w, 1f, gridPaint)
        }

        if (span == CalendarSpan.EMPTY) {
            // Very subtle center dot in empty grid slots
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gridLineColor
                alpha = if (isDark) 130 else 150
            }
            canvas.drawCircle(w / 2f, h / 2f, 2.2f, dotPaint)
            return bmp
        }

        val padX = 2f
        val topGap = if (span == CalendarSpan.SINGLE || span == CalendarSpan.TOP) 4f else 0f
        val botGap = if (span == CalendarSpan.SINGLE || span == CalendarSpan.BOTTOM) 4f else 0f
        val top = topGap
        val bottom = h - botGap
        val left = padX
        val right = w - padX
        val corner = 14f

        val topLeftR = if (span == CalendarSpan.SINGLE || span == CalendarSpan.TOP) corner else 0f
        val topRightR = topLeftR
        val botLeftR = if (span == CalendarSpan.SINGLE || span == CalendarSpan.BOTTOM) corner else 0f
        val botRightR = botLeftR

        val radii = floatArrayOf(
            topLeftR, topLeftR,
            topRightR, topRightR,
            botRightR, botRightR,
            botLeftR, botLeftR
        )

        val rect = android.graphics.RectF(left, top, right, bottom)
        val path = android.graphics.Path().apply {
            addRoundRect(rect, radii, android.graphics.Path.Direction.CW)
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, bgPaint)

        // Clip inside event pill to draw Google Calendar-style left accent stripe cleanly
        canvas.save()
        canvas.clipPath(path)
        val stripeWidth = 8.5f
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(left, top, left + stripeWidth, bottom, stripePaint)

        // Subtle outer hairlines matching theme
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                if (isDark) 70 else 65,
                Color.red(accentColor),
                Color.green(accentColor),
                Color.blue(accentColor)
            )
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        if (span == CalendarSpan.SINGLE) {
            canvas.drawPath(path, borderPaint)
        } else {
            // Left/right border continues seamlessly, top/bottom drawn only at ends
            canvas.drawLine(right, top, right, bottom, borderPaint)
            if (span == CalendarSpan.TOP) {
                canvas.drawLine(left, top + 0.5f, right, top + 0.5f, borderPaint)
            } else if (span == CalendarSpan.BOTTOM) {
                canvas.drawLine(left, bottom - 0.5f, right, bottom - 0.5f, borderPaint)
            }
        }
        canvas.restore()

        // Draw subject code label on SINGLE and TOP rows only (clean connected look)
        if (label.isNotBlank() && (span == CalendarSpan.SINGLE || span == CalendarSpan.TOP)) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = 22f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val textX = left + stripeWidth + (right - (left + stripeWidth)) / 2f
            val textY = if (span == CalendarSpan.TOP) {
                // Slightly lower toward the seam so 2hr/3hr pill feels centered
                h * 0.58f - (textPaint.descent() + textPaint.ascent()) / 2f
            } else {
                (top + bottom) / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            }
            canvas.drawText(label, textX, textY, textPaint)
        }

        return bmp
    }
}
