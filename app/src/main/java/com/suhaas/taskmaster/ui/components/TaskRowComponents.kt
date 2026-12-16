package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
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
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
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
    if (this == Priority.NONE) Icons.Outlined.Flag else Icons.Default.Flag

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
                        imageVector = Icons.Default.Delete,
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
                                icon = Icons.Default.Folder,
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
                            icon = Icons.Default.Schedule,
                            text = combined,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.deadlineEpochDay != null) {
                        val isOverdue = !isFinished && task.deadlineEpochDay < LocalDate.now().toEpochDay()
                        MetadataBadge(
                            icon = Icons.Default.Event,
                            text = "Due ${formatEpochDay(task.deadlineEpochDay)}",
                            tint = if (isOverdue) Things3DeadlineRed else MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.subtasks.isNotEmpty()) {
                        val done = task.subtasks.count { it.isCompleted }
                        MetadataBadge(
                            icon = Icons.Default.Checklist,
                            text = "$done/${task.subtasks.size}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.recurrenceRule.isRecurring) {
                        MetadataBadge(
                            icon = Icons.Default.Repeat,
                            text = "",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.notes.isNotBlank()) {
                        MetadataBadge(
                            icon = Icons.AutoMirrored.Filled.Notes,
                            text = "",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.reminders.any { it.isEnabled && !it.isTriggered }) {
                        MetadataBadge(
                            icon = Icons.Default.NotificationsActive,
                            text = "",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (task.attachments.isNotEmpty()) {
                        MetadataBadge(
                            icon = Icons.Default.AttachFile,
                            text = "${task.attachments.size}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.totalTrackedSeconds > 0) {
                        MetadataBadge(
                            icon = Icons.Default.Timer,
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
                    imageVector = Icons.Default.PlayArrow,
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
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTaskDialog(
    initialPriority: Priority = Priority.NONE,
    initialBucket: ScheduleBucket = ScheduleBucket.INBOX,
    initialAreaId: Long? = null,
    initialProjectId: Long? = null,
    areas: List<Area> = emptyList(),
    projects: List<Project> = emptyList(),
    onDismiss: () -> Unit,
    onAddTask: (
        title: String,
        notes: String,
        scheduledEpochDay: Long?,
        priority: Priority,
        bucket: ScheduleBucket,
        areaId: Long?,
        projectId: Long?
    ) -> Unit
) {
    var newTaskText by remember { mutableStateOf("") }
    var newTaskNotes by remember { mutableStateOf("") }
    var newTaskEpochDay by remember { mutableStateOf<Long?>(null) }
    var newTaskPriority by remember { mutableStateOf(initialPriority) }
    var newTaskBucket by remember { mutableStateOf(initialBucket) }
    var selectedAreaId by remember { mutableStateOf(initialAreaId) }
    var selectedProjectId by remember { mutableStateOf(initialProjectId) }
    var showDatePickerInDialog by remember { mutableStateOf(false) }
    var showDestinationMenu by remember { mutableStateOf(false) }

    val dialogScale = remember { Animatable(0.92f) }
    val dialogAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        dialogScale.animateTo(1f, animationSpec = TaskMasterMotion.BouncySpringFloat)
    }
    LaunchedEffect(Unit) {
        dialogAlpha.animateTo(1f, animationSpec = TaskMasterMotion.emphasizedTween(200))
    }

    val addInteraction = remember { MutableInteractionSource() }
    val cancelInteraction = remember { MutableInteractionSource() }
    val canAdd = newTaskText.isNotBlank()
    val addScale by animateFloatAsState(
        targetValue = if (canAdd) 1f else 0.94f,
        animationSpec = TaskMasterMotion.SnappySpringFloat,
        label = "dialogAddScale"
    )

    val destinationLabel = remember(selectedProjectId, selectedAreaId, projects, areas) {
        val projectTitle = projects.find { it.id == selectedProjectId }?.title
        val areaTitle = areas.find { it.id == selectedAreaId }?.title
        projectTitle ?: areaTitle ?: "No Area / Project"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.graphicsLayer {
            scaleX = dialogScale.value
            scaleY = dialogScale.value
            alpha = dialogAlpha.value
        },
        title = { Text("New To-Do") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = newTaskText,
                    onValueChange = { newTaskText = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newTaskNotes,
                    onValueChange = { newTaskNotes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "When",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ScheduleBucket.INBOX,
                        ScheduleBucket.TODAY,
                        ScheduleBucket.EVENING,
                        ScheduleBucket.ANYTIME,
                        ScheduleBucket.SOMEDAY
                    ).forEach { bucket ->
                        FilterChip(
                            selected = newTaskEpochDay == null && newTaskBucket == bucket,
                            onClick = {
                                newTaskBucket = bucket
                                newTaskEpochDay = null
                            },
                            label = { Text(bucket.displayLabel()) }
                        )
                    }
                    FilterChip(
                        selected = newTaskEpochDay != null,
                        onClick = { showDatePickerInDialog = true },
                        label = {
                            Text(if (newTaskEpochDay != null) formatEpochDay(newTaskEpochDay!!) else "Pick date")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Priority.entries.forEach { priority ->
                        val selected = newTaskPriority == priority
                        val chipInteraction = remember { MutableInteractionSource() }
                        val chipScale by animateFloatAsState(
                            targetValue = if (selected) 1.04f else 1f,
                            animationSpec = TaskMasterMotion.BouncySpringFloat,
                            label = "chipScale"
                        )
                        val chipColor by animateColorAsState(
                            targetValue = priority.displayColor(),
                            animationSpec = TaskMasterMotion.emphasizedTween(160),
                            label = "chipColor"
                        )
                        FilterChip(
                            selected = selected,
                            onClick = { newTaskPriority = priority },
                            interactionSource = chipInteraction,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = chipScale
                                    scaleY = chipScale
                                }
                                .pressScale(chipInteraction, pressedScale = 0.93f),
                            label = { Text(priority.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = priority.flagIcon(),
                                    contentDescription = null,
                                    tint = chipColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
                if (areas.isNotEmpty() || projects.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedButton(
                            onClick = { showDestinationMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(destinationLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(
                            expanded = showDestinationMenu,
                            onDismissRequest = { showDestinationMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("No Area / Project") },
                                onClick = {
                                    selectedAreaId = null
                                    selectedProjectId = null
                                    showDestinationMenu = false
                                }
                            )
                            if (projects.isNotEmpty()) {
                                HorizontalDivider()
                                projects.forEach { project ->
                                    DropdownMenuItem(
                                        text = { Text("Project: ${project.title}") },
                                        onClick = {
                                            selectedProjectId = project.id
                                            selectedAreaId = project.areaId
                                            showDestinationMenu = false
                                        }
                                    )
                                }
                            }
                            if (areas.isNotEmpty()) {
                                HorizontalDivider()
                                areas.forEach { area ->
                                    DropdownMenuItem(
                                        text = { Text("Area: ${area.title}") },
                                        onClick = {
                                            selectedAreaId = area.id
                                            selectedProjectId = null
                                            showDestinationMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAddTask(
                        newTaskText,
                        newTaskNotes,
                        newTaskEpochDay,
                        newTaskPriority,
                        newTaskBucket,
                        selectedAreaId,
                        selectedProjectId
                    )
                },
                enabled = canAdd,
                interactionSource = addInteraction,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = addScale
                        scaleY = addScale
                    }
                    .pressScale(addInteraction)
            ) {
                Text("Add")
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
    )

    if (showDatePickerInDialog) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = newTaskEpochDay,
            onDismiss = { showDatePickerInDialog = false },
            onConfirm = { pickedDay ->
                newTaskEpochDay = pickedDay
                if (pickedDay != null) {
                    val today = LocalDate.now().toEpochDay()
                    newTaskBucket = if (pickedDay <= today) ScheduleBucket.TODAY else ScheduleBucket.SCHEDULED
                }
                showDatePickerInDialog = false
            }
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
