package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.screens.formatEpochDay
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber

internal fun nextHalfHourSlotMinutes(currentMinuteOfDay: Int): Int? {
    val next = ((currentMinuteOfDay.coerceAtLeast(0) / 30) + 1) * 30
    return if (next in 1 until 24 * 60) next else null
}

internal fun computeRescheduledEndMinutes(task: Task, newStartMinutes: Int): Int? {
    val oldStart = task.scheduledTimeMinutes ?: return null
    val oldEnd = task.endTimeMinutes ?: return null
    val duration = oldEnd - oldStart
    if (duration <= 0) return null
    return (newStartMinutes + duration).coerceAtMost(24 * 60)
}

@Composable
fun OverdueReviewBanner(
    overdueCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEInk = LocalIsEInkTheme.current
    val accent = if (isEInk) MaterialTheme.colorScheme.primary else Things3SomedayAmber

    Surface(
        color = if (isEInk) MaterialTheme.colorScheme.surface else accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = if (isEInk) 0.7f else 0.30f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = "$overdueCount unfinished from earlier",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (isEInk) MaterialTheme.colorScheme.onSurface else accent,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Review →",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isEInk) MaterialTheme.colorScheme.primary else accent
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverdueReviewSheet(
    overdueTasks: List<Task>,
    currentMinuteOfDay: Int,
    onMoveToToday: (task: Task, startMinutes: Int?, endMinutes: Int?) -> Unit,
    onMoveToTomorrow: (Task) -> Unit,
    onMoveToSomeday: (Task) -> Unit,
    onMarkDone: (Task) -> Unit,
    onDismiss: () -> Unit
) {
    LaunchedEffect(overdueTasks.isEmpty()) {
        if (overdueTasks.isEmpty()) {
            onDismiss()
        }
    }

    var expandedRescheduleTaskId by remember { mutableStateOf<Long?>(null) }
    var pickingTimeForTask by remember { mutableStateOf<Task?>(null) }
    val nextSlot = remember(currentMinuteOfDay) { nextHalfHourSlotMinutes(currentMinuteOfDay) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Unfinished Tasks (${overdueTasks.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Quickly decide what deserves your energy today.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
            ) {
                items(overdueTasks, key = { it.id }) { task ->
                    val startMins = task.scheduledTimeMinutes
                    val endMins = task.endTimeMinutes
                    val isTimeAlreadyPassed = startMins != null && startMins < currentMinuteOfDay
                    val isRescheduleExpanded = expandedRescheduleTaskId == task.id && isTimeAlreadyPassed

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val datePart = task.scheduledDateEpochDay?.let { formatEpochDay(it) }
                                val timePart = when {
                                    startMins != null && endMins != null && endMins > startMins ->
                                        "${formatTimeMinutes(startMins)} – ${formatTimeMinutes(endMins)}"
                                    startMins != null -> formatTimeMinutes(startMins)
                                    else -> null
                                }
                                val originPart = task.project?.title ?: task.area?.title
                                val sub = listOfNotNull(datePart, timePart, originPart).joinToString(" · ")
                                if (sub.isNotEmpty()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TriagePillButton(
                                    label = "Today",
                                    selected = isRescheduleExpanded,
                                    onClick = {
                                        if (isTimeAlreadyPassed) {
                                            expandedRescheduleTaskId =
                                                if (expandedRescheduleTaskId == task.id) null else task.id
                                        } else {
                                            expandedRescheduleTaskId = null
                                            onMoveToToday(task, task.scheduledTimeMinutes, task.endTimeMinutes)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                TriagePillButton(
                                    label = "Tomorrow",
                                    onClick = {
                                        expandedRescheduleTaskId = null
                                        onMoveToTomorrow(task)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                TriagePillButton(
                                    label = "Someday",
                                    onClick = {
                                        expandedRescheduleTaskId = null
                                        onMoveToSomeday(task)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = Things3LogbookGreen.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            expandedRescheduleTaskId = null
                                            onMarkDone(task)
                                        }
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = TaskMasterIcons.Check,
                                            contentDescription = "Mark done",
                                            tint = Things3LogbookGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isRescheduleExpanded,
                                enter = expandVertically(TaskMasterMotion.emphasizedTween(200)) + fadeIn(),
                                exit = shrinkVertically(TaskMasterMotion.emphasizedTween(160)) + fadeOut()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                    Text(
                                        text = "${formatTimeMinutes(startMins ?: 0)} has passed · pick a time for today",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (nextSlot != null) {
                                            val nextEnd = computeRescheduledEndMinutes(task, nextSlot)
                                            TriagePillButton(
                                                label = formatTimeMinutes(nextSlot),
                                                onClick = {
                                                    expandedRescheduleTaskId = null
                                                    onMoveToToday(task, nextSlot, nextEnd)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        TriagePillButton(
                                            label = "Pick time",
                                            onClick = { pickingTimeForTask = task },
                                            modifier = Modifier.weight(1f)
                                        )
                                        TriagePillButton(
                                            label = "No time",
                                            onClick = {
                                                expandedRescheduleTaskId = null
                                                onMoveToToday(task, null, null)
                                            },
                                            modifier = Modifier.weight(1f)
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

    val targetTask = pickingTimeForTask
    if (targetTask != null) {
        val initialMins = nextSlot ?: currentMinuteOfDay.coerceIn(0, 23 * 60 + 59)
        SimpleTimePickerDialog(
            initialHour = (initialMins / 60).coerceIn(0, 23),
            initialMinute = (initialMins % 60).coerceIn(0, 59),
            title = "Reschedule for Today",
            confirmLabel = "Move to Today",
            onDismiss = { pickingTimeForTask = null },
            onConfirm = { hour, minute ->
                val pickedStart = hour * 60 + minute
                val shiftedEnd = computeRescheduledEndMinutes(targetTask, pickedStart)
                pickingTimeForTask = null
                expandedRescheduleTaskId = null
                onMoveToToday(targetTask, pickedStart, shiftedEnd)
            }
        )
    }
}

@Composable
private fun TriagePillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Things3Blue else MaterialTheme.colorScheme.surface,
        animationSpec = TaskMasterMotion.emphasizedTween(160),
        label = "triagePillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = TaskMasterMotion.emphasizedTween(160),
        label = "triagePillText"
    )
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
