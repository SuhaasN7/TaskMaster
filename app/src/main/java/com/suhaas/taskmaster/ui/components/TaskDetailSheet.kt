package com.suhaas.taskmaster.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Attachment
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ProjectHeading
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Subtask
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.ui.screens.formatCompactDuration
import com.suhaas.taskmaster.ui.screens.formatEpochDay
import com.suhaas.taskmaster.ui.screens.formatMillisDateTime
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailSheet(
    task: Task,
    areas: List<Area>,
    projects: List<Project>,
    headingsForSelectedProject: List<ProjectHeading>,
    onDismiss: () -> Unit,
    onUpdateTask: (Task) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onCancelTask: (Task) -> Unit,
    onDeleteTask: () -> Unit,
    onAddSubtask: (String) -> Unit,
    onToggleSubtask: (Subtask) -> Unit,
    onDeleteSubtask: (Subtask) -> Unit,
    onAddReminder: (Task, Long, Int?) -> Unit,
    onDeleteReminder: (com.suhaas.taskmaster.domain.model.Reminder) -> Unit,
    onAddAttachment: (AttachmentType, String, String, String?, Long?) -> Unit,
    onDeleteAttachment: (Attachment) -> Unit,
    onStartTimer: (TimeTrackingMode, PomodoroPhase, Int?) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var titleText by remember(task.id) { mutableStateOf(task.title) }
    var notesText by remember(task.id) { mutableStateOf(task.notes) }
    var newSubtaskTitle by remember(task.id) { mutableStateOf("") }

    val latestTask by rememberUpdatedState(task)
    val latestTitle by rememberUpdatedState(titleText)
    val latestNotes by rememberUpdatedState(notesText)
    val latestOnUpdateTask by rememberUpdatedState(onUpdateTask)
    var lastFlushedTitle by remember(task.id) { mutableStateOf(task.title) }
    var lastFlushedNotes by remember(task.id) { mutableStateOf(task.notes) }
    var isDeleted by remember(task.id) { mutableStateOf(false) }

    fun withDraftText(base: Task = latestTask): Task {
        val resolvedTitle = latestTitle.trim().ifBlank { base.title }
        return base.copy(title = resolvedTitle, notes = latestNotes)
    }

    fun flushDraftIfNeeded() {
        if (isDeleted) return
        val next = withDraftText(latestTask)
        if (next.title != lastFlushedTitle || next.notes != lastFlushedNotes) {
            lastFlushedTitle = next.title
            lastFlushedNotes = next.notes
            latestOnUpdateTask(next)
        }
    }

    val commitTaskUpdate: (Task) -> Unit = { updated ->
        val merged = withDraftText(updated)
        lastFlushedTitle = merged.title
        lastFlushedNotes = merged.notes
        latestOnUpdateTask(merged)
    }

    LaunchedEffect(task.id, titleText, notesText) {
        val resolvedTitle = titleText.trim().ifBlank { latestTask.title }
        if (resolvedTitle == lastFlushedTitle && notesText == lastFlushedNotes) return@LaunchedEffect
        delay(400L)
        flushDraftIfNeeded()
    }

    DisposableEffect(task.id) {
        onDispose {
            flushDraftIfNeeded()
        }
    }

    var showPriorityMenu by remember { mutableStateOf(false) }
    var showScheduleDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }
    var showRecurrenceEndPicker by remember { mutableStateOf(false) }
    var showAreaProjectMenu by remember { mutableStateOf(false) }
    var showHeadingMenu by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var showCustomReminderTimePicker by remember { mutableStateOf(false) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Provider did not grant persistable permission; keep URI anyway.
            }
            val meta = queryAttachmentMetadata(context, uri)
            onAddAttachment(meta.type, uri.toString(), meta.name, meta.mimeType, meta.sizeBytes)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            flushDraftIfNeeded()
            onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Checkbox + Title + Priority + Cancel + Delete
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularCheckbox(
                    checked = task.isCompleted,
                    onCheckedChange = {
                        val merged = withDraftText()
                        lastFlushedTitle = merged.title
                        lastFlushedNotes = merged.notes
                        onToggleComplete(merged)
                    },
                    uncheckedBorderColor = task.priority.displayColor()
                )
                Spacer(Modifier.width(12.dp))
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    placeholder = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    AnimatedIconButton(onClick = { showPriorityMenu = true }) {
                        Icon(
                            imageVector = task.priority.flagIcon(),
                            contentDescription = "Priority",
                            tint = task.priority.displayColor()
                        )
                    }
                    PriorityMenu(
                        expanded = showPriorityMenu,
                        selectedPriority = task.priority,
                        onSelectPriority = { p ->
                            commitTaskUpdate(task.copy(priority = p))
                            showPriorityMenu = false
                        },
                        onDismiss = { showPriorityMenu = false }
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes") },
                placeholder = { Text("Add detailed notes, ideas, or checklists...") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            // Subtasks
            DetailSectionCard(title = "Subtasks") {
                task.subtasks.forEach { subtask ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        CircularCheckbox(
                            checked = subtask.isCompleted,
                            onCheckedChange = { onToggleSubtask(subtask) }
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = subtask.title,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (subtask.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (subtask.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedIconButton(
                            onClick = { onDeleteSubtask(subtask) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove subtask",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    OutlinedTextField(
                        value = newSubtaskTitle,
                        onValueChange = { newSubtaskTitle = it },
                        placeholder = { Text("New subtask") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newSubtaskTitle.isNotBlank()) {
                                    onAddSubtask(newSubtaskTitle)
                                    newSubtaskTitle = ""
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    AnimatedIconButton(
                        onClick = {
                            if (newSubtaskTitle.isNotBlank()) {
                                onAddSubtask(newSubtaskTitle)
                                newSubtaskTitle = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                    }
                }
            }

            // When (Schedule Bucket, Date & Time) + Deadline
            DetailSectionCard(title = "Schedule & Deadline") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ScheduleBucket.INBOX,
                        ScheduleBucket.TODAY,
                        ScheduleBucket.EVENING,
                        ScheduleBucket.ANYTIME,
                        ScheduleBucket.SOMEDAY
                    ).forEach { bucket ->
                        val isSelected = task.scheduleBucket == bucket &&
                            (bucket != ScheduleBucket.TODAY && bucket != ScheduleBucket.EVENING || task.scheduledDateEpochDay == LocalDate.now().toEpochDay() || task.scheduledDateEpochDay == null)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val todayDay = LocalDate.now().toEpochDay()
                                val targetDay = when (bucket) {
                                    ScheduleBucket.TODAY, ScheduleBucket.EVENING -> todayDay
                                    else -> null
                                }
                                commitTaskUpdate(
                                    task.copy(
                                        scheduleBucket = bucket,
                                        scheduledDateEpochDay = targetDay
                                    )
                                )
                            },
                            label = { Text(bucket.displayLabel()) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { showScheduleDatePicker = true },
                        label = {
                            Text(
                                task.scheduledDateEpochDay?.let { "Date: ${formatEpochDay(it)}" }
                                    ?: "Set Date"
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    AssistChip(
                        onClick = { showTimePicker = true },
                        label = {
                            Text(
                                task.scheduledTimeMinutes?.let { "Time: ${formatTimeMinutes(it)}" }
                                    ?: "Set Time"
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    if (task.scheduledTimeMinutes != null) {
                        AssistChip(
                            onClick = { commitTaskUpdate(task.copy(scheduledTimeMinutes = null)) },
                            label = { Text("Clear time") }
                        )
                    }
                    AssistChip(
                        onClick = { showDeadlinePicker = true },
                        label = {
                            Text(
                                task.deadlineEpochDay?.let { "Deadline: ${formatEpochDay(it)}" }
                                    ?: "Set Deadline"
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                    if (task.deadlineEpochDay != null) {
                        AssistChip(
                            onClick = { commitTaskUpdate(task.copy(deadlineEpochDay = null)) },
                            label = { Text("Clear deadline") }
                        )
                    }
                }
            }

            // Belongs To (Area / Project / Heading)
            DetailSectionCard(title = "Belongs To") {
                val originText = buildString {
                    val project = projects.find { it.id == task.projectId }
                    val area = areas.find { it.id == (project?.areaId ?: task.areaId) }
                    when {
                        project != null && area != null -> append("${area.title} -> ${project.title}")
                        project != null -> append("Project: ${project.title}")
                        area != null -> append("Area: ${area.title}")
                        else -> append("Inbox / Unassigned")
                    }
                }
                Box {
                    OutlinedButton(
                        onClick = { showAreaProjectMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(originText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(
                        expanded = showAreaProjectMenu,
                        onDismissRequest = { showAreaProjectMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Unassigned (Inbox)") },
                            onClick = {
                                commitTaskUpdate(task.copy(areaId = null, projectId = null, headingId = null))
                                showAreaProjectMenu = false
                            }
                        )
                        if (areas.isNotEmpty()) {
                            HorizontalDivider()
                            areas.forEach { area ->
                                DropdownMenuItem(
                                    text = { Text("Area: ${area.title}") },
                                    onClick = {
                                        commitTaskUpdate(
                                            task.copy(
                                                areaId = area.id,
                                                projectId = null,
                                                headingId = null,
                                                scheduleBucket = if (task.scheduleBucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else task.scheduleBucket
                                            )
                                        )
                                        showAreaProjectMenu = false
                                    }
                                )
                            }
                        }
                        if (projects.isNotEmpty()) {
                            HorizontalDivider()
                            projects.forEach { project ->
                                DropdownMenuItem(
                                    text = { Text("Project: ${project.title}") },
                                    onClick = {
                                        commitTaskUpdate(
                                            task.copy(
                                                areaId = project.areaId,
                                                projectId = project.id,
                                                headingId = null,
                                                scheduleBucket = if (task.scheduleBucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else task.scheduleBucket
                                            )
                                        )
                                        showAreaProjectMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = task.projectId != null && headingsForSelectedProject.isNotEmpty()) {
                    Box(modifier = Modifier.padding(top = 6.dp)) {
                        val currentHeading = headingsForSelectedProject.find { it.id == task.headingId }
                        OutlinedButton(
                            onClick = { showHeadingMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(currentHeading?.title ?: "No Heading")
                        }
                        DropdownMenu(
                            expanded = showHeadingMenu,
                            onDismissRequest = { showHeadingMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("No Heading") },
                                onClick = {
                                    commitTaskUpdate(task.copy(headingId = null))
                                    showHeadingMenu = false
                                }
                            )
                            headingsForSelectedProject.forEach { heading ->
                                DropdownMenuItem(
                                    text = { Text(heading.title) },
                                    onClick = {
                                        commitTaskUpdate(task.copy(headingId = heading.id))
                                        showHeadingMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Recurring Task Rule
            DetailSectionCard(title = "Repeat") {
                val rule = task.recurrenceRule
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        RecurrenceMode.NONE to "Off",
                        RecurrenceMode.FIXED_SCHEDULE to "Fixed Schedule",
                        RecurrenceMode.AFTER_COMPLETION to "After Completion"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = rule.mode == mode,
                            onClick = {
                                val nextRule = if (mode == RecurrenceMode.NONE) {
                                    RecurrenceRule()
                                } else {
                                    rule.copy(
                                        mode = mode,
                                        frequency = rule.frequency ?: RecurrenceFrequency.DAILY,
                                        interval = rule.interval.coerceAtLeast(1)
                                    )
                                }
                                commitTaskUpdate(task.copy(recurrenceRule = nextRule))
                            },
                            label = { Text(label) },
                            leadingIcon = if (mode != RecurrenceMode.NONE) {
                                { Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = rule.mode != RecurrenceMode.NONE,
                    enter = expandVertically(TaskMasterMotion.emphasizedTween()) + fadeIn(),
                    exit = shrinkVertically(TaskMasterMotion.emphasizedTween()) + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RecurrenceFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = rule.frequency == freq,
                                    onClick = {
                                        commitTaskUpdate(task.copy(recurrenceRule = rule.copy(frequency = freq)))
                                    },
                                    label = { Text(freq.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Every ${rule.interval} ${intervalUnit(rule.frequency, rule.interval)}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val next = (rule.interval - 1).coerceAtLeast(1)
                                    commitTaskUpdate(task.copy(recurrenceRule = rule.copy(interval = next)))
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("-") }
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(
                                onClick = {
                                    val next = (rule.interval + 1).coerceAtMost(365)
                                    commitTaskUpdate(task.copy(recurrenceRule = rule.copy(interval = next)))
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("+") }
                        }

                        if (rule.mode == RecurrenceMode.FIXED_SCHEDULE && rule.frequency == RecurrenceFrequency.WEEKLY) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                DayOfWeek.entries.forEach { day ->
                                    val selected = day in rule.daysOfWeek
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val updatedDays = if (selected) {
                                                rule.daysOfWeek - day
                                            } else {
                                                rule.daysOfWeek + day
                                            }
                                            commitTaskUpdate(
                                                task.copy(recurrenceRule = rule.copy(daysOfWeek = updatedDays))
                                            )
                                        },
                                        label = {
                                            Text(day.getDisplayName(TextStyle.NARROW, Locale.getDefault()))
                                        }
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = { showRecurrenceEndPicker = true },
                                label = {
                                    Text(
                                        rule.endDateEpochDay?.let { "Ends ${formatEpochDay(it)}" }
                                            ?: "No end date"
                                    )
                                }
                            )
                            if (rule.endDateEpochDay != null) {
                                AssistChip(
                                    onClick = {
                                        commitTaskUpdate(task.copy(recurrenceRule = rule.copy(endDateEpochDay = null)))
                                    },
                                    label = { Text("Clear end") }
                                )
                            }
                        }
                    }
                }
            }

            // Reminders
            DetailSectionCard(title = "Reminders") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = {
                            flushDraftIfNeeded()
                            onAddReminder(withDraftText(), System.currentTimeMillis() + 15 * 60_000L, 15)
                        },
                        label = { Text("In 15m") }
                    )
                    AssistChip(
                        onClick = {
                            flushDraftIfNeeded()
                            onAddReminder(withDraftText(), System.currentTimeMillis() + 60 * 60_000L, 60)
                        },
                        label = { Text("In 1h") }
                    )
                    AssistChip(
                        onClick = {
                            flushDraftIfNeeded()
                            val tomorrow9Am = LocalDateTime.of(
                                LocalDate.now().plusDays(1),
                                LocalTime.of(9, 0)
                            ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            onAddReminder(withDraftText(), tomorrow9Am, null)
                        },
                        label = { Text("Tomorrow 9 AM") }
                    )
                    AssistChip(
                        onClick = { showCustomReminderTimePicker = true },
                        label = { Text("Custom time") }
                    )
                }
                task.reminders.forEach { reminder ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatMillisDateTime(reminder.triggerAtMillis),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedIconButton(
                            onClick = { onDeleteReminder(reminder) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove reminder", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Attachments
            DetailSectionCard(title = "Attachments") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openDocumentLauncher.launch(arrayOf("*/*")) }
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add File")
                    }
                    OutlinedButton(
                        onClick = { showLinkDialog = true }
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Link")
                    }
                }
                task.attachments.forEach { attachment ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clickable {
                                openAttachmentUri(context, attachment.uri, attachment.mimeType)
                            }
                    ) {
                        Icon(
                            imageVector = when (attachment.type) {
                                AttachmentType.IMAGE -> Icons.Rounded.Image
                                AttachmentType.AUDIO -> Icons.Rounded.AudioFile
                                AttachmentType.LINK -> Icons.Rounded.Link
                                AttachmentType.FILE -> Icons.Rounded.AttachFile
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = attachment.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedIconButton(
                            onClick = { onDeleteAttachment(attachment) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Delete attachment", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Pomodoro & Time Tracker
            DetailSectionCard(title = "Focus & Time Tracker") {
                if (task.totalTrackedSeconds > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = Things3AnytimeTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Total tracked: ${formatCompactDuration(task.totalTrackedSeconds)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Things3AnytimeTeal
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            flushDraftIfNeeded()
                            onStartTimer(TimeTrackingMode.POMODORO, PomodoroPhase.FOCUS, 25 * 60)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Things3PomodoroCoral)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pomodoro 25m")
                    }
                    OutlinedButton(
                        onClick = {
                            flushDraftIfNeeded()
                            onStartTimer(TimeTrackingMode.STOPWATCH, PomodoroPhase.FREE_TRACK, null)
                        }
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = Things3Blue)
                        Spacer(Modifier.width(4.dp))
                        Text("Stopwatch")
                    }
                }
            }

            // Footer actions: Cancel / Delete
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        val merged = withDraftText()
                        lastFlushedTitle = merged.title
                        lastFlushedNotes = merged.notes
                        onCancelTask(merged)
                    }
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (task.status == TaskStatus.CANCELED) "Reopen" else "Cancel To-Do")
                }
                TextButton(
                    onClick = {
                        isDeleted = true
                        onDeleteTask()
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = PriorityHighColor)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete")
                }
            }
        }
    }

    if (showScheduleDatePicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = task.scheduledDateEpochDay,
            onDismiss = { showScheduleDatePicker = false },
            onConfirm = { pickedEpochDay ->
                val today = LocalDate.now().toEpochDay()
                val nextBucket = when {
                    pickedEpochDay == null ->
                        if (task.areaId != null || task.projectId != null) ScheduleBucket.ANYTIME else ScheduleBucket.INBOX
                    pickedEpochDay <= today -> ScheduleBucket.TODAY
                    else -> ScheduleBucket.SCHEDULED
                }
                commitTaskUpdate(task.copy(scheduledDateEpochDay = pickedEpochDay, scheduleBucket = nextBucket))
                showScheduleDatePicker = false
            }
        )
    }

    if (showDeadlinePicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = task.deadlineEpochDay,
            onDismiss = { showDeadlinePicker = false },
            onConfirm = { pickedEpochDay ->
                commitTaskUpdate(task.copy(deadlineEpochDay = pickedEpochDay))
                showDeadlinePicker = false
            }
        )
    }

    if (showRecurrenceEndPicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = task.recurrenceRule.endDateEpochDay,
            onDismiss = { showRecurrenceEndPicker = false },
            onConfirm = { pickedEpochDay ->
                commitTaskUpdate(
                    task.copy(
                        recurrenceRule = task.recurrenceRule.copy(
                            endDateEpochDay = pickedEpochDay
                        )
                    )
                )
                showRecurrenceEndPicker = false
            }
        )
    }

    if (showTimePicker) {
        val initialMinutes = task.scheduledTimeMinutes ?: (9 * 60)
        SimpleTimePickerDialog(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                commitTaskUpdate(task.copy(scheduledTimeMinutes = hour * 60 + minute))
                showTimePicker = false
            }
        )
    }

    if (showCustomReminderTimePicker) {
        val now = LocalTime.now().plusHours(1)
        SimpleTimePickerDialog(
            initialHour = now.hour,
            initialMinute = now.minute,
            onDismiss = { showCustomReminderTimePicker = false },
            onConfirm = { hour, minute ->
                val baseDate = task.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
                var candidate = LocalDateTime.of(baseDate, LocalTime.of(hour, minute))
                if (candidate.isBefore(LocalDateTime.now())) {
                    candidate = candidate.plusDays(1)
                }
                val triggerMillis = candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                flushDraftIfNeeded()
                onAddReminder(withDraftText(), triggerMillis, null)
                showCustomReminderTimePicker = false
            }
        )
    }

    if (showLinkDialog) {
        var urlText by remember { mutableStateOf("") }
        var labelText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Add Link Attachment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        label = { Text("URL (https://...)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Display name (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (urlText.isNotBlank()) {
                            val normalizedUrl = normalizeAttachmentUrl(urlText)
                            onAddAttachment(
                                AttachmentType.LINK,
                                normalizedUrl,
                                labelText.trim().ifBlank { urlText.trim() },
                                null,
                                null
                            )
                            showLinkDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimpleTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pick Time") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("OK")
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
private fun DetailSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            content()
        }
    }
}

internal fun intervalUnit(frequency: RecurrenceFrequency?, interval: Int): String {
    val base = when (frequency) {
        RecurrenceFrequency.DAILY, null -> "day"
        RecurrenceFrequency.WEEKLY -> "week"
        RecurrenceFrequency.MONTHLY -> "month"
        RecurrenceFrequency.YEARLY -> "year"
    }
    return if (interval == 1) base else "${base}s"
}

internal data class AttachmentMetadata(
    val type: AttachmentType,
    val name: String,
    val mimeType: String?,
    val sizeBytes: Long?
)

internal fun queryAttachmentMetadata(context: Context, uri: Uri): AttachmentMetadata {
    val mimeType = context.contentResolver.getType(uri)
    var name = uri.lastPathSegment ?: "Attachment"
    var size: Long? = null
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
        }
    }
    val type = when {
        mimeType?.startsWith("image/") == true -> AttachmentType.IMAGE
        mimeType?.startsWith("audio/") == true -> AttachmentType.AUDIO
        else -> AttachmentType.FILE
    }
    return AttachmentMetadata(type = type, name = name, mimeType = mimeType, sizeBytes = size)
}

internal fun normalizeAttachmentUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return ""
    return if (SCHEME_REGEX.containsMatchIn(trimmed)) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://")

private fun openAttachmentUri(context: Context, uriString: String, mimeType: String?) {
    val resolvedUriString = if (mimeType == null && !uriString.startsWith("content:") && !uriString.startsWith("file:")) {
        normalizeAttachmentUrl(uriString)
    } else {
        uriString
    }
    val parsedUri = Uri.parse(resolvedUriString)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        if (mimeType != null) {
            setDataAndType(parsedUri, mimeType)
        } else {
            data = parsedUri
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open attachment", Toast.LENGTH_SHORT).show()
    }
}
