package com.atveyn.app.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import com.atveyn.app.core.designsystem.theme.Cyan500
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.designsystem.theme.SpaceGroteskFamily
import com.atveyn.app.core.designsystem.theme.contrastTextOn
import com.atveyn.app.core.model.AttendanceStatusType
import com.atveyn.app.core.model.ClassScheduleItem
import com.atveyn.app.core.model.SessionStatus
import com.atveyn.app.core.model.SubjectAttendanceSummary
import com.atveyn.app.core.util.DateTimeUtils
import java.util.Locale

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
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Overall Attendance Telemetry Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Overall Attendance",
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Aggregated across all subjects",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (overall != null) {
                                StatusBadge(status = overall.statusType)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        CircularAttendanceProgress(
                            percentage = overall?.overallPercentage,
                            targetThreshold = overall?.overallTarget ?: 75.0,
                            size = 144.dp,
                            strokeWidth = 13.dp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // F1 HUD-inspired Segmented Target Meter
                        SegmentedTargetBar(
                            percentage = overall?.overallPercentage,
                            targetThreshold = overall?.overallTarget ?: 75.0
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Bento Metric Chips (Accent-filled Hero Present tile)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FluentStatChip(
                                label = "Present",
                                count = overall?.totalPresent ?: 0,
                                accentColor = palette.onAccentFill,
                                containerColor = palette.accentFill,
                                labelColor = palette.onAccentFill.copy(alpha = 0.8f),
                                borderColor = Color.Transparent,
                                modifier = Modifier.weight(1f)
                            )
                            FluentStatChip(
                                label = "Total",
                                count = overall?.totalConducted ?: 0,
                                accentColor = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            FluentStatChip(
                                label = "Absent",
                                count = overall?.totalAbsent ?: 0,
                                accentColor = palette.statusAbsent,
                                modifier = Modifier.weight(1f)
                            )
                            FluentStatChip(
                                label = "Pending",
                                count = overall?.totalPending ?: 0,
                                accentColor = palette.statusPending,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Shortage Alerts Banner
            if (shortageSubjects.isNotEmpty()) {
                item {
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
                                        text = "${s.subjectName}: ${s.attendancePercentage?.let { String.format(Locale.US, "%.1f%%", it) } ?: "0%"} (Need ${s.classesNeeded} more)",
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

            // Quick Actions Row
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
                        tint = Cyan500,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToTimetable
                    )
                    QuickActionPill(
                        label = "Holidays",
                        icon = Icons.Default.DateRange,
                        tint = palette.statusWarning,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToHolidays
                    )
                }
            }

            // Today's Classes Header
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
                            text = "Today's Schedule",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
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
                        text = "Reminders on",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }

            // Today's Classes Items
            if (uiState.todayClasses.isEmpty()) {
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

            // Subject-Wise Progress Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subject Performance",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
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
fun FluentStatChip(
    label: String,
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = AtveynTheme.palette.surfaceHighlight,
    labelColor: Color = AtveynTheme.palette.textSecondary,
    borderColor: Color = AtveynTheme.palette.border
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(BorderStroke(1.dp, borderColor), RoundedCornerShape(16.dp))
                } else Modifier
            )
            .padding(vertical = 11.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$count",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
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
                    .background(tint.copy(alpha = 0.15f)),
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
    val subjectColor = try {
        Color(android.graphics.Color.parseColor(item.colorHex))
    } catch (e: Exception) {
        palette.accent
    }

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

    GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                            .background(subjectColor.copy(alpha = 0.16f))
                            .border(1.dp, subjectColor.copy(alpha = 0.38f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.subjectCode.take(3).ifEmpty { item.subjectName.take(2) }.uppercase(),
                            fontFamily = JetBrainsMonoFamily,
                            color = subjectColor,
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
                                        color = palette.accent,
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
    val bg = if (isSelected) accentColor else palette.surfaceHighlight
    val border = if (isSelected) accentColor else palette.border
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
