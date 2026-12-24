package com.atveyn.app.feature.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.components.GlassCard
import com.atveyn.app.core.designsystem.components.StatusBadge
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.designsystem.theme.SpaceGroteskFamily
import com.atveyn.app.core.designsystem.theme.StatusAmber
import com.atveyn.app.core.designsystem.theme.StatusGreen
import com.atveyn.app.core.designsystem.theme.StatusRed
import com.atveyn.app.core.model.AttendanceStatusType
import com.atveyn.app.core.model.SubjectAttendanceSummary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onNavigateToSubjectDetail: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val palette = AtveynTheme.palette

    var simulatorSubjectId by remember(uiState.subjectSummaries) {
        mutableLongStateOf(uiState.subjectSummaries.firstOrNull()?.subjectId ?: -1L)
    }
    var futureAttendCount by remember { mutableIntStateOf(3) }
    var futureMissCount by remember { mutableIntStateOf(0) }
    var subjectDropdownExpanded by remember { mutableStateOf(false) }

    val selectedSub = uiState.subjectSummaries.firstOrNull { it.subjectId == simulatorSubjectId }
        ?: uiState.subjectSummaries.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Analytics & Simulator",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Trends, stat table & what-if engine",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = palette.bg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Trend Chart Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    TrendChart(
                        weeklyTrends = uiState.weeklyTrends,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            // Improved Subject Telemetry Stat Table
            if (uiState.subjectSummaries.isNotEmpty()) {
                item {
                    SubjectStatTableCard(
                        summaries = uiState.subjectSummaries,
                        onSubjectClick = onNavigateToSubjectDetail
                    )
                }
            }

            // Interactive What-If Attendance Simulator
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Attendance Simulator",
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Predict how future classes impact your goal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accentSoft)
                                    .border(1.dp, palette.accentBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "WHAT-IF",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Subject Selector Pill
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surfaceHighlight)
                                    .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
                                    .clickable { subjectDropdownExpanded = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedSub?.let { "${it.subjectName} (${it.subjectCode})" } ?: "Select Subject",
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = palette.textSecondary
                                )
                            }

                            DropdownMenu(
                                expanded = subjectDropdownExpanded,
                                onDismissRequest = { subjectDropdownExpanded = false }
                            ) {
                                for (sub in uiState.subjectSummaries) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${sub.subjectName} (${sub.subjectCode})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = {
                                            simulatorSubjectId = sub.subjectId
                                            subjectDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (selectedSub != null) {
                            Spacer(modifier = Modifier.height(12.dp))

                            SimulatorStepperRow(
                                label = "Attend Next Classes",
                                dotColor = palette.statusPresent,
                                count = futureAttendCount,
                                onDecrement = { if (futureAttendCount > 0) futureAttendCount-- },
                                onIncrement = { futureAttendCount++ }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            SimulatorStepperRow(
                                label = "Miss Next Classes",
                                dotColor = palette.statusAbsent,
                                count = futureMissCount,
                                onDecrement = { if (futureMissCount > 0) futureMissCount-- },
                                onIncrement = { futureMissCount++ }
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            val simPresent = selectedSub.presentCount + futureAttendCount
                            val simConducted = selectedSub.conductedCount + futureAttendCount + futureMissCount
                            val simPct = if (simConducted == 0) null else (simPresent.toDouble() / simConducted) * 100.0
                            val simColor = when {
                                simPct == null -> palette.textSecondary
                                simPct >= selectedSub.targetThreshold -> palette.statusPresent
                                simPct >= selectedSub.targetThreshold - 5.0 -> palette.statusWarning
                                else -> palette.statusAbsent
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(simColor.copy(alpha = 0.12f))
                                    .border(1.dp, simColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Projected Attendance",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Text(
                                            text = simPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = simColor,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Current: ${selectedSub.attendancePercentage?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A"} • Target: ${String.format(Locale.US, "%.0f%%", selectedSub.targetThreshold)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimulatorStepperRow(
    label: String,
    dotColor: Color,
    count: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val palette = AtveynTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceHighlight)
            .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Decrease",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = "$count",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 12.dp),
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(dotColor.copy(alpha = 0.18f))
                    .border(1.dp, dotColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Increase",
                    tint = dotColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Clean, tabular Subject Stat Table with strict column weights and overflow protection.
 */
@Composable
fun SubjectStatTableCard(
    summaries: List<SubjectAttendanceSummary>,
    onSubjectClick: (Long) -> Unit
) {
    val palette = AtveynTheme.palette
    val trackColor = if (palette.isDark) Color(0xFF1E222E) else Color(0xFFE5E9F0)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Subject Stat Table",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap any row for calendar & history",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${summaries.size} TOTAL",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceHighlight)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUBJECT",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1.9f),
                    maxLines = 1
                )
                Text(
                    text = "RATIO",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(0.85f),
                    maxLines = 1
                )
                Text(
                    text = "PCT",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.85f),
                    maxLines = 1
                )
                Text(
                    text = "MARGIN",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.95f),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            summaries.forEachIndexed { index, summary ->
                val statusColor = when (summary.statusType) {
                    AttendanceStatusType.ON_TRACK -> palette.statusPresent
                    AttendanceStatusType.WARNING -> palette.statusWarning
                    AttendanceStatusType.SHORTAGE -> palette.statusAbsent
                    AttendanceStatusType.NO_DATA -> palette.textSecondary
                }
                val subjectColor = try {
                    Color(android.graphics.Color.parseColor(summary.colorHex))
                } catch (_: Exception) {
                    palette.accent
                }
                val progress = summary.attendancePercentage?.let { (it / 100.0).toFloat().coerceIn(0f, 1f) } ?: 0f
                val marginLabel = when {
                    summary.statusType == AttendanceStatusType.SHORTAGE && summary.classesNeeded > 0 ->
                        if (summary.classesNeeded == Int.MAX_VALUE) "100% unreachable" else "-${summary.classesNeeded} cls"
                    summary.statusType == AttendanceStatusType.ON_TRACK && summary.marginClasses > 0 ->
                        if (summary.marginClasses == Int.MAX_VALUE) "∞ skip" else "+${summary.marginClasses} skip"
                    summary.conductedCount == 0 -> "—"
                    else -> "0"
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSubjectClick(summary.subjectId) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1.9f).padding(end = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(subjectColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = summary.subjectName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${summary.presentCount}/${summary.conductedCount}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.85f),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = summary.attendancePercentage?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.85f),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = marginLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.95f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = statusColor,
                        trackColor = trackColor,
                        strokeCap = StrokeCap.Round
                    )
                }

                if (index < summaries.lastIndex) {
                    HorizontalDivider(
                        color = palette.border.copy(alpha = 0.6f),
                        thickness = 0.8.dp
                    )
                }
            }
        }
    }
}
