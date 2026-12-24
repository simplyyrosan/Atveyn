package com.atveyn.app.feature.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.atveyn.app.feature.dashboard.DashboardScreen
import com.atveyn.app.feature.dashboard.DashboardViewModel
import com.atveyn.app.feature.holidays.HolidayScreen
import com.atveyn.app.feature.holidays.HolidayViewModel
import com.atveyn.app.feature.onboarding.OnboardingScreen
import com.atveyn.app.feature.scanner.ScannerScreen
import com.atveyn.app.feature.scanner.ScannerViewModel
import com.atveyn.app.feature.settings.SettingsScreen
import com.atveyn.app.feature.settings.SettingsViewModel
import com.atveyn.app.feature.stats.StatsScreen
import com.atveyn.app.feature.stats.StatsViewModel
import com.atveyn.app.feature.subjects.SubjectDetailScreen
import com.atveyn.app.feature.subjects.SubjectsScreen
import com.atveyn.app.feature.subjects.SubjectsViewModel
import com.atveyn.app.feature.timetable.TimetableScreen
import com.atveyn.app.feature.timetable.TimetableViewModel

@Composable
fun AtveynNavHost(
    navController: NavHostController,
    startDestination: String,
    onCompleteOnboarding: (Boolean) -> Unit,
    subjectRepository: com.atveyn.app.domain.repository.SubjectRepository,
    attendanceRepository: com.atveyn.app.domain.repository.AttendanceRepository
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in listOf(
        NavRoutes.HOME,
        NavRoutes.TIMETABLE,
        NavRoutes.STATS,
        NavRoutes.SUBJECTS,
        NavRoutes.SETTINGS
    )

    val hazeState = remember { HazeState() }

    val navigateToTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            if (route == NavRoutes.HOME) {
                val popped = navController.popBackStack(NavRoutes.HOME, inclusive = false)
                if (!popped) {
                    navController.navigate(NavRoutes.HOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                navController.navigate(route) {
                    popUpTo(NavRoutes.HOME) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    val safeNavigateBack: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigate(NavRoutes.HOME) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        ) {
            composable(NavRoutes.ONBOARDING) {
                val context = LocalContext.current
                OnboardingScreen(
                    onComplete = { startWithScan ->
                        onCompleteOnboarding(startWithScan)
                        if (startWithScan) {
                            navController.navigate(NavRoutes.SCANNER) {
                                popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                                launchSingleTop = true
                            }
                        } else {
                            navController.navigate(NavRoutes.HOME) {
                                popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onOpenPresets = {
                        onCompleteOnboarding(false)
                        navController.navigate(NavRoutes.HOME) {
                            popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                            launchSingleTop = true
                        }
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://simplyyrosan.github.io/Atveyn/?tab=presets#presets")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }

            composable(NavRoutes.HOME) {
                val viewModel: DashboardViewModel = hiltViewModel()
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToScanner = {
                        navController.navigate(NavRoutes.SCANNER) { launchSingleTop = true }
                    },
                    onNavigateToSubjectDetail = { subId ->
                        navController.navigate(NavRoutes.subjectDetail(subId)) { launchSingleTop = true }
                    },
                    onNavigateToHolidays = {
                        navController.navigate(NavRoutes.HOLIDAYS) { launchSingleTop = true }
                    },
                    onNavigateToTimetable = { navigateToTab(NavRoutes.TIMETABLE) }
                )
            }

            composable(NavRoutes.TIMETABLE) {
                val viewModel: TimetableViewModel = hiltViewModel()
                TimetableScreen(
                    viewModel = viewModel,
                    onNavigateToScanner = {
                        navController.navigate(NavRoutes.SCANNER) { launchSingleTop = true }
                    }
                )
            }

            composable(NavRoutes.STATS) {
                val viewModel: StatsViewModel = hiltViewModel()
                StatsScreen(
                    viewModel = viewModel,
                    onNavigateToSubjectDetail = { subId ->
                        navController.navigate(NavRoutes.subjectDetail(subId)) { launchSingleTop = true }
                    }
                )
            }

            composable(NavRoutes.SUBJECTS) {
                val viewModel: SubjectsViewModel = hiltViewModel()
                SubjectsScreen(
                    viewModel = viewModel,
                    onNavigateToSubjectDetail = { subId ->
                        navController.navigate(NavRoutes.subjectDetail(subId)) { launchSingleTop = true }
                    }
                )
            }

            composable(
                route = NavRoutes.SUBJECT_DETAIL,
                arguments = listOf(navArgument("subjectId") { type = NavType.LongType })
            ) { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getLong("subjectId") ?: -1L
                val viewModel: SubjectsViewModel = hiltViewModel()
                SubjectDetailScreen(
                    subjectId = subjectId,
                    viewModel = viewModel,
                    subjectRepository = subjectRepository,
                    attendanceRepository = attendanceRepository,
                    onNavigateBack = safeNavigateBack
                )
            }

            composable(NavRoutes.SCANNER) {
                val viewModel: ScannerViewModel = hiltViewModel()
                ScannerScreen(
                    viewModel = viewModel,
                    onNavigateBack = safeNavigateBack,
                    onTimetableSaved = {
                        val popped = navController.popBackStack(NavRoutes.HOME, inclusive = false)
                        if (!popped) {
                            navController.navigate(NavRoutes.HOME) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable(NavRoutes.HOLIDAYS) {
                val viewModel: HolidayViewModel = hiltViewModel()
                HolidayScreen(
                    viewModel = viewModel,
                    onNavigateBack = safeNavigateBack
                )
            }

            composable(NavRoutes.SETTINGS) {
                val viewModel: SettingsViewModel = hiltViewModel()
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateToHolidays = {
                        navController.navigate(NavRoutes.HOLIDAYS) { launchSingleTop = true }
                    }
                )
            }
        }

        if (showBottomBar) {
            AtveynBottomBar(
                currentRoute = currentRoute,
                hazeState = hazeState,
                onNavigateToRoute = navigateToTab,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
