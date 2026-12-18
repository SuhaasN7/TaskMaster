package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.ui.screens.formatCompactDuration
import com.suhaas.taskmaster.ui.screens.formatEpochDay
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.PriorityLowColor
import com.suhaas.taskmaster.ui.theme.PriorityMediumColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3DeadlineRed
import com.suhaas.taskmaster.ui.theme.Things3EveningIndigo
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import java.time.LocalDate

fun Priority.flagIcon(): ImageVector =
    if (this == Priority.NONE) Icons.Outlined.Flag else Icons.Rounded.Flag

@Composable
fun Priority.displayColor(): Color = when (this) {
    Priority.HIGH -> PriorityHighColor
    Priority.MEDIUM -> PriorityMediumColor
    Priority.LOW -> PriorityLowColor
    Priority.NONE -> MaterialTheme.colorScheme.secondary
}

fun ScheduleBucket.displayLabel(): String = when (this) {
    ScheduleBucket.INBOX -> "Inbox"
    ScheduleBucket.TODAY -> "Today"
    ScheduleBucket.EVENING -> "This Evening"
    ScheduleBucket.SCHEDULED -> "Scheduled"
    ScheduleBucket.ANYTIME -> "Anytime"
    ScheduleBucket.SOMEDAY -> "Someday"
}

