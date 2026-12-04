package com.suhaas.taskmaster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.CircularCheckbox
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.PriorityLowColor
import com.suhaas.taskmaster.ui.theme.PriorityMediumColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    title: String,
    tasks: List<Task>,
    onMenuClick: () -> Unit,
    onToggleComplete: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    onSetDueDate: (Task, Long?) -> Unit,
    onSetPriority: (Task, Priority) -> Unit,
    onAddTask: (String, Long?, Priority) -> Unit
) {
    var taskPickingDate by remember { mutableStateOf<Task?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedPriorityFilter by remember { mutableStateOf<Priority?>(null) }
    var showFilterMenu by remember { mutableStateOf(false) }

    val displayedTasks = remember(tasks, selectedPriorityFilter) {
        if (selectedPriorityFilter == null) {
            tasks
        } else {
            tasks.filter { it.priority == selectedPriorityFilter }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onMenuClick) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open menu"
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showFilterMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter by priority",
                                tint = if (selectedPriorityFilter != null)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurface
                            )
                        }
                        PriorityFilterMenu(
                            expanded = showFilterMenu,
                            selectedPriority = selectedPriorityFilter,
                            onSelectPriority = { priority ->
                                selectedPriorityFilter = priority
                                showFilterMenu = false
                            },
                            onDismiss = { showFilterMenu = false }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add task"
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (displayedTasks.isEmpty() && selectedPriorityFilter != null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No ${selectedPriorityFilter!!.label.lowercase()} priority tasks",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { selectedPriorityFilter = null }) {
                            Text("Clear filter")
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    items(displayedTasks, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            onToggleComplete = { onToggleComplete(task) },
                            onPickDate = { taskPickingDate = task },
                            onSelectPriority = { priority -> onSetPriority(task, priority) },
                            onDelete = { onDeleteTask(task) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    // Date picker dialog
    if (taskPickingDate != null) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = taskPickingDate?.dueDate
        )
        DatePickerDialog(
            onDismissRequest = { taskPickingDate = null },
            confirmButton = {
                TextButton(onClick = {
                    onSetDueDate(taskPickingDate!!, datePickerState.selectedDateMillis)
                    taskPickingDate = null
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { taskPickingDate = null }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Add task dialog
    if (showAddDialog) {
        AddTaskDialog(
            initialPriority = selectedPriorityFilter ?: Priority.NONE,
            onDismiss = { showAddDialog = false },
            onAddTask = { newTitle, newDate, newPriority ->
                onAddTask(newTitle, newDate, newPriority)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun TaskRow(
    task: Task,
    onToggleComplete: () -> Unit,
    onPickDate: () -> Unit,
    onSelectPriority: (Priority) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPriorityMenu by remember { mutableStateOf(false) }
    val priorityTint = if (task.isCompleted) {
        MaterialTheme.colorScheme.secondary
    } else {
        task.priority.displayColor()
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 0.5.dp)
    ) {
        CircularCheckbox(
            checked = task.isCompleted,
            onCheckedChange = onToggleComplete,
            uncheckedBorderColor = priorityTint
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (task.isCompleted)
                TextDecoration.LineThrough
            else
                TextDecoration.None,
            color = if (task.isCompleted)
                MaterialTheme.colorScheme.secondary
            else
                MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { showPriorityMenu = true }) {
                Icon(
                    imageVector = task.priority.flagIcon(),
                    contentDescription = "Set priority: ${task.priority.label}",
                    tint = priorityTint
                )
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
        IconButton(onClick = onPickDate) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = "Set due date",
                tint = if (task.dueDate != null)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.secondary
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete task",
                tint = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun PriorityMenu(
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
private fun PriorityFilterMenu(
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
            trailingIcon = selectedCheckIcon(isSelected = selectedPriority == null),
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
            trailingIcon = selectedCheckIcon(isSelected = priority == selectedPriority),
            onClick = { onSelectPriority(priority) }
        )
    }
}

private fun selectedCheckIcon(isSelected: Boolean): (@Composable () -> Unit)? =
    if (isSelected) {
        {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    } else {
        null
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddTaskDialog(
    initialPriority: Priority,
    onDismiss: () -> Unit,
    onAddTask: (String, Long?, Priority) -> Unit
) {
    var newTaskText by remember { mutableStateOf("") }
    var newTaskDate by remember { mutableStateOf<Long?>(null) }
    var newTaskPriority by remember { mutableStateOf(initialPriority) }
    var showDatePickerInDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Task") },
        text = {
            Column {
                OutlinedTextField(
                    value = newTaskText,
                    onValueChange = { newTaskText = it },
                    label = { Text("Task name") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showDatePickerInDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = if (newTaskDate != null)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (newTaskDate != null)
                            formatDueDate(newTaskDate!!)
                        else
                            "Set date"
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Priority.entries.forEach { priority ->
                        val selected = newTaskPriority == priority
                        val chipColor = priority.displayColor()
                        FilterChip(
                            selected = selected,
                            onClick = { newTaskPriority = priority },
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
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onAddTask(newTaskText, newTaskDate, newTaskPriority)
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePickerInDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = newTaskDate
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerInDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    newTaskDate = datePickerState.selectedDateMillis
                    showDatePickerInDialog = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerInDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun Priority.flagIcon() =
    if (this == Priority.NONE) Icons.Outlined.Flag else Icons.Default.Flag

@Composable
private fun Priority.displayColor(): Color = when (this) {
    Priority.HIGH -> PriorityHighColor
    Priority.MEDIUM -> PriorityMediumColor
    Priority.LOW -> PriorityLowColor
    Priority.NONE -> MaterialTheme.colorScheme.secondary
}