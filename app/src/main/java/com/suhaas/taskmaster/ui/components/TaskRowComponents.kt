package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.ui.screens.formatCompactDuration
import com.suhaas.taskmaster.ui.screens.formatEpochDay
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.LocalAppPreferences
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

fun Priority.flagIcon(): ImageVector =
    if (this == Priority.NONE) TaskMasterIcons.FlagOutlined else TaskMasterIcons.Flag

@Composable
fun Priority.displayColor(): Color {
    if (LocalIsEInkTheme.current) {
        return when (this) {
            Priority.HIGH -> Color.Black
            Priority.MEDIUM -> Color(0xFF2B2B2B)
            Priority.LOW -> Color(0xFF555555)
            Priority.NONE -> MaterialTheme.colorScheme.secondary
        }
    }
    return when (this) {
        Priority.HIGH -> PriorityHighColor
        Priority.MEDIUM -> PriorityMediumColor
        Priority.LOW -> PriorityLowColor
        Priority.NONE -> MaterialTheme.colorScheme.secondary
    }
}

fun ScheduleBucket.displayLabel(): String = when (this) {
    ScheduleBucket.INBOX -> "Inbox"
    ScheduleBucket.TODAY -> "Today"
    ScheduleBucket.EVENING -> "This Evening"
    ScheduleBucket.SCHEDULED -> "Scheduled"
    ScheduleBucket.ANYTIME -> "No date"
    ScheduleBucket.SOMEDAY -> "Someday"
}