@Composable
fun ScheduleBucket.accentColor(): Color = when (this) {
    ScheduleBucket.INBOX -> Things3Blue
    ScheduleBucket.TODAY -> Things3TodayYellow
    ScheduleBucket.EVENING -> Things3EveningIndigo
    ScheduleBucket.SCHEDULED -> PriorityHighColor
    ScheduleBucket.ANYTIME -> Things3AnytimeTeal
    ScheduleBucket.SOMEDAY -> Things3SomedayAmber
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTaskRow(
    task: Task,
    showBelongsToBadge: Boolean = true,
    onTaskClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onSelectPriority: (Priority) -> Unit,
    onStartFocus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                currentOnDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        modifier = modifier,
        backgroundContent = {
            val isTriggered = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bgColor by animateColorAsState(
                targetValue = if (isTriggered)
                    PriorityHighColor.copy(alpha = 0.16f)
                else
                    Color.Transparent,
                animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast),
                label = "swipeBgColor"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (isTriggered) 1.22f else 0.85f,
                animationSpec = TaskMasterMotion.BouncySpringFloat,
                label = "swipeIconScale"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = PriorityHighColor,
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                    )
                }
            }
        }
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp)
        ) {
            TaskRowContent(
                task = task,
                showBelongsToBadge = showBelongsToBadge,
                onTaskClick = onTaskClick,
                onToggleComplete = onToggleComplete,
                onSelectPriority = onSelectPriority,
                onStartFocus = onStartFocus
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskRowContent(
    task: Task,
    showBelongsToBadge: Boolean,
    onTaskClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onSelectPriority: (Priority) -> Unit,
    onStartFocus: () -> Unit
) {
    var showPriorityMenu by remember { mutableStateOf(false) }
    val rowInteraction = remember { MutableInteractionSource() }
    val isFinished = task.status != TaskStatus.OPEN

    val priorityTint by animateColorAsState(
        targetValue = if (isFinished) MaterialTheme.colorScheme.secondary else task.priority.displayColor(),
        animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast),
        label = "rowPriorityTint"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isFinished) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
        animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationMedium),
        label = "rowTitleColor"
    )
    val rowAlpha by animateFloatAsState(
        targetValue = if (isFinished) 0.58f else 1f,
        animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationMedium),
        label = "rowAlpha"
    )
    val titlePopScale = rememberChangePopScale(
        triggerKey = task.status,
        peakScale = if (isFinished) 0.985f else 1.015f
    )
    val flagPopScale = rememberChangePopScale(triggerKey = task.priority, peakScale = 1.28f)

    val hasMetadata = remember(task, showBelongsToBadge) {
        task.notes.isNotBlank() ||
            task.scheduledDateEpochDay != null ||
            task.scheduledTimeMinutes != null ||
            task.deadlineEpochDay != null ||
            task.recurrenceRule.isRecurring ||
            task.subtasks.isNotEmpty() ||
            task.reminders.isNotEmpty() ||
            task.attachments.isNotEmpty() ||
            task.totalTrackedSeconds > 0 ||
            (showBelongsToBadge && (task.project != null || task.area != null))
    }

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .pressScale(rowInteraction, pressedScale = 0.985f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = rowInteraction, indication = ripple(), onClick = onTaskClick)
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Box(modifier = Modifier.padding(top = 2.dp)) {
            CircularCheckbox(
                checked = task.isCompleted,
                onCheckedChange = onToggleComplete,
                uncheckedBorderColor = priorityTint
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    scaleX = titlePopScale
                    scaleY = titlePopScale
                }
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (isFinished) TextDecoration.LineThrough else TextDecoration.None,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedVisibility(
                visible = hasMetadata,
                enter = expandVertically(TaskMasterMotion.emphasizedTween(180)) + fadeIn(),
                exit = shrinkVertically(TaskMasterMotion.emphasizedTween(140)) + fadeOut()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    if (showBelongsToBadge) {
                        val originLabel = task.project?.title ?: task.area?.title
                        if (originLabel != null) {
                            MetadataBadge(
                                icon = Icons.Rounded.Folder,
                                text = originLabel,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (task.scheduledDateEpochDay != null || task.scheduledTimeMinutes != null) {
                        val dateText = task.scheduledDateEpochDay?.let { formatEpochDay(it) }.orEmpty()
                        val timeText = task.scheduledTimeMinutes?.let { formatTimeMinutes(it) }.orEmpty()
                        val combined = listOf(dateText, timeText).filter { it.isNotEmpty() }.joinToString(" · ")
                        MetadataBadge(
                            icon = Icons.Rounded.Schedule,
                            text = combined,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.deadlineEpochDay != null) {
                        val isOverdue = !isFinished && task.deadlineEpochDay < LocalDate.now().toEpochDay()
                        MetadataBadge(
                            icon = Icons.Rounded.Event,
                            text = "Due ${formatEpochDay(task.deadlineEpochDay)}",
                            tint = if (isOverdue) Things3DeadlineRed else MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.subtasks.isNotEmpty()) {
                        val done = task.subtasks.count { it.isCompleted }
                        MetadataBadge(
                            icon = Icons.Rounded.Checklist,
                            text = "$done/${task.subtasks.size}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.recurrenceRule.isRecurring) {
                        MetadataBadge(
                            icon = Icons.Rounded.Repeat,
                            text = "",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.notes.isNotBlank()) {
                        MetadataBadge(
                            icon = Icons.AutoMirrored.Rounded.Notes,
                            text = "",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.reminders.any { it.isEnabled && !it.isTriggered }) {
                        MetadataBadge(
                            icon = Icons.Rounded.NotificationsActive,
                            text = "",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (task.attachments.isNotEmpty()) {
                        MetadataBadge(
                            icon = Icons.Rounded.AttachFile,
                            text = "${task.attachments.size}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.totalTrackedSeconds > 0) {
                        MetadataBadge(
                            icon = Icons.Rounded.Timer,
                            text = formatCompactDuration(task.totalTrackedSeconds),
                            tint = Things3AnytimeTeal
                        )
                    }
                }
            }
        }
        Box {
            AnimatedIconButton(
                onClick = { showPriorityMenu = true },
                modifier = Modifier.size(36.dp)
            ) {
                AnimatedContent(
                    targetState = task.priority,
                    transitionSpec = {
                        (scaleIn(TaskMasterMotion.BouncySpringFloat) + fadeIn(TaskMasterMotion.emphasizedTween(150)))
                            .togetherWith(scaleOut() + fadeOut(TaskMasterMotion.emphasizedTween(100)))
                    },
                    label = "rowPriorityIcon"
                ) { targetPriority ->
                    Icon(
                        imageVector = targetPriority.flagIcon(),
                        contentDescription = "Set priority: ${targetPriority.label}",
                        tint = priorityTint,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                scaleX = flagPopScale
                                scaleY = flagPopScale
                            }
                    )
                }
            }
            PriorityMenu(
                expanded = showPriorityMenu,
                selectedPriority = task.priority,
                onSelectPriority = { priority ->
                    onSelectPriority(priority)
                    showPriorityMenu = false
                },
                onDismiss = { showPriorityMenu = false }
            )
        }
        if (!isFinished) {
            AnimatedIconButton(
                onClick = onStartFocus,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Start focus timer",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MetadataBadge(
    icon: ImageVector,
    text: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        if (text.isNotEmpty()) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PriorityMenu(
    expanded: Boolean,
    selectedPriority: Priority,
    onSelectPriority: (Priority) -> Unit,
    onDismiss: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        PriorityMenuItems(
            selectedPriority = selectedPriority,
            onSelectPriority = onSelectPriority
        )
    }
}

@Composable
fun PriorityFilterMenu(
    expanded: Boolean,
    selectedPriority: Priority?,
    onSelectPriority: (Priority?) -> Unit,
    onDismiss: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("All priorities") },
            trailingIcon = { AnimatedSelectedCheckIcon(isSelected = selectedPriority == null) },
            onClick = { onSelectPriority(null) }
        )
        HorizontalDivider()
        PriorityMenuItems(
            selectedPriority = selectedPriority,
            onSelectPriority = onSelectPriority
        )
    }
}

@Composable
private fun PriorityMenuItems(
    selectedPriority: Priority?,
    onSelectPriority: (Priority) -> Unit
) {
    Priority.entries.reversed().forEach { priority ->
        DropdownMenuItem(
            text = { Text(priority.label) },
            leadingIcon = {
                Icon(
                    imageVector = priority.flagIcon(),
                    contentDescription = null,
                    tint = priority.displayColor()
                )
            },
            trailingIcon = { AnimatedSelectedCheckIcon(isSelected = priority == selectedPriority) },
            onClick = { onSelectPriority(priority) }
        )
    }
}

@Composable
fun AnimatedSelectedCheckIcon(isSelected: Boolean) {
    AnimatedVisibility(
        visible = isSelected,
        enter = scaleIn(TaskMasterMotion.BouncySpringFloat) + fadeIn(TaskMasterMotion.emphasizedTween(150)),
        exit = scaleOut() + fadeOut(TaskMasterMotion.emphasizedTween(100))
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDatePickerDialog(
    initialSelectedEpochDay: Long?,
    onDismiss: () -> Unit,
    onConfirm: (Long?) -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialSelectedEpochDay?.let { Task.epochDayToUtcMillis(it) }
    )
    val okInteraction = remember { MutableInteractionSource() }
    val cancelInteraction = remember { MutableInteractionSource() }

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(datePickerState.selectedDateMillis?.let { Task.utcMillisToEpochDay(it) })
                },
                interactionSource = okInteraction,
                modifier = Modifier.pressScale(okInteraction)
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                interactionSource = cancelInteraction,
                modifier = Modifier.pressScale(cancelInteraction)
            ) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
