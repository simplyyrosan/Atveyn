package com.atveyn.app.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.R
import com.atveyn.app.core.designsystem.components.CircularAttendanceProgress
import com.atveyn.app.core.designsystem.components.GlassCard
import com.atveyn.app.core.designsystem.components.SegmentedTargetBar
import com.atveyn.app.core.designsystem.components.SessionStatusBadge
import com.atveyn.app.core.designsystem.components.StatusBadge
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.designsystem.theme.SpaceGroteskFamily
import com.atveyn.app.core.designsystem.theme.contrastTextOn
import com.atveyn.app.core.model.AttendanceStatusType
import com.atveyn.app.core.model.ClassScheduleItem
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.model.SubjectAttendanceSummary
import com.atveyn.app.core.util.DateTimeUtils
import com.atveyn.app.domain.usecase.StreakInfo
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToScanner: () -> Unit,
    onNavigateToSubjectDetail: (Long) -> Unit,
    onNavigateToHolidays: () -> Unit,
    onNavigateToTimetable: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val palette = AtveynTheme.palette

    val overall = uiState.overallSummary
    val shortageSubjects = uiState.subjectSummaries.filter { it.statusType == AttendanceStatusType.SHORTAGE }

    val animPresent by animateIntAsState(
        targetValue = overall?.totalPresent ?: 0,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "anim_present"
    )
    val animConducted by animateIntAsState(
        targetValue = overall?.totalConducted ?: 0,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "anim_conducted"
    )
    val animAbsent by animateIntAsState(
        targetValue = overall?.totalAbsent ?: 0,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "anim_absent"
    )
    val animPending by animateIntAsState(
        targetValue = overall?.totalPending ?: 0,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "anim_pending"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_atveyn_logo),
                            contentDescription = "Atveyn Logo",
                            colorFilter = ColorFilter.tint(palette.accent),
                            modifier = Modifier
                                .size(34.dp)
                                .padding(end = 10.dp)
                        )
                        Column {
                            Text(
                                text = "Atveyn",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = DateTimeUtils.formatDisplayDate(DateTimeUtils.todayDate()),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    AnimatedVisibility(visible = canUndo) {
                        OutlinedButton(
                            onClick = { viewModel.undoLastAction() },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.accentBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.accent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    // Pause / Resume Attendance Toggle Pill
                    val pauseBg by animateColorAsState(
                        targetValue = if (uiState.isAttendancePaused) palette.accentFill else palette.surfaceHighlight,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "pause_bg"
                    )
                    val pauseContent = if (uiState.isAttendancePaused) palette.onAccentFill else palette.textPrimary
                    val pauseBorder = if (uiState.isAttendancePaused) palette.accentFill else palette.border

                    Row(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(pauseBg)
                            .border(BorderStroke(1.dp, pauseBorder), RoundedCornerShape(12.dp))
                            .clickable { viewModel.toggleAttendancePause() }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (uiState.isAttendancePaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (uiState.isAttendancePaused) "Resume Attendance" else "Pause Attendance",
                            tint = pauseContent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.isAttendancePaused) "Paused" else "Pause",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = pauseContent,
                            maxLines = 1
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Attendance Paused Banner (Animated)
            item {
                AnimatedVisibility(
                    visible = uiState.isAttendancePaused,
                    enter = fadeIn(tween(260)) + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut(tween(200)) + shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.accentSoft)
                            .border(BorderStroke(1.dp, palette.accentBorder), RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.accentFill),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Pause,
                                        contentDescription = null,
                                        tint = palette.onAccentFill,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Attendance Paused",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Count & class-end notifications paused",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.accentFill)
                                    .clickable { viewModel.toggleAttendancePause() }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "Resume",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.onAccentFill,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 01 OVERALL TELEMETRY HUD CARD
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "ATTENDANCE OVERVIEW",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Overall Standing",
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (overall != null) {
                                StatusBadge(status = overall.statusType)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Side-by-side Dot-Matrix Ring + Stacked Telemetry Readouts
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularAttendanceProgress(
                                percentage = overall?.overallPercentage,
                                targetThreshold = overall?.overallTarget ?: 75.0,
                                size = 148.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                TelemetryMetricRow(
                                    label = "PRESENT",
                                    value = "$animPresent",
                                    dotColor = palette.statusPresent
                                )
                                TelemetryMetricRow(
                                    label = "CONDUCTED",
                                    value = "$animConducted",
                                    dotColor = palette.accentLight
                                )
                                TelemetryMetricRow(
                                    label = "ABSENT",
                                    value = "$animAbsent",
                                    dotColor = palette.statusAbsent
                                )
                                TelemetryMetricRow(
                                    label = "PENDING",
                                    value = "$animPending",
                                    dotColor = palette.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (uiState.subjectSummaries.isNotEmpty()) {
                            DotMatrixSubjectPulse(summaries = uiState.subjectSummaries)
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        SegmentedTargetBar(
                            percentage = overall?.overallPercentage,
                            targetThreshold = overall?.overallTarget ?: 75.0
                        )
                    }
                }
            }

            // STREAK COUNTER CARD
            item {
                StreakCounterCard(streak = uiState.streak)
            }

            // Shortage Alerts Banner
            item {
                AnimatedVisibility(
                    visible = shortageSubjects.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.statusAbsent.copy(alpha = if (palette.isDark) 0.12f else 0.08f))
                            .border(BorderStroke(1.dp, palette.statusAbsent.copy(alpha = 0.35f)), RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.statusAbsent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = palette.statusAbsent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Attendance Shortage Alert",
                                        fontFamily = SpaceGroteskFamily,
                                        color = palette.statusAbsent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${shortageSubjects.size} subject(s) below target threshold",
                                        color = palette.statusAbsent.copy(alpha = 0.85f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            for (s in shortageSubjects) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(palette.statusAbsent)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${s.subjectName}: ${s.attendancePercentage?.let { String.format(Locale.US, "%.1f%%", it) } ?: "0%"} (${if (s.classesNeeded == Int.MAX_VALUE) "Cannot reach 100%" else "Need ${s.classesNeeded} more"})",
                                        color = palette.textPrimary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Row (Cohesive Theme Variants Only)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(
                        label = "Scan OCR",
                        icon = Icons.Default.CameraAlt,
                        tint = palette.accent,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToScanner
                    )
                    QuickActionPill(
                        label = "Timetable",
                        icon = Icons.Default.CalendarMonth,
                        tint = palette.accent,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToTimetable
                    )
                    QuickActionPill(
                        label = "Holidays",
                        icon = Icons.Default.DateRange,
                        tint = palette.accent,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToHolidays
                    )
                }
            }

            // 02 TODAY'S SCHEDULE
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "TODAY'S SCHEDULE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accentSoft)
                                .border(1.dp, palette.accentBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${uiState.todayClasses.size}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = when {
                            uiState.todayHoliday != null -> "Holiday • Paused"
                            uiState.isAttendancePaused -> "Paused"
                            else -> "Reminders on"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.todayHoliday != null || uiState.isAttendancePaused) palette.accent else palette.textSecondary,
                        maxLines = 1
                    )
                }
            }

            if (uiState.todayHoliday != null) {
                item {
                    val holiday = uiState.todayHoliday!!
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.accentBorder, RoundedCornerShape(18.dp)),
                        backgroundColor = palette.accentSoft
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToHolidays() }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentFill.copy(alpha = 0.18f))
                                    .border(1.dp, palette.accentBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Holiday",
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "HOLIDAY • ${holiday.name.ifBlank { "Day Off" }.uppercase()}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Attendance is paused today. Scheduled classes are not logged.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.todayClasses.isEmpty() && uiState.todayHoliday == null) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No classes scheduled for today!",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Enjoy your day off or add extra sessions in Timetable.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(uiState.todayClasses, key = { "class_${it.sessionId}" }) { item ->
                    TodayClassCard(
                        item = item,
                        onMarkStatus = { status -> viewModel.markSessionStatus(item.sessionId, status) }
                    )
                }
            }

            // 03 SUBJECT PERFORMANCE
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SUBJECT PERFORMANCE",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${uiState.subjectSummaries.size} Subjects",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }

            if (uiState.subjectSummaries.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No subjects added yet. Tap 'Scan OCR' above to import your timetable.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(uiState.subjectSummaries, key = { "subj_${it.subjectId}" }) { sub ->
                    MiniSubjectProgressCard(
                        summary = sub,
                        onClick = { onNavigateToSubjectDetail(sub.subjectId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakCounterCard(streak: StreakInfo) {
    val palette = AtveynTheme.palette
    val animStreak by animateIntAsState(
        targetValue = streak.currentStreak,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "anim_streak"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "streak_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "streak_alpha"
    )

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accentBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "Streak",
                        tint = palette.accent.copy(alpha = if (streak.currentStreak > 0) pulseAlpha else 0.7f),
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$animStreak DAY STREAK",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = palette.textPrimary,
                            maxLines = 1
                        )
                        if (streak.isActiveToday) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = pulseAlpha))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Sundays & holidays safe • Absent resets",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceHighlight)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "BEST ${streak.bestStreak}d",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetricRow(
    label: String,
    value: String,
    dotColor: Color
) {
    val palette = AtveynTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceHighlight)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun DotMatrixSubjectPulse(
    summaries: List<SubjectAttendanceSummary>
) {
    val palette = AtveynTheme.palette
    val items = summaries.take(12)
    val inactiveColor = if (palette.isDark) Color(0xFF232734) else Color(0xFFDDE3EC)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceHighlight)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SUBJECT PULSE MATRIX",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary
            )
            Text(
                text = "${items.count { it.statusType == AttendanceStatusType.ON_TRACK }}/${items.size} ON TRACK",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val cols = items.size.coerceAtLeast(1)
            val rows = 5
            val colWidth = size.width / cols
            val rowHeight = size.height / rows
            val dotRadius = 2.1.dp.toPx()

            for (c in 0 until cols) {
                val pct = (items[c].attendancePercentage ?: 0.0).coerceIn(0.0, 100.0)
                val litRows = ((pct / 100.0) * rows).roundToInt().coerceIn(0, rows)
                val dotColor = when (items[c].statusType) {
                    AttendanceStatusType.ON_TRACK -> palette.accentFill
                    AttendanceStatusType.WARNING -> palette.statusWarning
                    AttendanceStatusType.SHORTAGE -> palette.statusAbsent
                    AttendanceStatusType.NO_DATA -> inactiveColor
                }
                val cx = colWidth * c + colWidth / 2f
                for (r in 0 until rows) {
                    val rowFromBottom = rows - 1 - r
                    val cy = rowHeight * r + rowHeight / 2f
                    val isLit = rowFromBottom < litRows
                    drawCircle(
                        color = if (isLit) dotColor else inactiveColor,
                        radius = dotRadius,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = AtveynTheme.palette
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TodayClassCard(
    item: ClassScheduleItem,
    onMarkStatus: (SessionStatus) -> Unit
) {
    val palette = AtveynTheme.palette
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val liveAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_alpha"
    )

    val (badgeText, badgeColor, badgeBg) = when (item.status) {
        SessionStatus.PRESENT -> Triple("Present", palette.statusPresent, palette.statusPresent.copy(alpha = 0.15f))
        SessionStatus.ABSENT -> Triple("Absent", palette.statusAbsent, palette.statusAbsent.copy(alpha = 0.15f))
        SessionStatus.CANCELLED -> Triple("Cancelled", palette.statusCancelled, palette.statusCancelled.copy(alpha = 0.15f))
        SessionStatus.PENDING -> {
            if (item.isCurrent) {
                Triple("In Progress", palette.accent, palette.accentSoft)
            } else if (item.isPast) {
                Triple("Pending", palette.statusPending, palette.statusPending.copy(alpha = 0.15f))
            } else {
                Triple("Upcoming", palette.statusCancelled, palette.statusCancelled.copy(alpha = 0.15f))
            }
        }
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accentBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.subjectCode.take(3).ifEmpty { item.subjectName.take(2) }.uppercase(),
                            fontFamily = JetBrainsMonoFamily,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.subjectName,
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (item.isCurrent) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(palette.accentSoft)
                                        .border(1.dp, palette.accentBorder, RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "LIVE",
                                        fontFamily = JetBrainsMonoFamily,
                                        color = palette.accent.copy(alpha = liveAlpha),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = DateTimeUtils.formatTimeRange12h(item.startTime, item.endTime) +
                                    if (item.room.isNotBlank()) " • ${item.room}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                SessionStatusBadge(text = badgeText, textColor = badgeColor, backgroundColor = badgeBg)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FluentActionButton(
                    label = "Present",
                    icon = Icons.Default.Check,
                    isSelected = item.status == SessionStatus.PRESENT,
                    accentColor = palette.statusPresent,
                    modifier = Modifier.weight(1.1f),
                    onClick = { onMarkStatus(SessionStatus.PRESENT) }
                )
                FluentActionButton(
                    label = "Absent",
                    icon = Icons.Default.Close,
                    isSelected = item.status == SessionStatus.ABSENT,
                    accentColor = palette.statusAbsent,
                    modifier = Modifier.weight(1.1f),
                    onClick = { onMarkStatus(SessionStatus.ABSENT) }
                )
                FluentActionButton(
                    label = "Cancel",
                    icon = null,
                    isSelected = item.status == SessionStatus.CANCELLED,
                    accentColor = palette.statusCancelled,
                    modifier = Modifier.weight(0.9f),
                    onClick = { onMarkStatus(SessionStatus.CANCELLED) }
                )
            }
        }
    }
}

@Composable
fun FluentActionButton(
    label: String,
    icon: ImageVector?,
    isSelected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = AtveynTheme.palette
    val bg by animateColorAsState(
        targetValue = if (isSelected) accentColor else palette.surfaceHighlight,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "action_bg"
    )
    val border by animateColorAsState(
        targetValue = if (isSelected) accentColor else palette.border,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "action_border"
    )
    val textColor = if (isSelected) contrastTextOn(accentColor) else palette.textSecondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(BorderStroke(1.dp, border), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) contrastTextOn(accentColor) else accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MiniSubjectProgressCard(
    summary: SubjectAttendanceSummary,
    onClick: () -> Unit
) {
    val palette = AtveynTheme.palette
    val progress = summary.attendancePercentage?.let { (it / 100.0).toFloat().coerceIn(0f, 1f) } ?: 0f
    val color = when (summary.statusType) {
        AttendanceStatusType.ON_TRACK -> palette.statusPresent
        AttendanceStatusType.WARNING -> palette.statusWarning
        AttendanceStatusType.SHORTAGE -> palette.statusAbsent
        AttendanceStatusType.NO_DATA -> palette.textSecondary
    }
    val trackColor = if (palette.isDark) Color(0xFF1E222E) else Color(0xFFE5E9F0)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Text(
                        text = summary.subjectName,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${summary.presentCount}/${summary.conductedCount} attended • Target ${String.format(Locale.US, "%.0f%%", summary.targetThreshold)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(color.copy(alpha = 0.14f))
                        .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = summary.attendancePercentage?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = trackColor,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
