package com.atveyn.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.atveyn.app.core.database.AtveynDatabase
import com.atveyn.app.core.designsystem.components.FormattedReleaseNotes
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.BrandViolet
import com.atveyn.app.core.designsystem.theme.ThemeMode
import com.atveyn.app.core.designsystem.theme.contrastTextOn
import com.atveyn.app.core.util.TimetablePreset
import com.atveyn.app.core.util.TimetablePresetHelper
import com.atveyn.app.domain.repository.AttendanceRepository
import com.atveyn.app.domain.repository.SettingsRepository
import com.atveyn.app.domain.repository.SubjectRepository
import com.atveyn.app.domain.usecase.ReconcileScheduleUseCase
import com.atveyn.app.feature.navigation.AtveynNavHost
import com.atveyn.app.feature.navigation.NavRoutes
import com.atveyn.app.core.update.AppUpdateManager
import com.atveyn.app.core.update.UpdateInfo
import com.atveyn.app.core.update.UpdatePromptPreferences
import com.atveyn.app.widget.WidgetUpdateHelper
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableFloatStateOf
import java.io.File
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var subjectRepository: SubjectRepository

    @Inject
    lateinit var attendanceRepository: AttendanceRepository

    @Inject
    lateinit var database: AtveynDatabase

    @Inject
    lateinit var reconcileScheduleUseCase: ReconcileScheduleUseCase

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    private var pendingPresetUrl by mutableStateOf<String?>(null)
    private var isFetchingPreset by mutableStateOf(false)
    private var loadedPreset by mutableStateOf<TimetablePreset?>(null)
    private var presetLoadError by mutableStateOf<String?>(null)

    private var startupUpdateInfo by mutableStateOf<UpdateInfo?>(null)
    private var isDownloadingStartupUpdate by mutableStateOf(false)
    private var startupDownloadProgress by mutableFloatStateOf(0f)
    private var startupUpdateError by mutableStateOf<String?>(null)

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission result handled
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)

        // Check and request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val settings by settingsRepository.getSettings().collectAsState(initial = null)
            val scope = rememberCoroutineScope()

            val themeMode = when (settings?.themeMode) {
                "LIGHT" -> ThemeMode.LIGHT
                "DARK" -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }

            var lockedStartDestination by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(settings) {
                val loaded = settings ?: return@LaunchedEffect
                if (lockedStartDestination == null) {
                    lockedStartDestination = if (!loaded.hasCompletedOnboarding) {
                        NavRoutes.ONBOARDING
                    } else {
                        NavRoutes.HOME
                    }
                }
            }

            LaunchedEffect(Unit) {
                appUpdateManager.cleanupOldUpdates()
                if (startupUpdateInfo == null) {
                    appUpdateManager.checkForUpdate().onSuccess { info ->
                        if (info.isUpdateAvailable &&
                            UpdatePromptPreferences.shouldShowStartupPrompt(this@MainActivity, info.latestVersion)
                        ) {
                            startupUpdateInfo = info
                        }
                    }
                }
            }

            LaunchedEffect(pendingPresetUrl) {
                val url = pendingPresetUrl ?: return@LaunchedEffect
                isFetchingPreset = true
                presetLoadError = null
                loadedPreset = null
                val result = TimetablePresetHelper.fetchPresetFromUrl(url)
                isFetchingPreset = false
                result.onSuccess { preset ->
                    loadedPreset = preset
                }.onFailure { err ->
                    presetLoadError = err.localizedMessage ?: "Failed to load timetable preset."
                }
            }

            AtveynTheme(themeMode = themeMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    val resolvedStart = lockedStartDestination
                    if (resolvedStart != null) {
                        AtveynNavHost(
                            navController = navController,
                            startDestination = resolvedStart,
                            onCompleteOnboarding = {
                                scope.launch {
                                    settingsRepository.setOnboardingCompleted(true)
                                }
                            },
                            subjectRepository = subjectRepository,
                            attendanceRepository = attendanceRepository
                        )
                    }

                    // Loading Dialog for Preset Deep Link
                    if (isFetchingPreset) {
                        AlertDialog(
                            onDismissRequest = {
                                isFetchingPreset = false
                                pendingPresetUrl = null
                            },
                            title = { Text("Loading Preset...", fontWeight = FontWeight.Bold) },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp), color = BrandViolet)
                                    Text("Fetching timetable preset subjects & timings...")
                                }
                            },
                            confirmButton = {}
                        )
                    }

                    // Error Dialog if Preset Fetch Failed
                    presetLoadError?.let { errMsg ->
                        AlertDialog(
                            onDismissRequest = {
                                presetLoadError = null
                                pendingPresetUrl = null
                            },
                            title = { Text("Could Not Load Preset", fontWeight = FontWeight.Bold) },
                            text = { Text(errMsg) },
                            confirmButton = {
                                TextButton(onClick = {
                                    presetLoadError = null
                                    pendingPresetUrl = null
                                }) {
                                    Text("Close")
                                }
                            }
                        )
                    }

                    // Confirmation Popup: "Do you want to apply this preset?"
                    loadedPreset?.let { preset ->
                        AlertDialog(
                            onDismissRequest = {
                                loadedPreset = null
                                pendingPresetUrl = null
                            },
                            shape = RoundedCornerShape(22.dp),
                            title = {
                                Text("Apply Timetable Preset?", fontWeight = FontWeight.Bold)
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 320.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Do you want to apply this preset?",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${preset.name} • ${preset.institution}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BrandViolet,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${preset.subjects.size} subjects • ${preset.timetableEntries.size} weekly classes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    preset.subjects.forEach { sub ->
                                        val count = preset.timetableEntries.count { it.subjectId == sub.id }
                                        Text(
                                            text = "• ${sub.name}${if (sub.code.isNotBlank()) " (${sub.code})" else ""} — $count classes/wk",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Applying this preset replaces your current subjects and timetable timings. No attendance data is imported.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val toApply = preset
                                        loadedPreset = null
                                        pendingPresetUrl = null
                                        scope.launch {
                                            settingsRepository.setOnboardingCompleted(true)
                                            val ok = TimetablePresetHelper.applyPreset(
                                                database = database,
                                                preset = toApply,
                                                replaceExisting = true
                                            )
                                            if (ok) {
                                                reconcileScheduleUseCase.invoke()
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Preset applied! ${toApply.subjects.size} subjects & ${toApply.timetableEntries.size} classes imported.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                                navController.navigate(NavRoutes.TIMETABLE) {
                                                    popUpTo(NavRoutes.HOME) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            } else {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Failed to apply timetable preset.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AtveynTheme.palette.accentFill,
                                        contentColor = AtveynTheme.palette.onAccentFill
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Apply Preset", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    loadedPreset = null
                                    pendingPresetUrl = null
                                }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    val updateDialogInfo = startupUpdateInfo
                    if (updateDialogInfo != null) {
                        val palette = AtveynTheme.palette
                        val accent = palette.accent
                        AlertDialog(
                            onDismissRequest = {
                                if (!isDownloadingStartupUpdate) {
                                    UpdatePromptPreferences.remindLater(this@MainActivity, updateDialogInfo.latestVersion)
                                    startupUpdateInfo = null
                                }
                            },
                            containerColor = palette.surface,
                            title = {
                                Column {
                                    Text(
                                        text = "NEW RELEASE • v${updateDialogInfo.latestVersion}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = "Atveyn Update Available",
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Installed: v${updateDialogInfo.currentVersion}",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FormattedReleaseNotes(
                                        markdown = updateDialogInfo.releaseNotes.ifBlank {
                                            "A new stable version of Atveyn is available with improvements and bug fixes."
                                        }
                                    )
                                    if (isDownloadingStartupUpdate) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { startupDownloadProgress },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = accent
                                        )
                                        Text(
                                            text = "Downloading update... ${(startupDownloadProgress * 100).toInt()}%",
                                            fontSize = 11.sp,
                                            color = accent
                                        )
                                    }
                                    if (startupUpdateError != null) {
                                        Text(
                                            text = startupUpdateError!!,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = !isDownloadingStartupUpdate && !updateDialogInfo.downloadUrl.isNullOrBlank(),
                                    onClick = {
                                        val url = updateDialogInfo.downloadUrl ?: return@Button
                                        isDownloadingStartupUpdate = true
                                        startupUpdateError = null
                                        scope.launch {
                                            val res = appUpdateManager.downloadApk(
                                                downloadUrl = url,
                                                version = updateDialogInfo.latestVersion
                                            ) { p, _, _ ->
                                                startupDownloadProgress = p
                                            }
                                            isDownloadingStartupUpdate = false
                                            res.onSuccess { file: File ->
                                                startupUpdateInfo = null
                                                appUpdateManager.installApk(file)
                                            }.onFailure { err ->
                                                startupUpdateError = err.message ?: "Download failed."
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accentFill,
                                        contentColor = palette.onAccentFill
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Update Now", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        enabled = !isDownloadingStartupUpdate,
                                        onClick = {
                                            UpdatePromptPreferences.skipVersion(this@MainActivity, updateDialogInfo.latestVersion)
                                            startupUpdateInfo = null
                                        }
                                    ) {
                                        Text("Skip")
                                    }
                                    TextButton(
                                        enabled = !isDownloadingStartupUpdate,
                                        onClick = {
                                            UpdatePromptPreferences.remindLater(this@MainActivity, updateDialogInfo.latestVersion)
                                            startupUpdateInfo = null
                                        }
                                    ) {
                                        Text("Remind Me Later")
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "atveyn" && data.host == "preset") {
            val url = data.getQueryParameter("url")
            if (!url.isNullOrBlank()) {
                pendingPresetUrl = url
            }
        }
    }

    override fun onStop() {
        super.onStop()
        WidgetUpdateHelper.refreshAllWidgets(this)
    }
}
