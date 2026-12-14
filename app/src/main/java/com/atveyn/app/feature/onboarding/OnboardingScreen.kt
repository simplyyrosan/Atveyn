package com.atveyn.app.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.atveyn.app.core.designsystem.theme.contrastTextOn
import kotlin.math.cos
import kotlin.math.sin

private data class OnboardingPageData(
    val kicker: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector?,
    val highlights: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: (startWithScan: Boolean) -> Unit
) {
    val palette = AtveynTheme.palette
    val accent = palette.accent
    val onAccent = contrastTextOn(accent)

    val pages = remember {
        listOf(
            OnboardingPageData(
                kicker = "OFFLINE TELEMETRY",
                title = "Own Your Attendance",
                subtitle = "A precision dot-matrix attendance HUD built for college students — 100% offline, zero login, zero ads, and complete privacy.",
                icon = null,
                highlights = listOf("Offline SQLite", "Safe Bunk Margin", "Zero Ads")
            ),
            OnboardingPageData(
                kicker = "OCR & PRESETS",
                title = "Scan or Apply Presets",
                subtitle = "Scan your college timetable via on-device ML Kit OCR (noon & merged lab aware), or import a shared Community Preset in one tap from the website.",
                icon = Icons.Default.CloudDownload,
                highlights = listOf("ML Kit OCR", "1-Tap Presets", "JSON Backup")
            ),
            OnboardingPageData(
                kicker = "STREAK & WHAT-IF",
                title = "Streak, Pause & Simulator",
                subtitle = "Build daily class streaks that stay intact on Sundays and holidays, toggle Pause Mode anytime, and test future skips with the What-If Engine.",
                icon = Icons.Default.LocalFireDepartment,
                highlights = listOf("Holiday-Safe Streak", "Pause Mode", "Class-End Alarms")
            ),
            OnboardingPageData(
                kicker = "WIDGETS & THEMES",
                title = "Widgets & Theme Studio",
                subtitle = "Mark Present or Absent straight from the Today's Classes widget, track your week on the Weekly Timetable widget, and customize Dark or Light themes.",
                icon = Icons.Default.Widgets,
                highlights = listOf("Today Widget", "Week Grid Widget", "Theme Studio")
            )
        )
    }

    var currentPage by remember { mutableIntStateOf(0) }
    val page = pages[currentPage]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Telemetry Bar with Skip Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "0${currentPage + 1}/0${pages.size} // ${page.kicker}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = accent
                )
            }

            TextButton(onClick = { onComplete(false) }) {
                Text(
                    text = "Skip",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Animated Feature Showcase Card
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(280)) { it / 4 * dir } + fadeIn(tween(240)))
                    .togetherWith(slideOutHorizontally(tween(220)) { -it / 4 * dir } + fadeOut(tween(180)))
            },
            label = "OnboardingPage"
        ) { pageIdx ->
            val item = pages[pageIdx]
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Dot-Matrix Ring + High-Contrast Emblem
                    Box(
                        modifier = Modifier.size(124.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outerR = size.minDimension * 0.46f
                            val totalDots = 24
                            val litDots = ((pageIdx + 1) * totalDots) / pages.size
                            for (i in 0 until totalDots) {
                                val angle = Math.toRadians((i.toDouble() / totalDots) * 360.0 - 90.0)
                                val x = cx + (cos(angle) * outerR).toFloat()
                                val y = cy + (sin(angle) * outerR).toFloat()
                                drawCircle(
                                    color = if (i < litDots) accent else trackColor,
                                    radius = 2.6.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }

                        // Always dark-obsidian badge with accent border so the logo & icon pop in both Light & Dark modes
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF14161D))
                                .border(1.5.dp, accent.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.icon == null) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_atveyn_logo),
                                    contentDescription = "Atveyn Logo",
                                    colorFilter = ColorFilter.tint(accent),
                                    modifier = Modifier.size(48.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Feature Highlight Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item.highlights.forEach { chip ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accent.copy(alpha = 0.12f))
                                    .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = chip,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (MaterialTheme.colorScheme.background.red > 0.5f) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        accent
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls: Dot-Matrix Progress + Navigation Actions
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
                        animationSpec = tween(220),
                        label = "OnboardingDot"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(pillWidth)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isSelected) accent
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                            )
                            .clickable { currentPage = i }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (currentPage < pages.size - 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentPage > 0) {
                        OutlinedButton(
                            onClick = { currentPage-- },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Back", fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = { currentPage++ },
                        modifier = Modifier
                            .weight(if (currentPage > 0) 2f else 1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent
                        )
                    ) {
                        Text("Continue", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Button(
                    onClick = { onComplete(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    )
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Timetable Now", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { onComplete(false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enter App / Use Preset Later", fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
