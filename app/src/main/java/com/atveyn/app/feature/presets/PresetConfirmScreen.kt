package com.atveyn.app.feature.presets

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.components.GlassCard
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.BrandViolet
import com.atveyn.app.core.designsystem.theme.BrandVioletLight
import com.atveyn.app.core.designsystem.theme.BrandVioletSubtle
import com.atveyn.app.core.designsystem.theme.DarkSurfaceBorder
import com.atveyn.app.core.designsystem.theme.LightSurfaceBorder
import com.atveyn.app.core.designsystem.theme.StatusAmber
import com.atveyn.app.core.designsystem.theme.StatusGreen
import com.atveyn.app.core.designsystem.theme.StatusRed
import com.atveyn.app.core.presets.ApplyPresetMode
import com.atveyn.app.core.presets.OverlapResolution
import com.atveyn.app.core.presets.SubjectConflictResolution
import com.atveyn.app.core.util.DateTimeUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PresetConfirmScreen(
    viewModel: PresetsViewModel,
    onNavigateBack: () -> Unit,
    onAppliedNavigateTimetable: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.confirmState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review Timetable Preset", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BrandViolet)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Validating preset schema...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            state.appliedResult != null -> {
                val res = state.appliedResult!!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StatusGreen,
                                modifier = Modifier.size(54.dp)
                            )
                            Text("Preset Applied!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "${res.subjectsLinkedOrCreated} subjects linked/created • ${res.entriesAdded} schedule slots added" +
                                    if (res.entriesSkipped > 0) " • ${res.entriesSkipped} duplicates/overlaps skipped" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "All existing attendance records remain completely untouched, and reminders have been recalculated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusGreen
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = onAppliedNavigateTimetable,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandViolet)
                            ) {
                                Text("Open Timetable", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            state.error != null && state.preset == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = StatusRed.copy(alpha = 0.08f)) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = StatusRed, modifier = Modifier.size(44.dp))
                            Text("Unable to Import Preset", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                state.error ?: "Unknown error",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onNavigateBack,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandViolet)
                            ) {
                                Text("Go Back")
                            }
                        }
                    }
                }
            }

            state.preset != null -> {
                val preset = state.preset!!
                val conflictReport = state.conflictReport

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Metadata
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(preset.metadata.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    listOf(preset.metadata.institution, preset.metadata.course, preset.metadata.semester)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandVioletLight,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (preset.metadata.description.isNotBlank()) {
                                    Text(
                                        preset.metadata.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (state.creatorName != null) {
                                    Text(
                                        "Created by ${state.creatorName} • ${state.downloadCount} downloads",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Attendance Safety Banner
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = StatusGreen.copy(alpha = 0.08f)) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "Your existing Present/Absent attendance records will NEVER be overwritten.",
                                    fontSize = 12.sp,
                                    color = StatusGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Mode Selector: MERGE vs REPLACE
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Apply Mode", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ModeOptionCard(
                                        title = "Merge Timetable",
                                        subtitle = "Keep current slots & add new ones",
                                        selected = state.applyMode == ApplyPresetMode.MERGE,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.setApplyMode(ApplyPresetMode.MERGE) }
                                    )
                                    ModeOptionCard(
                                        title = "Replace Timetable",
                                        subtitle = "Swap weekly schedule, keep attendance",
                                        selected = state.applyMode == ApplyPresetMode.REPLACE,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.setApplyMode(ApplyPresetMode.REPLACE) }
                                    )
                                }
                            }
                        }
                    }

                    // Conflict Detection & Resolution
                    if (conflictReport != null && conflictReport.hasConflicts) {
                        item {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = StatusAmber.copy(alpha = 0.08f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Conflict Detection (${conflictReport.conflicts.size})",
                                            fontWeight = FontWeight.Bold,
                                            color = StatusAmber
                                        )
                                    }

                                    for (c in conflictReport.conflicts.take(8)) {
                                        Text(
                                            text = "• ${c.message}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (conflictReport.conflicts.size > 8) {
                                        Text(
                                            text = "+ ${conflictReport.conflicts.size - 8} more conflicts detected",
                                            fontSize = 11.sp,
                                            color = StatusAmber
                                        )
                                    }

                                    if (conflictReport.hasCodeConflicts || conflictReport.matchedSubjectMap.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Subject Matching Policy", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ResolutionPill(
                                                label = "Reuse Existing",
                                                selected = state.subjectResolution == SubjectConflictResolution.USE_EXISTING_SUBJECT,
                                                onClick = { viewModel.setSubjectResolution(SubjectConflictResolution.USE_EXISTING_SUBJECT) }
                                            )
                                            ResolutionPill(
                                                label = "Update Code",
                                                selected = state.subjectResolution == SubjectConflictResolution.UPDATE_EXISTING_CODE,
                                                onClick = { viewModel.setSubjectResolution(SubjectConflictResolution.UPDATE_EXISTING_CODE) }
                                            )
                                            ResolutionPill(
                                                label = "Create New",
                                                selected = state.subjectResolution == SubjectConflictResolution.CREATE_NEW_SUBJECT,
                                                onClick = { viewModel.setSubjectResolution(SubjectConflictResolution.CREATE_NEW_SUBJECT) }
                                            )
                                        }
                                    }

                                    if (conflictReport.hasOverlaps) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Overlapping Schedule Slots", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ResolutionPill(
                                                label = "Skip Overlapping",
                                                selected = state.overlapResolution == OverlapResolution.SKIP_CONFLICTING,
                                                onClick = { viewModel.setOverlapResolution(OverlapResolution.SKIP_CONFLICTING) }
                                            )
                                            ResolutionPill(
                                                label = "Keep Both",
                                                selected = state.overlapResolution == OverlapResolution.KEEP_BOTH,
                                                onClick = { viewModel.setOverlapResolution(OverlapResolution.KEEP_BOTH) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Subjects List
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Subjects (${preset.subjects.size})", fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (sub in preset.subjects) {
                                        val c = try { Color(android.graphics.Color.parseColor(sub.colorHex)) } catch (_: Exception) { BrandViolet }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(AtveynTheme.glass.cardBackgroundHighlight)
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (sub.code.isNotBlank()) "${sub.name} (${sub.code})" else sub.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Weekly Schedule Preview
                    item {
                        val subMap = preset.subjects.associateBy { it.key }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Weekly Schedule (${preset.schedule.size} slots)", fontWeight = FontWeight.Bold)
                                val grouped = preset.schedule.groupBy { it.dayOfWeek }
                                for ((day, entries) in grouped) {
                                    Text(
                                        text = DateTimeUtils.dayOfWeekName(day),
                                        fontWeight = FontWeight.Bold,
                                        color = BrandVioletLight,
                                        fontSize = 13.sp
                                    )
                                    for (entry in entries) {
                                        val sub = subMap[entry.subjectKey]
                                        val meta = listOfNotNull(
                                            entry.classType.label,
                                            entry.room.takeIf { it.isNotBlank() },
                                            entry.faculty.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(AtveynTheme.glass.cardBackgroundHighlight)
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(sub?.name ?: entry.subjectKey, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                Text(meta, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(
                                                DateTimeUtils.formatTimeRange12h(entry.startTime, entry.endTime),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandVioletLight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Explicit Confirmation CTA
                    item {
                        if (state.error != null) {
                            Text(state.error!!, color = StatusRed, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Button(
                            onClick = { viewModel.confirmAndApplyPreset() },
                            enabled = !state.isApplying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandViolet)
                        ) {
                            if (state.isApplying) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = if (state.applyMode == ApplyPresetMode.REPLACE) {
                                        "Confirm & Replace Timetable"
                                    } else {
                                        "Confirm & Merge Timetable"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) BrandVioletSubtle else AtveynTheme.glass.cardBackgroundHighlight
    val border = if (selected) BrandVioletLight else if (AtveynTheme.glass.isDark) DarkSurfaceBorder else LightSurfaceBorder
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(BorderStroke(1.5.dp, border), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selected) BrandVioletLight else MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(3.dp))
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResolutionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BrandViolet else AtveynTheme.glass.cardBackgroundHighlight)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}
