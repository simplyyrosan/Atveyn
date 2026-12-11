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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.theme.AmberGradient
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.GreenGradient
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.designsystem.theme.RedGradient
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CircularAttendanceProgress(
    percentage: Double?,
    targetThreshold: Double,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    strokeWidth: Dp = 13.dp
) {
    val palette = AtveynTheme.palette
    val sweepAngle = percentage?.let {
        ((it.coerceIn(0.0, 100.0) / 100.0) * 360f).toFloat()
    } ?: 0f

    val animatedSweep by animateFloatAsState(
        targetValue = sweepAngle,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "sweep_progress"
    )

    val gradient = when {
        percentage == null -> Brush.sweepGradient(listOf(palette.textSecondary, palette.border))
        percentage >= targetThreshold -> Brush.sweepGradient(listOf(palette.statusPresent, palette.accentLight, palette.statusPresent))
        percentage >= targetThreshold - 5.0 -> Brush.sweepGradient(listOf(palette.statusWarning, palette.statusWarning.copy(alpha = 0.7f)))
        else -> Brush.sweepGradient(listOf(palette.statusAbsent, palette.statusAbsent.copy(alpha = 0.75f)))
    }

    val trackColor = if (palette.isDark) Color(0xFF1D202C) else Color(0xFFE6EAF0)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val radius = (size.toPx() - strokePx) / 2

            drawCircle(
                color = trackColor,
                radius = radius,
                style = Stroke(width = strokePx)
            )

            if (animatedSweep > 0f) {
                drawArc(
                    brush = gradient,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        val percentFontSize = when {
            size <= 80.dp -> 12.sp
            size <= 100.dp -> 15.sp
            size <= 120.dp -> 18.sp
            else -> 24.sp
        }

        val targetFontSize = when {
            size <= 80.dp -> 8.sp
            size <= 100.dp -> 9.sp
            size <= 120.dp -> 9.5.sp
            else -> 10.5.sp
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = (strokeWidth + 4.dp))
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
                text = "Target ${String.format(Locale.US, "%.0f%%", targetThreshold)}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = targetFontSize,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * F1 Telemetry-inspired segmented LED target bar.
 */
@Composable
fun SegmentedTargetBar(
    percentage: Double?,
    targetThreshold: Double,
    modifier: Modifier = Modifier,
    segments: Int = 18
) {
    val palette = AtveynTheme.palette
    val pct = (percentage ?: 0.0).coerceIn(0.0, 100.0)
    val filledCount = ((pct / 100.0) * segments).roundToInt().coerceIn(0, segments)
    val activeColor = when {
        percentage == null -> palette.textSecondary
        percentage >= targetThreshold -> palette.statusPresent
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
                    .height(6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (idx < filledCount) activeColor else emptyColor)
            )
        }
    }
}
