package com.atveyn.app.core.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dot-Matrix Concentric Telemetry Ring inspired by the DeerFlow/Nothing precision HUD.
 */
@Composable
fun CircularAttendanceProgress(
    percentage: Double?,
    targetThreshold: Double,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    strokeWidth: Dp = 13.dp
) {
    val palette = AtveynTheme.palette
    val targetFraction = percentage?.let { (it.coerceIn(0.0, 100.0) / 100.0).toFloat() } ?: 0f

    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "dot_ring_progress"
    )

    val activeColor = when {
        percentage == null -> palette.textSecondary
        percentage >= targetThreshold -> palette.accentFill
        percentage >= targetThreshold - 5.0 -> palette.statusWarning
        else -> palette.statusAbsent
    }
    val inactiveColor = if (palette.isDark) Color(0xFF232734) else Color(0xFFDDE3EC)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerRadius = (this.size.minDimension / 2f) - 6.dp.toPx()
            val innerRadius = outerRadius - 9.dp.toPx()

            val outerDots = 40
            val innerDots = 28
            val activeOuterCount = (animatedFraction * outerDots).roundToInt()
            val activeInnerCount = (animatedFraction * innerDots).roundToInt()

            val outerDotRadius = if (size <= 100.dp) 1.6.dp.toPx() else 2.4.dp.toPx()
            val innerDotRadius = if (size <= 100.dp) 1.2.dp.toPx() else 1.8.dp.toPx()

            // Outer concentric dot ring
            for (i in 0 until outerDots) {
                val angleRad = Math.toRadians((-90.0 + (360.0 / outerDots) * i))
                val x = cx + (outerRadius * cos(angleRad)).toFloat()
                val y = cy + (outerRadius * sin(angleRad)).toFloat()
                val isLit = i < activeOuterCount
                drawCircle(
                    color = if (isLit) activeColor else inactiveColor,
                    radius = outerDotRadius,
                    center = Offset(x, y)
                )
            }

            // Inner concentric dot ring
            for (i in 0 until innerDots) {
                val angleRad = Math.toRadians((-90.0 + (360.0 / innerDots) * i))
                val x = cx + (innerRadius * cos(angleRad)).toFloat()
                val y = cy + (innerRadius * sin(angleRad)).toFloat()
                val isLit = i < activeInnerCount
                drawCircle(
                    color = if (isLit) activeColor.copy(alpha = 0.65f) else inactiveColor.copy(alpha = 0.55f),
                    radius = innerDotRadius,
                    center = Offset(x, y)
                )
            }
        }

        val percentFontSize = when {
            size <= 80.dp -> 12.sp
            size <= 100.dp -> 15.sp
            size <= 120.dp -> 18.sp
            else -> 25.sp
        }

        val targetFontSize = when {
            size <= 80.dp -> 8.sp
            size <= 100.dp -> 8.5.sp
            size <= 120.dp -> 9.sp
            else -> 10.sp
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 22.dp)
        ) {
            Text(
                text = percentage?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = percentFontSize,
                color = palette.textPrimary,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "GOAL ${String.format(Locale.US, "%.0f%%", targetThreshold)}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = targetFontSize,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Segmented dot-block target bar matching the chosen theme color.
 */
@Composable
fun SegmentedTargetBar(
    percentage: Double?,
    targetThreshold: Double,
    modifier: Modifier = Modifier,
    segments: Int = 20
) {
    val palette = AtveynTheme.palette
    val pct = (percentage ?: 0.0).coerceIn(0.0, 100.0)
    val filledCount = ((pct / 100.0) * segments).roundToInt().coerceIn(0, segments)
    val activeColor = when {
        percentage == null -> palette.textSecondary
        percentage >= targetThreshold -> palette.accentFill
        percentage >= targetThreshold - 5.0 -> palette.statusWarning
        else -> palette.statusAbsent
    }
    val emptyColor = if (palette.isDark) Color(0xFF1E222E) else Color(0xFFE5E9F0)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        repeat(segments) { idx ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (idx < filledCount) activeColor else emptyColor)
            )
        }
    }
}
