package com.atveyn.app.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.components.FormattedReleaseNotes
import com.atveyn.app.core.designsystem.components.GlassCard
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.designsystem.theme.contrastTextOn
import com.atveyn.app.core.update.AppUpdateManager
import com.atveyn.app.core.update.UpdateInfo
import com.atveyn.app.core.update.UpdateState
import java.io.File
import java.util.Locale

@Composable
fun AppUpdatesCard(
    updateState: UpdateState,
    githubRepo: String,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit,
    onInstallUpdate: (File) -> Unit,
    onRepoChange: (String) -> Unit,
    onResetState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = AtveynTheme.palette
    var showRepoDialog by remember { mutableStateOf(false) }
    var repoInput by remember(githubRepo) { mutableStateOf(githubRepo) }
    var showAllChangelogs by remember { mutableStateOf(false) }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Updates",
                        tint = palette.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "App Updates",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showRepoDialog = true }
                        ) {
                            Text(
                                text = "GitHub: $githubRepo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit repo",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                // Current Version Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "v${AppUpdateManager.getAppVersionName(context)}",
                        fontFamily = JetBrainsMonoFamily,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Body Content based on UpdateState
            when (updateState) {
                is UpdateState.Idle -> {
                    Text(
                        text = "Check if an update with new features, OCR models, or bug fixes is available on GitHub Releases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onCheckForUpdates,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentFill,
                            contentColor = palette.onAccentFill
                        )
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check for Updates")
                    }
                }

                is UpdateState.Checking -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = palette.accent,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Checking GitHub Releases...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is UpdateState.UpToDate -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.statusPresent.copy(alpha = 0.10f))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = palette.statusPresent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "You're on the latest version (v${updateState.currentVersion})",
                                fontWeight = FontWeight.Bold,
                                color = palette.statusPresent,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onCheckForUpdates) {
                                Text("Check Again", fontSize = 12.sp)
                            }
                        }
                    }
                }

                is UpdateState.Available -> {
                    val info = updateState.info
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accentBorder, RoundedCornerShape(10.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Update Available: v${info.latestVersion}",
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                fontSize = 14.sp
                            )
                        }

                        if (info.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FormattedReleaseNotes(
                                markdown = info.releaseNotes.trim()
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onDownloadUpdate(info) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentFill,
                                    contentColor = palette.onAccentFill
                                )
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Update Now", fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl)).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(intent)
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Releases", fontSize = 12.sp)
                            }
                        }
                    }
                }

                is UpdateState.Downloading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Downloading update APK...",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                            if (updateState.totalBytes > 0) {
                                Text(
                                    text = String.format(Locale.US, "%.0f%%", updateState.progress * 100f),
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (updateState.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { updateState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = palette.accentFill
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = palette.accentFill
                            )
                        }

                        if (updateState.totalBytes > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val downloadedMb = updateState.bytesRead / (1024.0 * 1024.0)
                            val totalMb = updateState.totalBytes / (1024.0 * 1024.0)
                            Text(
                                text = String.format(Locale.US, "%.1f MB / %.1f MB", downloadedMb, totalMb),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.statusPresent.copy(alpha = 0.10f))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.statusPresent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Update Ready to Install (v${updateState.info.latestVersion})",
                                fontWeight = FontWeight.Bold,
                                color = palette.statusPresent
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = { onInstallUpdate(updateState.file) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.statusPresent,
                                contentColor = contrastTextOn(palette.statusPresent)
                            )
                        ) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Install Update Now")
                        }
                    }
                }

                is UpdateState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.statusAbsent.copy(alpha = 0.10f))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Error, contentDescription = null, tint = palette.statusAbsent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = updateState.message,
                                color = palette.statusAbsent,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onResetState) {
                                Text("Dismiss", fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            TextButton(onClick = onCheckForUpdates) {
                                Text("Retry", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(10.dp))

            // Changelog & What's New Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "What's New in Updates",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                TextButton(
                    onClick = { showAllChangelogs = !showAllChangelogs },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showAllChangelogs) "Show Less" else "All Versions",
                        fontSize = 11.sp,
                        color = palette.accent
                    )
                    Icon(
                        imageVector = if (showAllChangelogs) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Latest changelog entry
            ChangelogItemCard(defaultChangelogList.first())

            // Older entries
            AnimatedVisibility(visible = showAllChangelogs) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (entry in defaultChangelogList.drop(1)) {
                        ChangelogItemCard(entry)
                    }
                }
            }
        }
    }

    if (showRepoDialog) {
        AlertDialog(
            onDismissRequest = { showRepoDialog = false },
            title = { Text("GitHub Repository") },
            text = {
                Column {
                    Text(
                        text = "Specify the GitHub repository (owner/repo) to check for releases:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = { repoInput = it },
                        label = { Text("Repository (e.g. simplyyrosan/Atveyn)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (repoInput.isNotBlank()) {
                            onRepoChange(repoInput.trim())
                            onResetState()
                        }
                        showRepoDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepoDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

data class ChangelogEntry(
    val version: String,
    val releaseDate: String,
    val isLatest: Boolean,
    val items: List<String>
)

val defaultChangelogList = listOf(
    ChangelogEntry(
        version = "1.84.2",
        releaseDate = "Current Release",
        isLatest = true,
        items = listOf(
            "Fixed Default Target Threshold Crash: Debounced slider saves to release (onValueChangeFinished) with finite clamping so adjusting the threshold never freezes or closes the app.",
            "Fixed Navigation & Back-Stack Flow: Anchored bottom-bar and Home quick-action navigation directly to Home with safe back-stack fallbacks and launchSingleTop.",
            "Fixed 0% & 100% Target Text: Replaced raw Int.MAX_VALUE text with clear 'Cannot reach 100%' and 'Unlimited / 0% target' labels across Home, Stats, Subjects, and Subject Detail."
        )
    ),
    ChangelogEntry(
        version = "1.84",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Connected Weekly Timetable Widget: Redesigned with Google Calendar / Tasks-style connected multi-hour event pills, left accent stripes, and full Dark/Light + custom theme support.",
            "Proportional Hourly Timeline: Supports arbitrary non-uniform class timings (e.g., 9:10, 1:50–2:50, 11:45–12:45) and multiple classes inside the same hour without odd rows.",
            "Widget Picker Previews: Added realistic previews for both Today's Classes and Weekly Timetable widgets in the phone widget drawer.",
            "Clean UI & Legal: Removed numbered (01/02/03) section prefixes across the app and widgets, cleaned unused legacy assets, and added MIT License & Open Source Licenses viewer in Settings."
        )
    ),
    ChangelogEntry(
        version = "1.83",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Guided Onboarding & Animated Ring: Rebuilt 4-page onboarding with stationary card container, HomeScreen-style animated concentric dot-matrix ring, Light/Dark emblem polish, and working Scan OCR & Open Presets links.",
            "Holiday Calendar & Pause Mode: Rebuilt Holidays with full theme support, interactive monthly calendar, DatePicker/DateRangePicker dialogs, HomeScreen Holiday banner, and true attendance pausing (no cancelled/logged holiday classes).",
            "0%–100% Per-Subject Targets: Expanded target slider to 0%–100% and added 1-tap per-subject target editing in Subjects & Subject Detail.",
            "Storage & Cache Optimizer: Added automatic cleanup of stale update APKs and temp PDF renders, SQLite WAL compaction, and Clear Cache in Settings.",
            "Fixed: Long subject name layout truncation, Scanner/Manual Entry theme & UX, and Markdown formatting in update popups."
        )
    ),
    ChangelogEntry(
        version = "1.82",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Startup Release Update Popup: Automatically checks for new main releases on app launch with separated What's New & Bug Fixes, Update Now, Remind Me Later (24h snooze), and Skip.",
            "Exact ABI In-App Updater: Universal installs always update to Universal; ARM64 installs always update to ARM64.",
            "Website Download Chooser & Full Changelog: Pick Stable ARM64, Stable Universal, or Alpha Pre-release with full version-by-version history."
        )
    ),
    ChangelogEntry(
        version = "1.8",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Dot-Matrix Home Screen Widgets: Added Today's Classes quick-attendance widget (atomic one-tap Present/Absent buttons) and Google Calendar-style Weekly Timetable widget.",
            "Whole-Week Present & Absent Grid: Weekly Timetable widget highlights Present and Absent classes across Monday-Sunday with multi-hour 2hr/3hr class spanning.",
            "FOSS ABI Split Releases: Smaller app-arm64-foss-release.apk (~20 MB) and universal app-universal-foss-release.apk with automatic architecture selection in App Updates."
        )
    ),
    ChangelogEntry(
        version = "1.77",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Today's Classes Widget Instant Sync: Rebuilt widget rows with atomic direct updates so tapping Present (✓) or Absent (✕) updates button colors, status dots, and the dot-matrix ring immediately.",
            "Whole-Week Present & Absent on Timetable Widget: The Google Calendar-style Weekly Timetable widget now color-codes Present (✓) and Absent (✕) classes across the entire Monday-Sunday week."
        )
    ),
    ChangelogEntry(
        version = "1.76",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Multi-Hour Class Spanning: Continuous 2-hour and 3-hour classes/labs now span across every occupied time row in the Weekly Timetable widget.",
            "Instant In-App Widget Refresh: Attendance, timetable, subject, holiday, and theme updates inside the app now refresh home screen widgets immediately."
        )
    ),
    ChangelogEntry(
        version = "1.75",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Dot-Matrix Home Screen Widgets: Added Today's Classes quick-attendance widget and Google Calendar-style Weekly Timetable widget synced with Theme Studio."
        )
    ),
    ChangelogEntry(
        version = "1.74",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Real-Time Backdrop Blur Navbar: Added Haze GPU backdrop blur (`24dp` frosted glass) to the floating pill navbar so content scrolling underneath blurs cleanly."
        )
    ),
    ChangelogEntry(
        version = "1.73",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Mica Blur Navbar: Added translucent Mica frosted blur, specular rim sheen, and bouncy spring tab animations.",
            "Attendance Streak Counter: Tracks consecutive present class days without breaking on Sundays or holidays (resets only on Absent).",
            "Pause Attendance Mode: Temporarily pause attendance counting and class-end notifications with one tap from Home.",
            "Fresh Motion & Animations: Animated telemetry counters, breathing status indicators, and smooth banner transitions."
        )
    ),
    ChangelogEntry(
        version = "1.72",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Dot-Matrix Telemetry Home: Reimagined Home dashboard with concentric dot-matrix radial gauge, stacked telemetry readouts, and Subject Pulse Matrix.",
            "Truly Floating Capsule Navbar: Removed bottom seam/tint strip and upgraded navigation to a frosted floating pill capsule.",
            "Monochromatic Theme Blending: Unified Timetable week pills, Edit Slot dialog, Quick Actions, and status colors to blend seamlessly with your chosen theme.",
            "Changelog & Website Sync: Updated in-app changelog and synced latest release version across the website."
        )
    ),
    ChangelogEntry(
        version = "1.71",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "White Default Logo: Updated launcher icon, in-app logo, and website logo/favicon to crisp white with themed in-app tinting.",
            "Theme-Harmonized Status & Settings: Unified Settings, App Updates, and status colors with the active theme."
        )
    ),
    ChangelogEntry(
        version = "1.70",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Theme Studio & Custom Color Picker: Added 6 curated themes plus HSV/Hex custom accent picker and first-class Light Mode.",
            "Upgraded Typography & Stat Table: Bundled Space Grotesk, Plus Jakarta Sans, and JetBrains Mono; added Subject Stat Table and improved Calendar."
        )
    ),
    ChangelogEntry(
        version = "1.64",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Timetable Presets & Deep Linking: Export subjects & class timings only (no attendance data) as a preset, explore/preview presets on the website, and tap Apply Preset to open Atveyn with a confirmation popup.",
            "Settings Preset Actions: Added Export Preset and Explore Presets buttons under Backup & Data."
        )
    ),
    ChangelogEntry(
        version = "1.63",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Circular Progress Ring Polish: Removed button-like pill styling around Target % text so it displays cleanly inside both Dashboard and Subject Detail rings."
        )
    ),
    ChangelogEntry(
        version = "1.62",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Adaptive Launcher Icon Fix: Centered and padded the app icon across all launcher shapes (circle, squircle, rounded square) with Material You monochrome support.",
            "Developer & Support Section: Added creator profile card in Settings with quick GitHub Star Repo link."
        )
    ),
    ChangelogEntry(
        version = "1.61",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Header Cleanup: Removed the PRO badge from the top Atveyn title bar for a cleaner, minimal dashboard header."
        )
    ),
    ChangelogEntry(
        version = "1.6",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Fluent Dark Mode Redesign: Rebuilt dark mode with obsidian black (#08090D), elevated charcoal card surfaces (#10121A, #151722), and electric violet gradients (#7059FE -> #8B5CF6).",
            "Luminous Status Indicators: Glowing indicator dots and translucent pills with hairline colored borders for live status, attendance health, and upcoming classes.",
            "Squircle Metrics & Action Chips: Redesigned stats, quick action buttons, day switcher, and course avatars with modern squircle curvature.",
            "Sleek Activity Trend Chart: Added dark slot-track capacity guides (#181A25) with smooth rounded capsule bars and horizontal target guidelines.",
            "Floating Capsule Navigation: Floating bottom bar with elevated charcoal backdrop and glowing electric violet active tab capsule.",
            "Stability & Compose Optimizations: Fixed LazyColumn item key collisions across dashboard sections and enhanced light/dark theme token reactivity."
        )
    ),
    ChangelogEntry(
        version = "1.52",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "In-App Update Fix: Replaced unreliable ACTION_VIEW installer with PackageInstaller session API for reliable APK installation.",
            "Security Hardening: Enabled R8/ProGuard minification, added network security config blocking cleartext traffic.",
            "Play Protect: Upgraded targetSdk to 35, consistent release signing, and comprehensive ProGuard rules.",
            "GitHub Actions: Workflow now builds signed release APKs (not debug) for consistent update signatures.",
            "Deprecated API Cleanup: Replaced Divider with HorizontalDivider, fixed LinearProgressIndicator lambda syntax."
        )
    ),
    ChangelogEntry(
        version = "1.51",
        releaseDate = "Previous Release",
        isLatest = false,
        items = listOf(
            "Overall Attendance Chart: Scaled percentage typography to fit cleanly inside the circular progress ring without overlapping.",
            "Class-End Reminders Switch: Redesigned with Material 3 active badge, check/close indicators, and vibrant Indigo styling.",
            "Updates Section Changelog: Added in-app interactive version history and release notes viewer in Settings.",
            "GitHub Releases In-App Updater: Over-the-air update detection, progress download, and direct APK installation."
        )
    ),
    ChangelogEntry(
        version = "1.5",
        releaseDate = "Initial Release",
        isLatest = false,
        items = listOf(
            "Timetable Calendar: Integrated day dimming according to weekly schedule.",
            "Stats Visualizer: Fixed text overlapping and bar clipping on analytics charts.",
            "App Rebranding: Renamed to Atveyn with clean transparent branding.",
            "Timetable OCR Scanner: ML Kit extraction with 12:00 NOON vs 12:00 PM and merged laboratory slot mapping."
        )
    ),
    ChangelogEntry(
        version = "1.4",
        releaseDate = "Beta",
        isLatest = false,
        items = listOf(
            "Smart Bunk Margin Calculator and What-If simulation engine.",
            "Fast batch attendance logging (Present / Absent / Cancelled)."
        )
    )
)

@Composable
private fun ChangelogItemCard(entry: ChangelogEntry) {
    val palette = AtveynTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (entry.isLatest) palette.accentSoft
                else palette.surfaceHighlight
            )
            .border(
                width = 1.dp,
                color = if (entry.isLatest) palette.accentBorder else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "v${entry.version}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (entry.isLatest) palette.accent else palette.textPrimary
                )
                if (entry.isLatest) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.accentFill)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LATEST",
                            fontFamily = JetBrainsMonoFamily,
                            color = palette.onAccentFill,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                }
            }
            Text(
                text = entry.releaseDate,
                fontSize = 11.sp,
                color = palette.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        entry.items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "•",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (entry.isLatest) palette.accent else palette.textSecondary,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
