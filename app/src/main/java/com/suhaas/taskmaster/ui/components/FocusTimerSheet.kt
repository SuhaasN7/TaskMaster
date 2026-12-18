package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.ui.screens.DailyFocusStats
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import com.suhaas.taskmaster.ui.screens.formatCompactDuration
import com.suhaas.taskmaster.ui.screens.formatDurationTimer
import com.suhaas.taskmaster.ui.theme.LocalAppPreferences
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral

@Composable
fun MiniTimerBar(
    session: TimeSession?,
    elapsedSeconds: Int,
    linkedTask: Task?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onComplete: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = session != null,
        enter = expandVertically(TaskMasterMotion.emphasizedTween()) + fadeIn(),
        exit = shrinkVertically(TaskMasterMotion.emphasizedTween(180)) + fadeOut(),
        modifier = modifier
    ) {
        if (session != null) {
            val accentColor by animateColorAsState(
                targetValue = session.accentColor(),
                animationSpec = TaskMasterMotion.emphasizedTween(),
                label = "miniTimerAccent"
            )
            val displaySeconds = remember(session, elapsedSeconds) {
                val target = session.targetDurationSeconds
                if (session.mode == TimeTrackingMode.POMODORO && target != null) {
                    (target - elapsedSeconds).coerceAtLeast(0)
                } else {
                    elapsedSeconds
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable(onClick = onExpand)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = TaskMasterIcons.Timer,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = linkedTask?.title ?: session.phaseLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${session.phaseLabel()} · ${formatDurationTimer(displaySeconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                    AnimatedIconButton(
                        onClick = {
                            if (session.status == TimeSessionStatus.RUNNING) onPause() else onResume()
                        }
                    ) {
                        Icon(
                            imageVector = if (session.status == TimeSessionStatus.RUNNING) {
                                TaskMasterIcons.Pause
                            } else {
                                TaskMasterIcons.PlayArrow
                            },
                            contentDescription = "Pause or resume timer",
                            tint = accentColor
                        )
                    }
                    AnimatedIconButton(onClick = onComplete) {
                        Icon(
                            imageVector = TaskMasterIcons.Check,
                            contentDescription = "Finish session",
                            tint = Things3AnytimeTeal
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusTimerSheet(
    activeSession: TimeSession?,
    elapsedSeconds: Int,
    linkedTask: Task?,
    dailyStats: DailyFocusStats = DailyFocusStats(),
    onStart: (TimeTrackingMode, PomodoroPhase, Int?) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember(activeSession?.mode) {
        mutableStateOf(activeSession?.mode ?: TimeTrackingMode.POMODORO)
    }
    var selectedPhase by remember(activeSession?.phase) {
        mutableStateOf(activeSession?.phase ?: PomodoroPhase.FOCUS)
    }

    val appPrefs = LocalAppPreferences.current
    val defaultFocusSeconds = appPrefs.defaultPomodoroMinutes * 60
    val targetSeconds = activeSession?.targetDurationSeconds
        ?: if (selectedMode == TimeTrackingMode.POMODORO) {
            if (selectedPhase == PomodoroPhase.FOCUS) defaultFocusSeconds else TaskViewModel.phaseDefaultSeconds(selectedPhase)
        } else {
            null
        }

    val displaySeconds = if (selectedMode == TimeTrackingMode.POMODORO && targetSeconds != null) {
        val currentElapsed = if (activeSession != null) elapsedSeconds else 0
        (targetSeconds - currentElapsed).coerceAtLeast(0)
    } else {
        if (activeSession != null) elapsedSeconds else 0
    }

    val targetProgress = when {
        activeSession == null -> if (selectedMode == TimeTrackingMode.POMODORO) 1f else 0f
        selectedMode == TimeTrackingMode.POMODORO && targetSeconds != null && targetSeconds > 0 ->
            ((targetSeconds - elapsedSeconds).toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
        else -> ((elapsedSeconds % 60) / 60f).coerceIn(0f, 1f)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = TaskMasterMotion.emphasizedTween(350),
        label = "timerRingProgress"
    )
    val accentColor by animateColorAsState(
        targetValue = when {
            selectedMode == TimeTrackingMode.STOPWATCH -> Things3Blue
            selectedPhase == PomodoroPhase.FOCUS -> Things3PomodoroCoral
            else -> Things3AnytimeTeal
        },
        animationSpec = TaskMasterMotion.emphasizedTween(),
        label = "timerAccent"
    )

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = linkedTask?.title ?: "Focus Timer",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            val focusText = if (dailyStats.focusedSecondsToday > 0) {
                formatCompactDuration(dailyStats.focusedSecondsToday)
            } else {
                "0m"
            }
            val streakPart = if (dailyStats.currentStreakDays > 0) " · 🔥 ${dailyStats.currentStreakDays}d" else ""
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = CircleShape
            ) {
                Text(
                    text = "Today: ${dailyStats.completedToday} done · $focusText focused$streakPart",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow {
                TimeTrackingMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = selectedMode == mode,
                        onClick = {
                            if (activeSession == null) {
                                selectedMode = mode
                                if (mode == TimeTrackingMode.STOPWATCH) {
                                    selectedPhase = PomodoroPhase.FREE_TRACK
                                } else if (selectedPhase == PomodoroPhase.FREE_TRACK) {
                                    selectedPhase = PomodoroPhase.FOCUS
                                }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = TimeTrackingMode.entries.size
                        ),
                        enabled = activeSession == null || activeSession.mode == mode
                    ) {
                        Text(if (mode == TimeTrackingMode.POMODORO) "Pomodoro" else "Stopwatch")
                    }
                }
            }

            AnimatedVisibility(visible = selectedMode == TimeTrackingMode.POMODORO) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    listOf(
                        PomodoroPhase.FOCUS to "Focus ${appPrefs.defaultPomodoroMinutes}m",
                        PomodoroPhase.SHORT_BREAK to "Short 5m",
                        PomodoroPhase.LONG_BREAK to "Long 15m"
                    ).forEach { (phase, label) ->
                        FilterChip(
                            selected = selectedPhase == phase,
                            onClick = {
                                selectedPhase = phase
                                if (activeSession != null) {
                                    onStart(
                                        TimeTrackingMode.POMODORO,
                                        phase,
                                        if (phase == PomodoroPhase.FOCUS) defaultFocusSeconds else TaskViewModel.phaseDefaultSeconds(phase)
                                    )
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(210.dp)
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        targetState = formatDurationTimer(displaySeconds),
                        transitionSpec = {
                            fadeIn(TaskMasterMotion.emphasizedTween(150))
                                .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(100)))
                        },
                        label = "timerReadout"
                    ) { formatted ->
                        Text(
                            text = formatted,
                            style = TextStyle(
                                fontSize = 40.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = if (activeSession == null) "Ready" else activeSession.phaseLabel(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = accentColor
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeSession != null) {
                    val cancelInteraction = remember { MutableInteractionSource() }
                    FilledTonalIconButton(
                        onClick = onCancel,
                        interactionSource = cancelInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .pressScale(cancelInteraction)
                    ) {
                        Icon(TaskMasterIcons.Close, contentDescription = "Cancel session")
                    }
                }

                val primaryInteraction = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = {
                        when (activeSession?.status) {
                            null -> onStart(
                                selectedMode,
                                if (selectedMode == TimeTrackingMode.POMODORO) selectedPhase else PomodoroPhase.FREE_TRACK,
                                if (selectedMode == TimeTrackingMode.POMODORO) TaskViewModel.phaseDefaultSeconds(selectedPhase) else null
                            )
                            TimeSessionStatus.RUNNING -> onPause()
                            TimeSessionStatus.PAUSED -> onResume()
                            else -> onStart(
                                selectedMode,
                                if (selectedMode == TimeTrackingMode.POMODORO) selectedPhase else PomodoroPhase.FREE_TRACK,
                                if (selectedMode == TimeTrackingMode.POMODORO) TaskViewModel.phaseDefaultSeconds(selectedPhase) else null
                            )
                        }
                    },
                    shape = CircleShape,
                    containerColor = accentColor,
                    contentColor = Color.White,
                    interactionSource = primaryInteraction,
                    modifier = Modifier
                        .size(64.dp)
                        .pressScale(primaryInteraction, pressedScale = 0.90f)
                ) {
                    Icon(
                        imageVector = if (activeSession?.status == TimeSessionStatus.RUNNING) {
                            TaskMasterIcons.Pause
                        } else {
                            TaskMasterIcons.PlayArrow
                        },
                        contentDescription = "Start or pause timer",
                        modifier = Modifier.size(30.dp)
                    )
                }

                if (activeSession != null) {
                    val finishInteraction = remember { MutableInteractionSource() }
                    FilledTonalIconButton(
                        onClick = onComplete,
                        interactionSource = finishInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .pressScale(finishInteraction)
                    ) {
                        Icon(TaskMasterIcons.Check, contentDescription = "Save session")
                    }
                }
            }
        }
    }
}

private fun TimeSession.phaseLabel(): String = when {
    mode == TimeTrackingMode.STOPWATCH -> "Time Tracker"
    phase == PomodoroPhase.FOCUS -> "Pomodoro Focus"
    phase == PomodoroPhase.SHORT_BREAK -> "Short Break"
    phase == PomodoroPhase.LONG_BREAK -> "Long Break"
    else -> "Focus"
}

private fun TimeSession.accentColor(): Color = when {
    mode == TimeTrackingMode.STOPWATCH -> Things3Blue
    phase == PomodoroPhase.FOCUS -> Things3PomodoroCoral
    else -> Things3AnytimeTeal
}
