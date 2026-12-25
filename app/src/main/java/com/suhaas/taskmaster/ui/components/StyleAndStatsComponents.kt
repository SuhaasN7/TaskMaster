package com.suhaas.taskmaster.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.screens.DailyFocusStats
import com.suhaas.taskmaster.ui.screens.formatCompactDuration
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber

object AreaProjectStylePresets {
    val colors: List<Long> = listOf(
        0xFF3D7BF5L, // Blue
        0xFF14B8A6L, // Teal
        0xFF22C55EL, // Green
        0xFFF5B700L, // Yellow
        0xFFF97316L, // Orange
        0xFFEF4444L, // Coral Red
        0xFFEC4899L, // Pink
        0xFFA855F7L, // Purple
        0xFF6366F1L, // Indigo
        0xFF64748BL  // Slate
    )

    val emojis: List<String> = listOf(
        "💼", "🏠", "🎯", "🚀", "💪", "📚",
        "💡", "🎨", "💰", "🛒", "✈️", "🎵",
        "💻", "🌿", "❤️", "🔥", "⚡", "📝",
        "🏆", "🧠", "☕", "🎓"
    )
}

@Composable
fun Area.resolvedColor(): Color = MaterialTheme.colorScheme.secondary

fun Project.resolvedColor(): Color = colorHex?.let { Color(it) } ?: Things3Blue

@Composable
fun EntityGlyph(
    emoji: String?,
    fallbackIcon: ImageVector,
    tint: Color,
    size: Dp = 20.dp,
    badgeSize: Dp? = null
) {
    if (badgeSize != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(badgeSize)
                .clip(RoundedCornerShape(badgeSize * 0.28f))
                .background(tint.copy(alpha = 0.14f))
        ) {
            if (!emoji.isNullOrBlank()) {
                Text(text = emoji, fontSize = (size.value * 0.85f).sp)
            } else {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(size)
                )
            }
        }
    } else {
        if (!emoji.isNullOrBlank()) {
            Text(text = emoji, fontSize = (size.value * 0.9f).sp)
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AreaProjectEditorDialog(
    dialogTitle: String,
    fieldLabel: String,
    initialTitle: String = "",
    initialColorHex: Long? = null,
    initialEmoji: String? = null,
    showColorPicker: Boolean = true,
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (title: String, colorHex: Long?, emoji: String?) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var selectedColorHex by remember { mutableStateOf(if (showColorPicker) initialColorHex else null) }
    var selectedEmoji by remember { mutableStateOf(initialEmoji) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EntityGlyph(
                    emoji = selectedEmoji,
                    fallbackIcon = TaskMasterIcons.Folder,
                    tint = if (showColorPicker) {
                        selectedColorHex?.let { Color(it) } ?: Things3Blue
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                    size = 18.dp,
                    badgeSize = 32.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(dialogTitle, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(fieldLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Color swatch grid (Projects only — Areas stay colorless)
                if (showColorPicker) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Color",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AreaProjectStylePresets.colors.forEach { hex ->
                                val picked = selectedColorHex == hex
                                val swatchColor = Color(hex)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .then(
                                            if (picked) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable {
                                            selectedColorHex = if (picked) null else hex
                                        }
                                ) {
                                    if (picked) {
                                        Icon(
                                            imageVector = TaskMasterIcons.Check,
                                            contentDescription = "Selected color",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Emoji picker grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Emoji (optional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (selectedEmoji != null) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedEmoji = null }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AreaProjectStylePresets.emojis.forEach { emoji ->
                            val picked = selectedEmoji == emoji
                            val accent = selectedColorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (picked) accent.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                    .then(
                                        if (picked) Modifier.border(1.2.dp, accent, RoundedCornerShape(10.dp))
                                        else Modifier
                                    )
                                    .clickable {
                                        selectedEmoji = if (picked) null else emoji
                                    }
                            ) {
                                Text(text = emoji, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title.trim(), selectedColorHex, selectedEmoji)
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DailySummaryStatsCard(
    stats: DailyFocusStats,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Today's Summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (stats.currentStreakDays > 0) {
                    Surface(
                        color = Things3SomedayAmber.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "🔥 ${stats.currentStreakDays}d streak",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Things3SomedayAmber,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatPillTile(
                    value = stats.completedToday.toString(),
                    label = "Done today",
                    accent = Things3LogbookGreen,
                    modifier = Modifier.weight(1f)
                )
                StatPillTile(
                    value = if (stats.focusedSecondsToday > 0) formatCompactDuration(stats.focusedSecondsToday) else "0m",
                    label = "Focused",
                    accent = Things3PomodoroCoral,
                    modifier = Modifier.weight(1f)
                )
                StatPillTile(
                    value = stats.totalCompleted.toString(),
                    label = "All-time",
                    accent = Things3Blue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatPillTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.09f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
