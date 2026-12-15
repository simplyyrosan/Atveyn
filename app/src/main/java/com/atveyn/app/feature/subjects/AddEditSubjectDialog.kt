package com.atveyn.app.feature.subjects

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atveyn.app.core.database.entity.SubjectEntity
import com.atveyn.app.core.designsystem.theme.AtveynTheme
import com.atveyn.app.core.designsystem.theme.JetBrainsMonoFamily
import com.atveyn.app.core.designsystem.theme.SubjectPalette
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditSubjectDialog(
    editingSubject: SubjectEntity? = null,
    defaultThreshold: Double = 75.0,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Double) -> Unit
) {
    val palette = AtveynTheme.palette
    var name by remember { mutableStateOf(editingSubject?.name ?: "") }
    var code by remember { mutableStateOf(editingSubject?.code ?: "") }
    var colorHex by remember { mutableStateOf(editingSubject?.colorHex ?: "#6366F1") }
    var targetThreshold by remember {
        mutableDoubleStateOf(
            (editingSubject?.targetAttendancePercentage ?: defaultThreshold).coerceIn(0.0, 100.0)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editingSubject != null) "Edit Subject" else "New Subject",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    placeholder = { Text("e.g. Data Structures") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Subject Code") },
                    placeholder = { Text("e.g. CS201") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Text("Color Tag", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (paletteColor in SubjectPalette) {
                        val hex = String.format("#%06X", (0xFFFFFF and paletteColor.toArgb()))
                        val isSelected = colorHex.equals(hex, ignoreCase = true)

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(paletteColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) palette.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // Threshold Slider (0% - 100%) with Stepper
                ThresholdPickerBlock(
                    value = targetThreshold,
                    onValueChange = { targetThreshold = it.coerceIn(0.0, 100.0) },
                    defaultThreshold = defaultThreshold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), code.trim(), colorHex, targetThreshold)
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentFill,
                    contentColor = palette.onAccentFill
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SubjectThresholdDialog(
    subjectName: String,
    currentThreshold: Double,
    defaultThreshold: Double = 75.0,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val palette = AtveynTheme.palette
    var threshold by remember(currentThreshold) {
        mutableDoubleStateOf(currentThreshold.coerceIn(0.0, 100.0))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "CUSTOM TARGET",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Text(
                    text = subjectName,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            ThresholdPickerBlock(
                value = threshold,
                onValueChange = { threshold = it.coerceIn(0.0, 100.0) },
                defaultThreshold = defaultThreshold
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(threshold) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentFill,
                    contentColor = palette.onAccentFill
                )
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThresholdPickerBlock(
    value: Double,
    onValueChange: (Double) -> Unit,
    defaultThreshold: Double? = null
) {
    val palette = AtveynTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Target Threshold", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onValueChange((value - 1.0).coerceIn(0.0, 100.0)) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "-1%", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = String.format(Locale.US, "%.0f%%", value),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                    onClick = { onValueChange((value + 1.0).coerceIn(0.0, 100.0)) },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "+1%", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().toDouble()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentFill,
                activeTrackColor = palette.accentFill,
                inactiveTrackColor = palette.surfaceHighlight
            )
        )

        val quickValues = remember(defaultThreshold) {
            buildList {
                add(0.0 to "0%")
                add(65.0 to "65%")
                add(75.0 to "75%")
                add(85.0 to "85%")
                if (defaultThreshold != null && defaultThreshold !in listOf(0.0, 65.0, 75.0, 85.0)) {
                    add(defaultThreshold to "Def ${defaultThreshold.roundToInt()}%")
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickValues.forEach { (presetVal, label) ->
                val active = value.roundToInt() == presetVal.roundToInt()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) palette.accentSoft else palette.surfaceHighlight)
                        .border(
                            1.dp,
                            if (active) palette.accentBorder else palette.border,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onValueChange(presetVal) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = label,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) palette.accent else palette.textSecondary
                    )
                }
            }
        }
    }
}
