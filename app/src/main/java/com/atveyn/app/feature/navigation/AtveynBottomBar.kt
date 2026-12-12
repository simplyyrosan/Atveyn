package com.atveyn.app.feature.navigation

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.PlusJakartaFamily

@Composable
fun AtveynBottomBar(
    currentRoute: String?,
    onNavigateToRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AtveynTheme.palette
    val micaBase = lerp(
        palette.surfaceElevated,
        palette.accentFill,
        if (palette.isDark) 0.08f else 0.05f
    ).copy(alpha = if (palette.isDark) 0.78f else 0.86f)

    val micaSheen = Brush.verticalGradient(
        listOf(
            if (palette.isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.55f),
            Color.Transparent,
            if (palette.isDark) palette.accent.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.02f)
        )
    )

    val rimBrush = Brush.linearGradient(
        listOf(
            if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.85f),
            palette.accent.copy(alpha = 0.22f),
            palette.border.copy(alpha = 0.55f)
        )
    )

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(20.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (palette.isDark) 22.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = palette.accent.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.40f)
                )
                .clip(CircleShape)
                .background(micaBase)
                .border(BorderStroke(1.dp, rimBrush), CircleShape)
        ) {
            // Internal Mica frosted blur glow layer (Android 12+ RenderEffect blur)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurModifier)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.accent.copy(alpha = if (palette.isDark) 0.12f else 0.08f),
                                Color.Transparent,
                                palette.accentLight.copy(alpha = if (palette.isDark) 0.09f else 0.06f)
                            )
                        )
                    )
            )

            // Specular Mica top sheen
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(micaSheen)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (item in BottomNavItem.values()) {
                    val isSelected = currentRoute == item.route
                    val animatedTint by animateColorAsState(
                        targetValue = if (isSelected) palette.accent else palette.textSecondary,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "bottom_bar_tint"
                    )
                    val animatedBg by animateColorAsState(
                        targetValue = if (isSelected) {
                            palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.14f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "bottom_bar_bg"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "bottom_bar_scale"
                    )

                    val containerBorder = if (isSelected) {
                        palette.accent.copy(alpha = 0.30f)
                    } else {
                        Color.Transparent
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(animatedBg)
                            .border(BorderStroke(1.dp, containerBorder), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onNavigateToRoute(item.route) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = animatedTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                fontFamily = PlusJakartaFamily,
                                color = animatedTint,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
