package com.atveyn.app.feature.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.designsystem.theme.RedGradient
import com.atveyn.app.core.designsystem.theme.SpaceGroteskFamily
import com.atveyn.app.core.designsystem.theme.StatusGreen
import com.atveyn.app.core.designsystem.theme.StatusRed
import java.util.Locale
import kotlin.math.max

@Composable
fun TrendChart(
    weeklyTrends: List<WeeklyTrendItem>,
    modifier: Modifier = Modifier
) {
    val palette = AtveynTheme.palette
    val maxCount = max(5, weeklyTrends.maxOfOrNull { it.presentCount + it.absentCount } ?: 5)
    val guideLineColor = palette.border.copy(alpha = 0.7f)
    val baselineColor = palette.border
    val slotTrackColor = palette.surfaceHighlight

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Weekly Activity Trend",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Present vs Absent logging history",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FluentLegendItem("Present", palette.statusPresent)
                FluentLegendItem("Absent", palette.statusAbsent)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (weeklyTrends.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No attendance data logged yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        } else {
            val presentBrush = Brush.verticalGradient(listOf(palette.statusPresent, palette.statusPresent.copy(alpha = 0.72f)))
            val absentBrush = Brush.verticalGradient(listOf(palette.statusAbsent, palette.statusAbsent.copy(alpha = 0.72f)))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(138.dp)
            ) {
                val canvasWidth = size.width
                val canvasHeight = size.height
                val numItems = weeklyTrends.size

                val slotWidth = canvasWidth / numItems
                val barWidth = 13.dp.toPx().coerceAtMost(slotWidth * 0.34f)
                val gap = 4.dp.toPx()
                val topPadding = 12.dp.toPx()
                val usableHeight = canvasHeight - topPadding

                val y75 = canvasHeight - (usableHeight * 0.75f)
                drawLine(
                    color = guideLineColor,
                    start = Offset(0f, y75),
                    end = Offset(canvasWidth, y75),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                drawLine(
                    color = baselineColor,
                    start = Offset(0f, canvasHeight - 1.dp.toPx()),
                    end = Offset(canvasWidth, canvasHeight - 1.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx()
                )

                for (i in 0 until numItems) {
                    val item = weeklyTrends[i]
                    val centerX = slotWidth * i + (slotWidth / 2)

                    val slotBgLeft = centerX - barWidth - (gap / 2)
                    val slotBgWidth = (barWidth * 2) + gap
                    drawRoundRect(
                        color = slotTrackColor,
                        topLeft = Offset(slotBgLeft, topPadding),
                        size = Size(slotBgWidth, usableHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    val presentHeight = if (maxCount > 0) (item.presentCount.toFloat() / maxCount) * usableHeight else 0f
                    val absentHeight = if (maxCount > 0) (item.absentCount.toFloat() / maxCount) * usableHeight else 0f

                    val pLeft = centerX - barWidth - (gap / 2)
                    val pTop = canvasHeight - presentHeight
                    if (presentHeight > 0) {
                        drawRoundRect(
                            brush = presentBrush,
                            topLeft = Offset(pLeft, pTop),
                            size = Size(barWidth, presentHeight),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }

                    val aLeft = centerX + (gap / 2)
                    val aTop = canvasHeight - absentHeight
                    if (absentHeight > 0) {
                        drawRoundRect(
                            brush = absentBrush,
                            topLeft = Offset(aLeft, aTop),
                            size = Size(barWidth, absentHeight),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                for (item in weeklyTrends) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = item.percentage?.let { String.format(Locale.US, "%.0f%%", it) } ?: "—",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = item.percentage?.let { if (it >= 75.0) palette.statusPresent else palette.statusAbsent }
                                ?: palette.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.weekLabel,
                            fontSize = 10.5.sp,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FluentLegendItem(label: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}