@Composable
fun ScheduleBucket.accentColor(): Color {
    if (LocalIsEInkTheme.current) {
        return MaterialTheme.colorScheme.primary
    }
    return when (this) {
        ScheduleBucket.INBOX -> Things3Blue
        ScheduleBucket.TODAY -> Things3TodayYellow
        ScheduleBucket.EVENING -> Things3EveningIndigo
        ScheduleBucket.SCHEDULED -> PriorityHighColor
        ScheduleBucket.ANYTIME -> Things3AnytimeTeal
        ScheduleBucket.SOMEDAY -> Things3SomedayAmber
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTaskRow(
    task: Task,
    showBelongsToBadge: Boolean = true,
    isDragging: Boolean = false,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    confirmBeforeDelete: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onTaskClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onSelectPriority: (Priority) -> Unit,
    onStartFocus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    val currentSelectionMode by rememberUpdatedState(selectionMode)
    val currentConfirmBeforeDelete by rememberUpdatedState(confirmBeforeDelete)
    val density = LocalDensity.current
    val positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold

    // Use non-saveable remember keyed on (task.id, task.updatedAt) instead of
    // rememberSwipeToDismissBoxState (which uses rememberSaveable) so restoring a deleted
    // task via Undo or Trash always starts Settled instead of stuck in EndToStart.
    val dismissState = remember(task.id, task.updatedAt, density) {
        var deleteDispatched = false
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            density = density,
            confirmValueChange = { value ->
                if (!currentSelectionMode && value == SwipeToDismissBoxValue.EndToStart) {
                    if (currentConfirmBeforeDelete) {
                        currentOnDelete()
                        false
                    } else {
                        if (!deleteDispatched) {
                            deleteDispatched = true
                            currentOnDelete()
                        }
                        true
                    }
                } else {
                    false
                }
            },
            positionalThreshold = positionalThreshold
        )
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = !selectionMode && !isDragging,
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                    Icon(
                        imageVector = TaskMasterIcons.Delete,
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
        val isEInk = LocalIsEInkTheme.current
        val rowInteraction = remember { MutableInteractionSource() }
        val isPressed by rowInteraction.collectIsPressedAsState()
        var isTapPushing by remember { mutableStateOf(false) }
        val pushScope = rememberCoroutineScope()
        val currentOnTaskClick by rememberUpdatedState(onTaskClick)

        val cardScale by animateFloatAsState(
            targetValue = if (!isDragging && (isPressed || isTapPushing)) 0.965f else 1f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 900f),
            label = "taskCardPushScale"
        )
        val cardColor by animateColorAsState(
            targetValue = when {
                isDragging -> MaterialTheme.colorScheme.surfaceContainerHigh
                selectionMode && isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                else -> MaterialTheme.colorScheme.surface
            },
            animationSpec = TaskMasterMotion.emphasizedTween(150),
            label = "dragCardColor"
        )
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = if (isDragging || isEInk || (selectionMode && isSelected)) 0.dp else 1.5.dp,
            border = when {
                isEInk && selectionMode && isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                isEInk -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                else -> null
            },
            modifier = Modifier.graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
        ) {
            TaskRowContent(
                task = task,
                showBelongsToBadge = showBelongsToBadge,
                selectionMode = selectionMode,
                isSelected = isSelected,
                onToggleSelect = onToggleSelect,
                rowInteraction = rowInteraction,
                onTaskClick = {
                    if (selectionMode) {
                        onToggleSelect()
                    } else if (!isTapPushing) {
                        pushScope.launch {
                            isTapPushing = true
                            delay(75L)
                            currentOnTaskClick()
                            delay(150L)
                            isTapPushing = false
                        }
                    }
                },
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
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    rowInteraction: MutableInteractionSource,
    onTaskClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onSelectPriority: (Priority) -> Unit,
    onStartFocus: () -> Unit
) {
    var showPriorityMenu by remember { mutableStateOf(false) }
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
        task.priority != Priority.NONE ||
            task.tags.isNotEmpty() ||
            task.notes.isNotBlank() ||
            task.scheduledDateEpochDay != null ||
            task.scheduledTimeMinutes != null ||
            task.endDateEpochDay != null ||
            task.endTimeMinutes != null ||
            task.deadlineEpochDay != null ||
            task.recurrenceRule.isRecurring ||
            task.subtasks.isNotEmpty() ||
            task.reminders.isNotEmpty() ||
            task.attachments.isNotEmpty() ||
            task.totalTrackedSeconds > 0 ||
            (showBelongsToBadge && (task.project != null || task.area != null))
    }

    val compactRows = LocalAppPreferences.current.compactTaskRows
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = rowInteraction, indication = ripple(), onClick = onTaskClick)
            .padding(vertical = if (compactRows) 6.dp else 10.dp, horizontal = 10.dp)
    ) {
        Box(modifier = Modifier.padding(top = 2.dp)) {
            if (selectionMode) {
                CircularCheckbox(
                    checked = isSelected,
                    onCheckedChange = onToggleSelect,
                    uncheckedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                )
            } else {
                val projectColor = task.project?.resolvedColor()
                CircularCheckbox(
                    checked = task.isCompleted,
                    onCheckedChange = onToggleComplete,
                    uncheckedBorderColor = projectColor ?: MaterialTheme.colorScheme.secondary,
                    checkedFillColor = projectColor
                )
            }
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
                    if (task.priority != Priority.NONE) {
                        Box {
                            PriorityPill(
                                priority = task.priority,
                                onClick = if (!selectionMode) {
                                    { showPriorityMenu = true }
                                } else {
                                    null
                                }
                            )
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
                    }
                    task.tags.forEach { tag ->
                        TagPill(name = tag.name)
                    }
                    if (showBelongsToBadge) {
                        val originProj = task.project
                        val originArea = task.area
                        val originLabel = originProj?.title ?: originArea?.title
                        if (originLabel != null) {
                            val originEmoji = originProj?.iconName ?: originArea?.iconName
                            val originColor = originProj?.resolvedColor() ?: originArea?.resolvedColor() ?: MaterialTheme.colorScheme.primary
                            val badgeText = if (!originEmoji.isNullOrBlank()) "$originEmoji $originLabel" else originLabel
                            MetadataBadge(
                                icon = if (!originEmoji.isNullOrBlank()) null else if (originProj != null) TaskMasterIcons.ViewAgenda else TaskMasterIcons.Folder,
                                text = badgeText,
                                tint = originColor
                            )
                        }
                    }
                    if (task.scheduledDateEpochDay != null || task.scheduledTimeMinutes != null ||
                        task.endDateEpochDay != null || task.endTimeMinutes != null
                    ) {
                        val combined = formatScheduleRangeSummary(
                            scheduleBucket = task.scheduleBucket,
                            startEpochDay = task.scheduledDateEpochDay,
                            startTimeMinutes = task.scheduledTimeMinutes,
                            endEpochDay = task.endDateEpochDay,
                            endTimeMinutes = task.endTimeMinutes,
                            fallbackBucketLabel = false
                        )
                        if (combined.isNotEmpty()) {
                            MetadataBadge(
                                icon = TaskMasterIcons.Schedule,
                                text = combined,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    if (task.deadlineEpochDay != null) {
                        val todayDay = LocalDate.now().toEpochDay()
                        val isOverdue = !isFinished && (
                            task.deadlineEpochDay < todayDay ||
                                (task.deadlineEpochDay == todayDay && task.deadlineTimeMinutes != null &&
                                    task.deadlineTimeMinutes < java.time.LocalTime.now().let { it.hour * 60 + it.minute })
                            )
                        val deadlineText = buildString {
                            append("Due ")
                            append(formatEpochDay(task.deadlineEpochDay))
                            task.deadlineTimeMinutes?.let { append(" · ${formatTimeMinutes(it)}") }
                        }
                        MetadataBadge(
                            icon = TaskMasterIcons.Event,
                            text = deadlineText,
                            tint = if (isOverdue) Things3DeadlineRed else MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.subtasks.isNotEmpty()) {
                        val done = task.subtasks.count { it.isCompleted }
                        MetadataBadge(
                            icon = TaskMasterIcons.Checklist,
                            text = "$done/${task.subtasks.size}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.recurrenceRule.isRecurring) {
                        MetadataBadge(
                            icon = TaskMasterIcons.Repeat,
                            text = "",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.notes.isNotBlank()) {
                        MetadataBadge(
                            icon = TaskMasterIcons.Notes,
                            text = "",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.reminders.any { it.isEnabled && !it.isTriggered }) {
                        MetadataBadge(
                            icon = TaskMasterIcons.NotificationsActive,
                            text = "",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (task.attachments.isNotEmpty()) {
                        MetadataBadge(
                            icon = TaskMasterIcons.AttachFile,
                            text = "${task.attachments.size}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (task.totalTrackedSeconds > 0) {
                        MetadataBadge(
                            icon = TaskMasterIcons.Timer,
                            text = formatCompactDuration(task.totalTrackedSeconds),
                            tint = Things3AnytimeTeal
                        )
                    }
                }
            }
        }
        if (!selectionMode && !isFinished) {
            AnimatedIconButton(
                onClick = onStartFocus,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = TaskMasterIcons.Schedule,
                    contentDescription = "Open focus timer",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun PriorityPill(
    priority: Priority,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (priority == Priority.NONE) return
    val isEInk = LocalIsEInkTheme.current
    val accent = priority.displayColor()
    val shortLabel = when (priority) {
        Priority.HIGH -> "High"
        Priority.MEDIUM -> "Med"
        Priority.LOW -> "Low"
        Priority.NONE -> return
    }

    Surface(
        color = if (isEInk) MaterialTheme.colorScheme.surface else accent.copy(alpha = 0.13f),
        shape = RoundedCornerShape(6.dp),
        border = if (isEInk) BorderStroke(1.dp, accent) else null,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun TagPill(
    name: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isEInk = LocalIsEInkTheme.current
    Surface(
        color = if (isEInk) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        shape = RoundedCornerShape(6.dp),
        border = if (isEInk) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(
            text = "#$name",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun MetadataBadge(
    icon: ImageVector?,
    text: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
        }
        if (text.isNotEmpty()) {
            if (icon != null) Spacer(Modifier.width(3.dp))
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
fun TaskMasterDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isEInk = LocalIsEInkTheme.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = when {
        isEInk -> MaterialTheme.colorScheme.surface
        isDark -> Color(0xFF232730)
        else -> Color.White
    }
    val borderStroke = when {
        isEInk -> BorderStroke(1.25.dp, MaterialTheme.colorScheme.outline)
        isDark -> BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f))
        else -> BorderStroke(0.75.dp, Color(0xFF0F172A).copy(alpha = 0.06f))
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        shape = RoundedCornerShape(20.dp),
        containerColor = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = if (isEInk) 0.dp else 10.dp,
        border = borderStroke,
        modifier = modifier.widthIn(min = 196.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            content = content
        )
    }
}

@Composable
fun TaskMasterMenuItem(
    text: String,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .pressScale(interactionSource, pressedScale = 0.97f)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingContent != null) {
            Spacer(Modifier.width(10.dp))
            trailingContent()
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
    TaskMasterDropdownMenu(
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
    TaskMasterDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        TaskMasterMenuItem(
            text = "All priorities",
            trailingContent = { AnimatedSelectedCheckIcon(isSelected = selectedPriority == null) },
            onClick = { onSelectPriority(null) }
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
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
        TaskMasterMenuItem(
            text = priority.label,
            icon = priority.flagIcon(),
            iconTint = priority.displayColor(),
            trailingContent = { AnimatedSelectedCheckIcon(isSelected = priority == selectedPriority) },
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
            imageVector = TaskMasterIcons.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDatePickerDialog(
    initialSelectedEpochDay: Long?,
    confirmLabel: String = "OK",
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
                Text(confirmLabel)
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
