package com.atveyn.app.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.R
import com.atveyn.app.core.designsystem.components.GlassCard
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sin

private data class OnboardingStep(
    val number: String,
    val title: String,
    val detail: String
)

private data class OnboardingPageData(
    val kicker: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector?,
    val steps: List<OnboardingStep>,
    val showQuickSetupActions: Boolean = false
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onComplete: (startWithScan: Boolean) -> Unit,
    onOpenPresets: () -> Unit = {}
) {
    val palette = AtveynTheme.palette
    val scope = rememberCoroutineScope()

    val pages = remember {
        listOf(
            OnboardingPageData(
                kicker = "WELCOME",
                title = "Track Attendance Smarter",
                subtitle = "100% offline-first college attendance telemetry. Zero login, zero ads, and complete privacy.",
                icon = null,
                steps = listOf(
                    OnboardingStep("01", "Load Timetable Once", "Scan an image/PDF, pick a community preset, or add classes manually."),
                    OnboardingStep("02", "Log in One Tap", "Mark Present or Absent from reminders, dashboard, or home screen widgets."),
                    OnboardingStep("03", "Know Safe Bunks", "See exact skip & recovery margins and simulate future classes.")
                )
            ),
            OnboardingPageData(
                kicker = "TIMETABLE & PRESETS",
                title = "3 Ways to Set Up",
                subtitle = "Get your weekly classes loaded in under 30 seconds — choose whichever fits best.",
                icon = Icons.Default.CloudDownload,
                steps = listOf(
                    OnboardingStep("01", "OCR Timetable Scanner", "Reads college grids, merged 2-3hr labs, and 11 AM - 12 NOON vs 12 PM slots."),
                    OnboardingStep("02", "Community Presets", "Browse shared college timetables online and import subjects & timings in 1 tap."),
                    OnboardingStep("03", "Manual or JSON Restore", "Add individual classes anytime or restore a full JSON backup in Settings.")
                ),
                showQuickSetupActions = true
            ),
            OnboardingPageData(
                kicker = "DAILY TRACKING",
                title = "Never Miss a Count",
                subtitle = "Stay above your target without manual spreadsheet math.",
                icon = Icons.Default.LocalFireDepartment,
                steps = listOf(
                    OnboardingStep("01", "Class-End Notifications", "Optional AlarmManager alerts let you mark attendance from your notification shade."),
                    OnboardingStep("02", "Holiday Calendar", "Pick single days or ranges on the Holiday calendar — cancelled days won't hurt your %."),
                    OnboardingStep("03", "Streak & Pause Mode", "Sundays & holidays never break your streak; toggle Pause during exams or breaks.")
                )
            ),
            OnboardingPageData(
                kicker = "WIDGETS & THEMES",
                title = "Widgets & Theme Studio",
                subtitle = "Check today's classes from your home screen and customize every color.",
                icon = Icons.Default.Widgets,
                steps = listOf(
                    OnboardingStep("01", "Today & Weekly Widgets", "Mark Present/Absent on Today's widget or view the whole week on the Calendar grid."),
                    OnboardingStep("02", "Custom Subject Targets", "Set a global target (0-100%) or override thresholds per individual subject."),
                    OnboardingStep("03", "Dark & Light Theme Studio", "Pick Kalo Lime, Pulse Rose, or any custom accent across the entire app.")
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val currentPage = pagerState.currentPage
    val activePage = pages[currentPage]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header with Step Tag & Skip Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accentBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "0${currentPage + 1}/0${pages.size} // ${activePage.kicker}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = palette.accent
                )
            }

            TextButton(onClick = { onComplete(false) }) {
                Text(
                    text = "Skip",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
            }
        }

        // Stationary GlassCard container — dot-matrix ring animates & only inner content slides
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            var ringRevealed by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { ringRevealed = true }

            val targetRingFraction = if (ringRevealed) {
                (currentPage + 1).toFloat() / pages.size.toFloat()
            } else {
                0f
            }
            val animatedRingFraction by animateFloatAsState(
                targetValue = targetRingFraction,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                label = "onboarding_dot_ring_progress"
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Concentric Dot-Matrix Ring (HomeScreen loading animation) + Emblem
                    Box(
                        modifier = Modifier.size(112.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = if (palette.isDark) Color(0xFF232734) else Color(0xFFDDE3EC)
                        val dotFillColor = palette.accentFill
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outerR = (size.minDimension / 2f) - 4.dp.toPx()
                            val innerR = outerR - 8.dp.toPx()

                            val outerDots = 36
                            val innerDots = 24
                            val activeOuterCount = (animatedRingFraction * outerDots).roundToInt()
                            val activeInnerCount = (animatedRingFraction * innerDots).roundToInt()

                            val outerDotR = 2.2.dp.toPx()
                            val innerDotR = 1.6.dp.toPx()

                            for (i in 0 until outerDots) {
                                val angle = Math.toRadians(-90.0 + (360.0 / outerDots) * i)
                                val x = cx + (cos(angle) * outerR).toFloat()
                                val y = cy + (sin(angle) * outerR).toFloat()
                                drawCircle(
                                    color = if (i < activeOuterCount) dotFillColor else trackColor,
                                    radius = outerDotR,
                                    center = Offset(x, y)
                                )
                            }

                            for (i in 0 until innerDots) {
                                val angle = Math.toRadians(-90.0 + (360.0 / innerDots) * i)
                                val x = cx + (cos(angle) * innerR).toFloat()
                                val y = cy + (sin(angle) * innerR).toFloat()
                                drawCircle(
                                    color = if (i < activeInnerCount) dotFillColor.copy(alpha = 0.65f) else trackColor.copy(alpha = 0.55f),
                                    radius = innerDotR,
                                    center = Offset(x, y)
                                )
                            }
                        }

                        // Clean surface emblem with subtle drop shadow & themed outline in Light mode
                        val emblemBg = if (palette.isDark) palette.surfaceHighlight else Color.White
                        val emblemBorder = if (palette.isDark) palette.accentBorder else palette.accent.copy(alpha = 0.55f)
                        val logoTint = if (palette.isDark) palette.accentFill else palette.accent
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .then(
                                    if (!palette.isDark) {
                                        Modifier.shadow(
                                            elevation = 10.dp,
                                            shape = CircleShape,
                                            ambientColor = palette.accent.copy(alpha = 0.25f),
                                            spotColor = palette.accent.copy(alpha = 0.22f)
                                        )
                                    } else Modifier
                                )
                                .clip(CircleShape)
                                .background(emblemBg)
                                .border(1.5.dp, emblemBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = pages[currentPage],
                                transitionSpec = {
                                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                                },
                                label = "onboarding_emblem"
                            ) { activeItem ->
                                if (activeItem.icon == null) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_atveyn_logo),
                                        contentDescription = "Atveyn Logo",
                                        colorFilter = ColorFilter.tint(logoTint),
                                        modifier = Modifier.size(38.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = activeItem.icon,
                                        contentDescription = null,
                                        tint = logoTint,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Slide only the inner card content
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth(),
                        beyondBoundsPageCount = 1
                    ) { pageIdx ->
                        val item = pages[pageIdx]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = palette.textPrimary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Guided "How It Works" Step List
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item.steps.forEach { step ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(palette.surfaceHighlight)
                                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(palette.accentSoft)
                                                .border(1.dp, palette.accentBorder, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = step.number,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = palette.accent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = step.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = step.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            if (item.showQuickSetupActions) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onComplete(true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accentFill,
                                            contentColor = palette.onAccentFill
                                        )
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Scan OCR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = onOpenPresets,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Presets", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Progress Pills & Navigation Buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in pages.indices) {
                    val isSelected = i == currentPage
                    val pillWidth by animateDpAsState(
                        targetValue = if (isSelected) 26.dp else 7.dp,
                        animationSpec = tween(200),
                        label = "OnboardingDot"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(pillWidth)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isSelected) palette.accentFill
                                else palette.textPrimary.copy(alpha = 0.2f)
                            )
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(i) }
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentPage < pages.size - 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentPage > 0) {
                        OutlinedButton(
                            onClick = { scope.launch { pagerState.animateScrollToPage(currentPage - 1) } },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Back", fontWeight = FontWeight.Medium, color = palette.textPrimary)
                        }
                    }
                    Button(
                        onClick = { scope.launch { pagerState.animateScrollToPage(currentPage + 1) } },
                        modifier = Modifier
                            .weight(if (currentPage > 0) 2f else 1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentFill,
                            contentColor = palette.onAccentFill
                        )
                    ) {
                        Text("Continue", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onComplete(true) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentFill,
                            contentColor = palette.onAccentFill
                        )
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Timetable", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenPresets,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Presets", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = { onComplete(false) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(15.dp), tint = palette.accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Go to Dashboard", fontWeight = FontWeight.SemiBold, color = palette.accent)
                }
            }
        }
    }
}
