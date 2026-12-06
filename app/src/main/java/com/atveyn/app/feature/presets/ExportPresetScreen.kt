package com.atveyn.app.feature.presets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.core.content.FileProvider
import com.atveyn.app.core.designsystem.components.GlassCard
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.BrandViolet
import com.atveyn.app.core.designsystem.theme.BrandVioletLight
import com.atveyn.app.core.designsystem.theme.StatusGreen
import com.atveyn.app.core.designsystem.theme.StatusRed
import com.atveyn.app.core.util.DateTimeUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportPresetScreen(
    viewModel: PresetsViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.exportState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.prepareExportPreview()
        viewModel.events.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { viewModel.savePresetToUri(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Export Timetable Preset", fontWeight = FontWeight.Bold) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Privacy Guarantee Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = StatusGreen.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = StatusGreen)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Privacy-Clean Export", fontWeight = FontWeight.Bold, color = StatusGreen, fontSize = 13.sp)
                            Text(
                                "Only subject details and weekly timings are included. Attendance history, registration IDs, and credentials are never exported.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Metadata Form
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Preset Details", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = state.title,
                            onValueChange = { viewModel.updateExportField(title = it) },
                            label = { Text("Preset Title *") },
                            placeholder = { Text("e.g., B.Tech CSE 3rd Sem — Sec 25E1U2") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = state.institution,
                            onValueChange = { viewModel.updateExportField(institution = it) },
                            label = { Text("Institution / University *") },
                            placeholder = { Text("e.g., ITER / SOA University") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.course,
                                onValueChange = { viewModel.updateExportField(course = it) },
                                label = { Text("Course / Dept") },
                                placeholder = { Text("CSE / ECE") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = state.semester,
                                onValueChange = { viewModel.updateExportField(semester = it) },
                                label = { Text("Semester") },
                                placeholder = { Text("Sem 3") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        OutlinedTextField(
                            value = state.description,
                            onValueChange = { viewModel.updateExportField(description = it) },
                            label = { Text("Description") },
                            placeholder = { Text("Optional notes about batches, labs, or electives") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = state.tagsRaw,
                            onValueChange = { viewModel.updateExportField(tagsRaw = it) },
                            label = { Text("Tags (comma separated)") },
                            placeholder = { Text("cse, 2026, btech, odd-sem") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Content Review Card
            item {
                val preset = state.previewPreset
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Contents Preview", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

                        if (preset == null || preset.subjects.isEmpty() || preset.schedule.isEmpty()) {
                            Text(
                                "You need at least 1 subject and 1 active timetable entry before exporting a preset.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusRed
                            )
                        } else {
                            Text(
                                "${preset.subjects.size} Subjects • ${preset.schedule.size} Weekly Slots • Schema v${preset.schemaVersion}",
                                fontSize = 12.sp,
                                color = BrandVioletLight,
                                fontWeight = FontWeight.SemiBold
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (sub in preset.subjects) {
                                    val c = try { Color(android.graphics.Color.parseColor(sub.colorHex)) } catch (_: Exception) { BrandViolet }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AtveynTheme.glass.cardBackgroundHighlight)
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (sub.code.isNotBlank()) "${sub.name} (${sub.code})" else sub.name,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            val subNameByKey = preset.subjects.associate { it.key to it.name }
                            val grouped = preset.schedule.groupBy { it.dayOfWeek }
                            for ((day, entries) in grouped) {
                                Text(
                                    text = DateTimeUtils.dayOfWeekName(day),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = BrandVioletLight
                                )
                                for (slot in entries) {
                                    val extra = listOfNotNull(
                                        slot.classType.label,
                                        slot.room.takeIf { it.isNotBlank() },
                                        slot.faculty.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    Text(
                                        text = "• ${subNameByKey[slot.subjectKey] ?: slot.subjectKey}: ${DateTimeUtils.formatTimeRange12h(slot.startTime, slot.endTime)} ($extra)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Export Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val res = viewModel.buildValidatedPresetForExport()
                                res.fold(
                                    onSuccess = {
                                        val slug = state.title.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "timetable" }
                                        saveFileLauncher.launch("atveyn_preset_$slug.json")
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(context, err.localizedMessage ?: "Validation error", Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandViolet)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save JSON")
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.generateExportJsonString().fold(
                                    onSuccess = { json ->
                                        try {
                                            val dir = File(context.cacheDir, "presets").apply { mkdirs() }
                                            val file = File(dir, "atveyn_preset.json").apply { writeText(json) }
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, state.title.ifBlank { "Atveyn Timetable Preset" })
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share Timetable Preset"))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Share failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(context, err.localizedMessage ?: "Validation error", Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share JSON")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.generateExportJsonString().fold(
                                onSuccess = { json ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Atveyn Preset JSON", json))
                                    Toast.makeText(
                                        context,
                                        "Preset JSON copied to clipboard! Paste or upload on the website.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(viewModel.getWebUploadUrl()))
                                    context.startActivity(webIntent)
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, err.localizedMessage ?: "Validation error", Toast.LENGTH_LONG).show()
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copy JSON & Open Website Uploader")
                    }
                }
            }
        }
    }
}
