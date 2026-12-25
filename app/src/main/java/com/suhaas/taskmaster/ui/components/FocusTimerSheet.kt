package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.domain.model.FocusTimerStyle
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.ui.screens.DailyFocusStats
import com.suhaas.taskmaster.ui.screens.PomodoroCompletionPrompt
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import com.suhaas.taskmaster.ui.screens.formatCompactDuration
import com.suhaas.taskmaster.ui.screens.formatDurationTimer
import com.suhaas.taskmaster.ui.theme.GoogleSansFontFamily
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
    suggestedMinutes: Int? = null,
    completionPrompt: PomodoroCompletionPrompt? = null,
    onDismissCompletionPrompt: () -> Unit = {},
    onCustomMinutesChange: (Int) -> Unit = {},
    onTimerStyleChange: (FocusTimerStyle) -> Unit = {},
    onStart: (TimeTrackingMode, PomodoroPhase, Int?) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val appPrefs = LocalAppPreferences.current
    val defaultFocusSeconds = appPrefs.defaultPomodoroMinutes * 60
    val clampedSuggested = suggestedMinutes?.coerceIn(1, 180)

    var selectedMode by remember(activeSession?.mode) {
        mutableStateOf(activeSession?.mode ?: TimeTrackingMode.POMODORO)
    }
    var selectedPhase by remember(activeSession?.phase, clampedSuggested) {
        val initialPhase = when {
            activeSession != null -> activeSession.phase
            clampedSuggested == 5 -> PomodoroPhase.SHORT_BREAK
            clampedSuggested == 15 && appPrefs.defaultPomodoroMinutes != 15 -> PomodoroPhase.LONG_BREAK
            else -> PomodoroPhase.FOCUS
        }
        mutableStateOf(initialPhase)
    }
    var customMinutes by remember(appPrefs.lastCustomPomodoroMinutes, clampedSuggested) {
        val initialCustom = if (activeSession == null && clampedSuggested != null) {
            clampedSuggested
        } else {
            appPrefs.lastCustomPomodoroMinutes.coerceIn(1, 180)
        }
        mutableIntStateOf(initialCustom)
    }
    var isCustomSelected by remember(
        activeSession?.id,
        activeSession?.targetDurationSeconds,
        defaultFocusSeconds,
        clampedSuggested
    ) {
        val activeCustom = activeSession != null &&
            activeSession.mode == TimeTrackingMode.POMODORO &&
            activeSession.phase == PomodoroPhase.FOCUS &&
            activeSession.targetDurationSeconds != null &&
            activeSession.targetDurationSeconds != defaultFocusSeconds
        val suggestedNeedsCustom = activeSession == null &&
            clampedSuggested != null &&
            clampedSuggested != appPrefs.defaultPomodoroMinutes &&
            clampedSuggested != 5 &&
            clampedSuggested != 15
        mutableStateOf(activeCustom || suggestedNeedsCustom)
    }
    var showCustomInputDialog by remember { mutableStateOf(false) }

    fun updateCustomMinutes(next: Int) {
        val clamped = next.coerceIn(1, 180)
        customMinutes = clamped
        onCustomMinutesChange(clamped)
    }

    val targetSeconds = activeSession?.targetDurationSeconds
        ?: if (selectedMode == TimeTrackingMode.POMODORO) {
            when {
                isCustomSelected -> customMinutes * 60
                selectedPhase == PomodoroPhase.FOCUS -> defaultFocusSeconds
                else -> TaskViewModel.phaseDefaultSeconds(selectedPhase)
            }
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
            val isFlipStyle = appPrefs.focusTimerStyle == FocusTimerStyle.FLIP_CLOCK
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                Surface(
                    color = accentColor.copy(alpha = 0.13f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            val nextStyle = if (isFlipStyle) {
                                FocusTimerStyle.RING
                            } else {
                                FocusTimerStyle.FLIP_CLOCK
                            }
                            onTimerStyleChange(nextStyle)
                        }
                ) {
                    Text(
                        text = if (isFlipStyle) "Ring" else "Flip",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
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
                                    isCustomSelected = false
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
                val orderedPresets = remember(appPrefs.defaultPomodoroMinutes) {
                    orderedPomodoroPresets(appPrefs.defaultPomodoroMinutes)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        orderedPresets.forEach { preset ->
                            FilterChip(
                                selected = !isCustomSelected && selectedPhase == preset.phase,
                                onClick = {
                                    isCustomSelected = false
                                    selectedPhase = preset.phase
                                    if (activeSession != null) {
                                        onStart(
                                            TimeTrackingMode.POMODORO,
                                            preset.phase,
                                            preset.durationSeconds
                                        )
                                    }
                                },
                                label = { Text(preset.label) }
                            )
                        }
                        FilterChip(
                            selected = isCustomSelected,
                            onClick = {
                                isCustomSelected = true
                                selectedPhase = PomodoroPhase.FOCUS
                                if (activeSession != null) {
                                    onStart(
                                        TimeTrackingMode.POMODORO,
                                        PomodoroPhase.FOCUS,
                                        customMinutes * 60
                                    )
                                }
                            },
                            label = {
                                Text(if (isCustomSelected) "Custom ${customMinutes}m" else "Custom")
                            }
                        )
                    }

                    AnimatedVisibility(visible = isCustomSelected && activeSession == null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(top = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                CustomStepButton("-5") { updateCustomMinutes(customMinutes - 5) }
                                CustomStepButton("-1") { updateCustomMinutes(customMinutes - 1) }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        Things3PomodoroCoral.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showCustomInputDialog = true }
                                ) {
                                    Text(
                                        text = "$customMinutes min",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Things3PomodoroCoral,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                CustomStepButton("+1") { updateCustomMinutes(customMinutes + 1) }
                                CustomStepButton("+5") { updateCustomMinutes(customMinutes + 5) }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = activeSession == null && completionPrompt != null) {
                if (completionPrompt != null) {
                    val isBreakNext = completionPrompt.suggestsBreak
                    val promptAccent = if (isBreakNext) Things3AnytimeTeal else Things3PomodoroCoral
                    val promptMessage = if (isBreakNext) {
                        "Focus session complete!"
                    } else {
                        "Break finished — ready to focus?"
                    }
                    val actionLabel = if (isBreakNext) {
                        "Start 5m Break"
                    } else {
                        "Back to Focus"
                    }
                    Surface(
                        color = promptAccent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, promptAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = promptMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (isBreakNext) {
                                        isCustomSelected = false
                                        selectedMode = TimeTrackingMode.POMODORO
                                        selectedPhase = PomodoroPhase.SHORT_BREAK
                                        onStart(
                                            TimeTrackingMode.POMODORO,
                                            PomodoroPhase.SHORT_BREAK,
                                            5 * 60
                                        )
                                    } else {
                                        isCustomSelected = false
                                        selectedMode = TimeTrackingMode.POMODORO
                                        selectedPhase = PomodoroPhase.FOCUS
                                        onStart(
                                            TimeTrackingMode.POMODORO,
                                            PomodoroPhase.FOCUS,
                                            defaultFocusSeconds
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = promptAccent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = onDismissCompletionPrompt,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = TaskMasterIcons.Close,
                                    contentDescription = "Dismiss prompt",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            val formattedTime = formatDurationTimer(displaySeconds)
            val statusText = when {
                activeSession != null -> activeSession.phaseLabel()
                selectedMode == TimeTrackingMode.POMODORO -> "Ready · tap to edit"
                else -> "Ready"
            }
            val canTapToEdit = activeSession == null && selectedMode == TimeTrackingMode.POMODORO

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                AnimatedContent(
                    targetState = appPrefs.focusTimerStyle,
                    transitionSpec = {
                        val toFlip = targetState == FocusTimerStyle.FLIP_CLOCK
                        val enter = slideInHorizontally(
                            animationSpec = TaskMasterMotion.emphasizedTween(300)
                        ) { fullWidth -> if (toFlip) fullWidth / 3 else -fullWidth / 3 } +
                            fadeIn(TaskMasterMotion.emphasizedTween(240)) +
                            scaleIn(
                                initialScale = 0.93f,
                                animationSpec = TaskMasterMotion.emphasizedTween(300)
                            )
                        val exit = slideOutHorizontally(
                            animationSpec = TaskMasterMotion.emphasizedTween(240)
                        ) { fullWidth -> if (toFlip) -fullWidth / 3 else fullWidth / 3 } +
                            fadeOut(TaskMasterMotion.emphasizedTween(190)) +
                            scaleOut(
                                targetScale = 0.93f,
                                animationSpec = TaskMasterMotion.emphasizedTween(240)
                            )
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    contentAlignment = Alignment.Center,
                    label = "timerDisplayStyle"
                ) { style ->
                    when (style) {
                        FocusTimerStyle.FLIP_CLOCK -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(enabled = canTapToEdit) {
                                        isCustomSelected = true
                                        selectedPhase = PomodoroPhase.FOCUS
                                        showCustomInputDialog = true
                                    }
                                    .padding(horizontal = 8.dp)
                            ) {
                                FlipClockDisplay(
                                    formattedTime = formattedTime,
                                    progress = animatedProgress,
                                    accentColor = accentColor,
                                    statusLabel = statusText
                                )
                            }
                        }

                        FocusTimerStyle.RING -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(210.dp)
                            ) {
                                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 10.dp.toPx()
                                    val inset = strokeWidth / 2f
                                    val arcSize = Size(
                                        width = (size.width - strokeWidth).coerceAtLeast(0f),
                                        height = (size.height - strokeWidth).coerceAtLeast(0f)
                                    )
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = accentColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = canTapToEdit) {
                                            isCustomSelected = true
                                            selectedPhase = PomodoroPhase.FOCUS
                                            showCustomInputDialog = true
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = formattedTime,
                                        style = TextStyle(
                                            fontFamily = GoogleSansFontFamily,
                                            fontSize = 40.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = accentColor
                                    )
                                }
                            }
                        }
                    }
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
                val startTargetSeconds = if (selectedMode == TimeTrackingMode.POMODORO) {
                    when {
                        isCustomSelected -> customMinutes * 60
                        selectedPhase == PomodoroPhase.FOCUS -> defaultFocusSeconds
                        else -> TaskViewModel.phaseDefaultSeconds(selectedPhase)
                    }
                } else {
                    null
                }
                FloatingActionButton(
                    onClick = {
                        when (activeSession?.status) {
                            null -> onStart(
                                selectedMode,
                                if (selectedMode == TimeTrackingMode.POMODORO) selectedPhase else PomodoroPhase.FREE_TRACK,
                                startTargetSeconds
                            )
                            TimeSessionStatus.RUNNING -> onPause()
                            TimeSessionStatus.PAUSED -> onResume()
                            else -> onStart(
                                selectedMode,
                                if (selectedMode == TimeTrackingMode.POMODORO) selectedPhase else PomodoroPhase.FREE_TRACK,
                                startTargetSeconds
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

    if (showCustomInputDialog) {
        var inputText by remember(customMinutes) { mutableStateOf(customMinutes.toString()) }
        val parsed = inputText.toIntOrNull()
        val isValid = parsed != null && parsed in 1..180
        AlertDialog(
            onDismissRequest = { showCustomInputDialog = false },
            title = { Text("Custom Duration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter focus length in minutes (1–180).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            inputText = digits
                        },
                        singleLine = true,
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = inputText.isNotEmpty() && !isValid
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValid,
                    onClick = {
                        if (parsed != null) {
                            updateCustomMinutes(parsed)
                            isCustomSelected = true
                            selectedPhase = PomodoroPhase.FOCUS
                        }
                        showCustomInputDialog = false
                    }
                ) {
                    Text("Set", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomInputDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CustomStepButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}

internal data class PomodoroPresetOption(
    val phase: PomodoroPhase,
    val durationMinutes: Int,
    val label: String
) {
    val durationSeconds: Int get() = durationMinutes * 60
}

internal fun orderedPomodoroPresets(defaultFocusMinutes: Int): List<PomodoroPresetOption> {
    val focusMinutes = defaultFocusMinutes.coerceIn(5, 120)
    return listOf(
        PomodoroPresetOption(PomodoroPhase.SHORT_BREAK, 5, "5m"),
        PomodoroPresetOption(PomodoroPhase.LONG_BREAK, 15, "15m"),
        PomodoroPresetOption(PomodoroPhase.FOCUS, focusMinutes, "${focusMinutes}m")
    ).sortedWith(
        compareBy<PomodoroPresetOption> { it.durationMinutes }
            .thenBy {
                when (it.phase) {
                    PomodoroPhase.SHORT_BREAK -> 0
                    PomodoroPhase.LONG_BREAK -> 1
                    PomodoroPhase.FOCUS -> 2
                    PomodoroPhase.FREE_TRACK -> 3
                }
            }
    )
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
