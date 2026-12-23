package com.suhaas.taskmaster.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.AppThemeMode
import com.suhaas.taskmaster.domain.model.CompletionSoundStyle
import com.suhaas.taskmaster.domain.model.DefaultStartScreen
import com.suhaas.taskmaster.domain.model.FocusTimerStyle
import com.suhaas.taskmaster.domain.model.StartOfWeekPreference
import com.suhaas.taskmaster.domain.model.TimeFormatPreference
import com.suhaas.taskmaster.ui.components.ComposerPillChip
import com.suhaas.taskmaster.ui.components.GroupedDetailsCard
import com.suhaas.taskmaster.ui.components.InsetRowDivider
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3EveningIndigo
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenTutorial: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val isEInk = LocalIsEInkTheme.current

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    BackHandler(onBack = onBack)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportBackup { json ->
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    fun themedAccent(color: Color): Color = if (isEInk) primaryColor else color

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar (matches Task Details clean centered header)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                ) {
                    Icon(
                        imageVector = TaskMasterIcons.ChevronLeft,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 32.dp)
            ) {
                // Live Backup / Restore feedback banner
                AnimatedVisibility(visible = backupState !is BackupUiState.Idle) {
                    when (val st = backupState) {
                        is BackupUiState.Working -> {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "Processing backup...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        is BackupUiState.Success -> {
                            val accent = themedAccent(Things3LogbookGreen)
                            Surface(
                                color = accent.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = TaskMasterIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = st.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { viewModel.clearBackupBanner() }
                                    ) {
                                        Icon(
                                            imageVector = TaskMasterIcons.Close,
                                            contentDescription = "Dismiss",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        is BackupUiState.Error -> {
                            val accent = themedAccent(PriorityHighColor)
                            Surface(
                                color = accent.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = TaskMasterIcons.Block,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = st.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { viewModel.clearBackupBanner() }
                                    ) {
                                        Icon(
                                            imageVector = TaskMasterIcons.Close,
                                            contentDescription = "Dismiss",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        BackupUiState.Idle -> Unit
                    }
                }

                // Group 1: Appearance (Theme including E-Ink + Row Density)
                GroupedDetailsCard {
                    SettingsChoiceSection(
                        icon = TaskMasterIcons.Palette,
                        iconTint = themedAccent(Things3EveningIndigo),
                        title = "Theme",
                        subtitle = "Choose your visual look"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AppThemeMode.SYSTEM,
                                AppThemeMode.LIGHT,
                                AppThemeMode.DARK
                            ).forEach { mode ->
                                ComposerPillChip(
                                    label = mode.label,
                                    selected = prefs.themeMode == mode,
                                    accentColor = themedAccent(Things3EveningIndigo),
                                    onClick = { viewModel.setThemeMode(mode) }
                                )
                            }
                        }
                    }

                    InsetRowDivider()

                    SettingsToggleRow(
                        icon = TaskMasterIcons.ViewAgenda,
                        iconTint = themedAccent(Things3Blue),
                        title = "Compact Task Rows",
                        subtitle = "Fit more tasks on screen at once",
                        checked = prefs.compactTaskRows,
                        onCheckedChange = viewModel::setCompactTaskRows
                    )
                }

                // Group 1.5: Sound & Haptics (Synthesized PCM Micro-Delights)
                GroupedDetailsCard {
                    SettingsChoiceSection(
                        icon = TaskMasterIcons.VolumeUp,
                        iconTint = themedAccent(Things3LogbookGreen),
                        title = "Task Complete Sound",
                        subtitle = "Tap a sound to preview · Respects Silent mode"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompletionSoundStyle.entries.forEach { style ->
                                ComposerPillChip(
                                    label = style.label,
                                    selected = prefs.completionSoundStyle == style,
                                    accentColor = themedAccent(Things3LogbookGreen),
                                    onClick = { viewModel.setCompletionSoundStyle(style) }
                                )
                            }
                        }
                    }

                    InsetRowDivider()

                    SettingsToggleRow(
                        icon = TaskMasterIcons.Vibration,
                        iconTint = themedAccent(Things3AnytimeTeal),
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile vibrations on complete, delete & drag",
                        checked = prefs.hapticsEnabled,
                        onCheckedChange = viewModel::setHapticsEnabled
                    )
                }

                // Group 2: Date & Time (Time Format + Start Day of Week)
                GroupedDetailsCard {
                    SettingsChoiceSection(
                        icon = TaskMasterIcons.Schedule,
                        iconTint = themedAccent(Things3Blue),
                        title = "Time Format",
                        subtitle = "Preview: ${formatTimeMinutes(17 * 60 + 30)}"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TimeFormatPreference.entries.forEach { fmt ->
                                ComposerPillChip(
                                    label = fmt.label,
                                    selected = prefs.timeFormat == fmt,
                                    accentColor = themedAccent(Things3Blue),
                                    onClick = { viewModel.setTimeFormat(fmt) }
                                )
                            }
                        }
                    }

                    InsetRowDivider()

                    SettingsChoiceSection(
                        icon = TaskMasterIcons.DateRange,
                        iconTint = themedAccent(Things3AnytimeTeal),
                        title = "Start of Week",
                        subtitle = "Sets weekly repeat & \"next week\" start"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StartOfWeekPreference.entries.forEach { day ->
                                ComposerPillChip(
                                    label = day.label,
                                    selected = prefs.startOfWeek == day,
                                    accentColor = themedAccent(Things3AnytimeTeal),
                                    onClick = { viewModel.setStartOfWeek(day) }
                                )
                            }
                        }
                    }
                }

                // Group 3: Workflow & Focus
                GroupedDetailsCard {
                    SettingsChoiceSection(
                        icon = TaskMasterIcons.Star,
                        iconTint = themedAccent(Things3TodayYellow),
                        title = "Default Start Screen",
                        subtitle = "Screen shown when opening TaskMaster"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DefaultStartScreen.entries.forEach { start ->
                                ComposerPillChip(
                                    label = start.label,
                                    selected = prefs.defaultStartScreen == start,
                                    accentColor = themedAccent(Things3TodayYellow),
                                    leadingIcon = if (start == DefaultStartScreen.TODAY) TaskMasterIcons.Star else TaskMasterIcons.Inbox,
                                    leadingIconTint = themedAccent(if (start == DefaultStartScreen.TODAY) Things3TodayYellow else Things3Blue),
                                    onClick = { viewModel.setDefaultStartScreen(start) }
                                )
                            }
                        }
                    }

                    InsetRowDivider()

                    SettingsToggleRow(
                        icon = TaskMasterIcons.Notes,
                        iconTint = themedAccent(Things3Blue),
                        title = "Smart Natural Language",
                        subtitle = "Auto-detect dates, times, priority & #tags",
                        checked = prefs.nlpEnabledByDefault,
                        onCheckedChange = viewModel::setNlpEnabledByDefault
                    )

                    InsetRowDivider()

                    SettingsToggleRow(
                        icon = TaskMasterIcons.Delete,
                        iconTint = themedAccent(PriorityHighColor),
                        title = "Confirm Before Deleting",
                        subtitle = "Ask before deleting a task",
                        checked = prefs.confirmBeforeDelete,
                        onCheckedChange = viewModel::setConfirmBeforeDelete
                    )

                    InsetRowDivider()

                    SettingsChoiceSection(
                        icon = TaskMasterIcons.Timer,
                        iconTint = themedAccent(Things3PomodoroCoral),
                        title = "Default Pomodoro Length",
                        subtitle = "Focus session duration"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15, 25, 45, 60).forEach { mins ->
                                ComposerPillChip(
                                    label = "${mins}m",
                                    selected = prefs.defaultPomodoroMinutes == mins,
                                    accentColor = themedAccent(Things3PomodoroCoral),
                                    onClick = { viewModel.setDefaultPomodoroMinutes(mins) }
                                )
                            }
                        }
                    }

                    InsetRowDivider()

                    SettingsChoiceSection(
                        icon = TaskMasterIcons.Schedule,
                        iconTint = themedAccent(Things3Blue),
                        title = "Focus Timer Display",
                        subtitle = "Choose circular ring or vintage split-flap clock"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FocusTimerStyle.entries.forEach { style ->
                                ComposerPillChip(
                                    label = style.label,
                                    selected = prefs.focusTimerStyle == style,
                                    accentColor = themedAccent(Things3Blue),
                                    onClick = { viewModel.setFocusTimerStyle(style) }
                                )
                            }
                        }
                    }
                }

                // Group 4: Local Backup & Restore (100% Offline JSON)
                GroupedDetailsCard {
                    SettingsActionRow(
                        icon = TaskMasterIcons.Upload,
                        iconTint = themedAccent(Things3LogbookGreen),
                        title = "Export Backup (.json)",
                        subtitle = "Save all tasks, areas, projects & settings offline",
                        onClick = {
                            val fileName = "taskmaster-backup-${LocalDate.now()}.json"
                            exportLauncher.launch(fileName)
                        }
                    )

                    InsetRowDivider()

                    SettingsActionRow(
                        icon = TaskMasterIcons.Download,
                        iconTint = themedAccent(Things3SomedayAmber),
                        title = "Restore Backup (.json)",
                        subtitle = "Import a saved TaskMaster backup file",
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                }

                // Group 5: Help & Quick Tutorial
                GroupedDetailsCard {
                    SettingsActionRow(
                        icon = TaskMasterIcons.Sparkles,
                        iconTint = themedAccent(Things3Blue),
                        title = "Quick Tutorial",
                        subtitle = "Replay the walkthrough anytime",
                        onClick = onOpenTutorial
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "TaskMaster · 100% Offline · Data stays on your device",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    if (pendingRestoreUri != null) {
        val targetUri = pendingRestoreUri!!
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore Backup?") },
            text = {
                Text("This will replace your current tasks, areas, projects, and settings with the selected backup file.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        viewModel.restoreBackup {
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(targetUri)?.bufferedReader(Charsets.UTF_8)?.use {
                                    it.readText()
                                } ?: error("Unable to read selected file")
                            }
                        }
                    }
                ) {
                    Text("Restore", color = themedAccent(Things3SomedayAmber), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.13f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun SettingsChoiceSection(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIconBadge(icon = icon, tint = iconTint)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        Box(modifier = Modifier.padding(start = 42.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        SettingsIconBadge(icon = icon, tint = iconTint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        SettingsIconBadge(icon = icon, tint = iconTint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
