package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.timeline.DayTimelineSnapshot
import com.suhaas.taskmaster.domain.timeline.TimelineBlock
import com.suhaas.taskmaster.domain.timeline.TimelineEntry
import com.suhaas.taskmaster.domain.timeline.TimelineGap
import com.suhaas.taskmaster.domain.timeline.TodayTimelineEngine
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.GoogleSansFontFamily
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timelineDateHeaderFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayTimelineContent(
    snapshot: DayTimelineSnapshot,
    todayEpochDay: Long,
    overdueCount: Int,
    onOpenOverdueReview: () -> Unit,
    onSelectEpochDay: (Long) -> Unit,
    onTaskClick: (Task) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onSetPriority: (Task, Priority) -> Unit,
    onOpenFocusTimerForBlock: (Task, Int?) -> Unit,
    onPlanInGap: (startMinutes: Int, endMinutes: Int) -> Unit,
    onQuickAddForDay: () -> Unit,
    onScheduleUntimedTask: (Task, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isToday = snapshot.epochDay == todayEpochDay
    val isTomorrow = snapshot.epochDay == todayEpochDay + 1L
    val isYesterday = snapshot.epochDay == todayEpochDay - 1L

    var unscheduledExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var schedulingTask by remember { mutableStateOf<Task?>(null) }

    val dateObj = remember(snapshot.epochDay) { LocalDate.ofEpochDay(snapshot.epochDay) }
    val dateLabel = remember(snapshot.epochDay, todayEpochDay) {
        val formatted = dateObj.format(timelineDateHeaderFormatter)
        when {
            isToday -> "Today · $formatted"
            isTomorrow -> "Tomorrow · $formatted"
            isYesterday -> "Yesterday · $formatted"
            else -> formatted
        }
    }

    val loadSummary = remember(snapshot.totalPlannedMinutes, snapshot.unscheduledTasks.size) {
        buildList {
            if (snapshot.totalPlannedMinutes > 0) {
                add("${TodayTimelineEngine.formatDurationShort(snapshot.totalPlannedMinutes)} planned")
            }
            val openUntimed = snapshot.unscheduledTasks.count { !it.isCompleted }
            if (openUntimed > 0) {
                add("$openUntimed untimed")
            }
        }.joinToString(" · ")
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // 1. Compact Day Switcher + Load pill
        item(key = "timeline_day_bar") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onSelectEpochDay(snapshot.epochDay - 1L) }
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.ChevronLeft,
                                contentDescription = "Previous day",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onSelectEpochDay(snapshot.epochDay + 1L) }
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.ChevronLeft,
                                contentDescription = "Next day",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer { rotationZ = 180f }
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                if (!isToday) {
                    Surface(
                        color = Things3Blue.copy(alpha = 0.13f),
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectEpochDay(todayEpochDay) }
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Things3Blue,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                } else if (loadSummary.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = loadSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // 2. Quiet Overdue Review Banner (only visible on Today when overdue tasks exist)
        if (isToday && overdueCount > 0) {
            item(key = "timeline_overdue_banner") {
                OverdueReviewBanner(
                    overdueCount = overdueCount,
                    onClick = onOpenOverdueReview
                )
            }
        }

        // 3. Collapsible Unscheduled Tray (untimed tasks for this day)
        if (snapshot.unscheduledTasks.isNotEmpty()) {
            item(key = "timeline_unscheduled_tray") {
                UnscheduledDayTray(
                    tasks = snapshot.unscheduledTasks,
                    expanded = unscheduledExpanded,
                    onToggleExpanded = { unscheduledExpanded = !unscheduledExpanded },
                    onTaskClick = onTaskClick,
                    onToggleComplete = onToggleComplete,
                    onSetPriority = onSetPriority,
                    onPickTimeForTask = { task -> schedulingTask = task }
                )
            }
        }

        // 4. Minimal Pulse Spine entries (Blocks + Free-Time Gap Pills)
        if (snapshot.entries.isNotEmpty()) {
            itemsIndexed(
                items = snapshot.entries,
                key = { idx, entry ->
                    when (entry) {
                        is TimelineEntry.Block -> "block_${entry.block.task.id}"
                        is TimelineEntry.Gap -> "gap_${entry.gap.startMinutes}_${entry.gap.endMinutes}_$idx"
                    }
                }
            ) { index, entry ->
                val isLast = index == snapshot.entries.lastIndex
                when (entry) {
                    is TimelineEntry.Gap -> {
                        TimelineGapRow(
                            gap = entry.gap,
                            onPlanClick = {
                                val endSuggested = (entry.gap.startMinutes + 45)
                                    .coerceAtMost(entry.gap.endMinutes)
                                onPlanInGap(entry.gap.startMinutes, endSuggested)
                            }
                        )
                    }

                    is TimelineEntry.Block -> {
                        TimelineBlockRow(
                            block = entry.block,
                            showBottomSpine = !isLast,
                            onTaskClick = { onTaskClick(entry.block.task) },
                            onToggleComplete = { onToggleComplete(entry.block.task) },
                            onSelectPriority = { priority -> onSetPriority(entry.block.task, priority) },
                            onOpenFocus = { suggestedMinutes ->
                                onOpenFocusTimerForBlock(entry.block.task, suggestedMinutes)
                            }
                        )
                    }
                }
            }
        } else if (snapshot.unscheduledTasks.isEmpty()) {
            // Calm empty day prompt
            item(key = "timeline_empty_day") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                    ) {
                        Icon(
                            imageVector = TaskMasterIcons.Schedule,
                            contentDescription = null,
                            tint = Things3Blue.copy(alpha = 0.7f),
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = when {
                                isToday -> "Your timeline for today is clear"
                                isTomorrow -> "Nothing planned for tomorrow yet"
                                else -> "No tasks planned for ${dateObj.format(timelineDateHeaderFormatter)}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add a task with a time (e.g. \"Gym 7am\") to place it on your timeline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Button(
                            onClick = onQuickAddForDay,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Things3Blue,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isTomorrow) "Plan Tomorrow" else "Add Task",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            // Only untimed tasks exist for this day — subtle hint to place them on the timeline
            item(key = "timeline_only_untimed_hint") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = TaskMasterIcons.Schedule,
                            contentDescription = null,
                            tint = Things3Blue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Expand Unscheduled above and tap + Time to block tasks on your timeline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = Task.epochDayToUtcMillis(snapshot.epochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onSelectEpochDay(Task.utcMillisToEpochDay(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Go", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    val pendingTask = schedulingTask
    if (pendingTask != null) {
        val defaultMinutes = pendingTask.scheduledTimeMinutes ?: (9 * 60)
        SimpleTimePickerDialog(
            initialHour = (defaultMinutes / 60).coerceIn(0, 23),
            initialMinute = (defaultMinutes % 60).coerceIn(0, 59),
            title = "Schedule Time",
            confirmLabel = "Schedule",
            onDismiss = { schedulingTask = null },
            onConfirm = { hour, minute ->
                onScheduleUntimedTask(pendingTask, hour * 60 + minute)
                schedulingTask = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnscheduledDayTray(
    tasks: List<Task>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onTaskClick: (Task) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onSetPriority: (Task, Priority) -> Unit,
    onPickTimeForTask: (Task) -> Unit
) {
    val openCount = remember(tasks) { tasks.count { !it.isCompleted } }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = if (LocalIsEInkTheme.current) 0.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleExpanded)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Things3TodayYellow)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Unscheduled",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = CircleShape
                ) {
                    Text(
                        text = openCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (expanded) "Hide" else "Show",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(TaskMasterMotion.emphasizedTween(220)) + fadeIn(),
            exit = shrinkVertically(TaskMasterMotion.emphasizedTween(180)) + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tasks.forEach { task ->
                    val accent = task.resolveTimelineAccentColor()
                    var showPriorityMenu by remember(task.id) { mutableStateOf(false) }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = if (LocalIsEInkTheme.current) 0.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onTaskClick(task) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            CircularCheckbox(
                                checked = task.isCompleted,
                                onCheckedChange = { onToggleComplete(task) },
                                uncheckedBorderColor = accent,
                                checkedFillColor = accent
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AnimatedStrikeTitle(
                                    text = task.title,
                                    completed = task.isCompleted
                                )
                                val origin = task.project?.title ?: task.area?.title
                                if (task.priority != Priority.NONE || task.tags.isNotEmpty() || origin != null) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        if (task.priority != Priority.NONE) {
                                            Box {
                                                PriorityPill(
                                                    priority = task.priority,
                                                    onClick = { showPriorityMenu = true }
                                                )
                                                PriorityMenu(
                                                    expanded = showPriorityMenu,
                                                    selectedPriority = task.priority,
                                                    onSelectPriority = { p ->
                                                        onSetPriority(task, p)
                                                        showPriorityMenu = false
                                                    },
                                                    onDismiss = { showPriorityMenu = false }
                                                )
                                            }
                                        }
                                        task.tags.forEach { tag ->
                                            TagPill(name = tag.name)
                                        }
                                        if (origin != null) {
                                            Text(
                                                text = origin,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (task.project != null) accent else MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (!task.isCompleted) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = Things3Blue.copy(alpha = 0.12f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onPickTimeForTask(task) }
                                ) {
                                    Text(
                                        text = "+ Time",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Things3Blue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineGapRow(
    gap: TimelineGap,
    onPlanClick: () -> Unit
) {
    val spineColor = if (gap.isPast) {
        Things3Blue.copy(alpha = 0.34f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
    ) {
        // Align with timestamp column (58.dp) + spine column (18.dp)
        Spacer(Modifier.width(58.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(18.dp)
                .height(26.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(spineColor)
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            color = Color.Transparent,
            shape = CircleShape,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            ),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onPlanClick)
        ) {
            Text(
                text = "${TodayTimelineEngine.formatDurationShort(gap.durationMinutes)} free · + Plan",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineBlockRow(
    block: TimelineBlock,
    showBottomSpine: Boolean,
    onTaskClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onSelectPriority: (Priority) -> Unit,
    onOpenFocus: (Int?) -> Unit
) {
    val task = block.task
    val isEInk = LocalIsEInkTheme.current
    val taskAccent = task.resolveTimelineAccentColor()
    var showPriorityMenu by remember(task.id) { mutableStateOf(false) }
    val dotColor = if (block.isNow) Things3PomodoroCoral else taskAccent
    val spineColor = if (block.isPast || block.isNow) {
        Things3Blue.copy(alpha = 0.34f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    val cardAlpha by animateFloatAsState(
        targetValue = if (task.isCompleted) 0.65f else 1f,
        animationSpec = TaskMasterMotion.emphasizedTween(220),
        label = "timelineCardAlpha"
    )

    val pulseScale = if (block.isNow) {
        val infinite = rememberInfiniteTransition(label = "nowDotPulse")
        infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400),
                repeatMode = RepeatMode.Restart
            ),
            label = "nowDotScale"
        ).value
    } else {
        1f
    }
    val pulseAlpha = if (block.isNow) (1.65f - pulseScale).coerceIn(0f, 0.55f) else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Left: crisp tabular start time + duration
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .width(58.dp)
                .padding(top = 10.dp, end = 4.dp)
        ) {
            Text(
                text = formatTimeMinutes(block.startMinutes),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = GoogleSansFontFamily,
                    fontFeatureSettings = "tnum",
                    fontSize = 11.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = if (block.isNow) Things3PomodoroCoral else MaterialTheme.colorScheme.secondary,
                maxLines = 1
            )
            block.durationMinutes?.let { duration ->
                Text(
                    text = TodayTimelineEngine.formatDurationShort(duration),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = GoogleSansFontFamily,
                        fontFeatureSettings = "tnum",
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
        }

        // Center: Minimal Pulse Spine (dot + hairline)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight()
                .padding(top = 13.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(14.dp)
            ) {
                if (block.isNow && !isEInk) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                                alpha = pulseAlpha
                            }
                            .clip(CircleShape)
                            .background(Things3PomodoroCoral)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            if (showBottomSpine) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(1.5.dp)
                        .weight(1f)
                        .background(spineColor)
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Right: TaskMaster's Tight Floating Card (14dp)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = if (isEInk) 0.dp else 1.5.dp,
            border = when {
                block.isNow -> BorderStroke(1.dp, Things3PomodoroCoral.copy(alpha = 0.48f))
                isEInk -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                else -> null
            },
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = cardAlpha }
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onTaskClick)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Check circle keeps its OWN accent color on completion (never turns forced green)
                    CircularCheckbox(
                        checked = task.isCompleted,
                        onCheckedChange = onToggleComplete,
                        uncheckedBorderColor = taskAccent,
                        checkedFillColor = taskAccent
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedStrikeTitle(
                            text = task.title,
                            completed = task.isCompleted
                        )
                        val rangeLabel = if (block.endMinutes != null) {
                            "${formatTimeMinutes(block.startMinutes)} – ${formatTimeMinutes(block.endMinutes)}"
                        } else {
                            formatTimeMinutes(block.startMinutes)
                        }
                        val origin = task.project?.title ?: task.area?.title
                        val metaLine = if (origin != null) "$rangeLabel · $origin" else rangeLabel
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(top = 3.dp)
                        ) {
                            if (task.priority != Priority.NONE) {
                                Box {
                                    PriorityPill(
                                        priority = task.priority,
                                        onClick = { showPriorityMenu = true }
                                    )
                                    PriorityMenu(
                                        expanded = showPriorityMenu,
                                        selectedPriority = task.priority,
                                        onSelectPriority = { p ->
                                            onSelectPriority(p)
                                            showPriorityMenu = false
                                        },
                                        onDismiss = { showPriorityMenu = false }
                                    )
                                }
                            }
                            task.tags.forEach { tag ->
                                TagPill(name = tag.name)
                            }
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Hide redundant clock icon on the active "Up Now" card (which already shows Focus Xm)
                    if (!task.isCompleted && !block.isNow) {
                        AnimatedIconButton(
                            onClick = { onOpenFocus(block.durationMinutes) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.Schedule,
                                contentDescription = "Open focus timer",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Active "Up Now" footer with elapsed progress bar + Focus remaining pill
                val remainingMinutes = block.remainingMinutes
                AnimatedVisibility(
                    visible = block.isNow && !task.isCompleted && remainingMinutes != null,
                    enter = expandVertically(TaskMasterMotion.emphasizedTween(220)) + fadeIn(),
                    exit = shrinkVertically(TaskMasterMotion.emphasizedTween(180)) + fadeOut()
                ) {
                    val safeRemaining = remainingMinutes ?: 0
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 9.dp)
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(block.elapsedFraction.coerceIn(0.04f, 1f))
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Things3PomodoroCoral)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "● Up Now · ${TodayTimelineEngine.formatDurationShort(safeRemaining)} left",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Things3PomodoroCoral,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = Things3PomodoroCoral,
                                shape = CircleShape,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenFocus(safeRemaining) }
                            ) {
                                Text(
                                    text = "Focus ${TodayTimelineEngine.formatDurationShort(safeRemaining)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smooth left-to-right animated strike-through on task completion with zero page blink.
 */
@Composable
fun AnimatedStrikeTitle(
    text: String,
    completed: Boolean,
    modifier: Modifier = Modifier
) {
    val strikeProgress by animateFloatAsState(
        targetValue = if (completed) 1f else 0f,
        animationSpec = TaskMasterMotion.emphasizedTween(240),
        label = "strikeProgress"
    )
    val textColor = if (completed) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = textColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.drawWithContent {
            drawContent()
            if (strikeProgress > 0.01f) {
                val y = size.height * 0.52f
                drawLine(
                    color = textColor.copy(alpha = 0.72f),
                    start = Offset(0f, y),
                    end = Offset(size.width * strikeProgress, y),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    )
}

@Composable
private fun Task.resolveTimelineAccentColor(): Color {
    if (LocalIsEInkTheme.current) return MaterialTheme.colorScheme.primary
    // Only Projects carry accent color — Areas and standalone tasks stay calm TaskMaster Blue.
    project?.resolvedColor()?.let { return it }
    return Things3Blue
}
