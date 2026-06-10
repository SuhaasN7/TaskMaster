package com.suhaas.taskmaster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.CircularCheckbox
import androidx.compose.ui.text.style.TextDecoration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    title: String,
    tasks: List<Task>,
    onMenuClick: () -> Unit,
    onToggleComplete: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    onSetDueDate: (Task, Long?) -> Unit,
    onAddTask: (String, Long?) -> Unit
) {
    var taskPickingDate by remember { mutableStateOf<Task?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                items(tasks, key = { it.id }) { task ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .padding(vertical = 0.5.dp)
                    ) {
                        CircularCheckbox(
                            checked = task.isCompleted,
                            onCheckedChange = { onToggleComplete(task) }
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
                        IconButton(onClick = { taskPickingDate = task }) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Set due date",
                                tint = if (task.dueDate != null)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = { onDeleteTask(task) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete task",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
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
        var newTaskText by remember { mutableStateOf("") }
        var newTaskDate by remember { mutableStateOf<Long?>(null) }
        var showDatePickerInDialog by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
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
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddTask(newTaskText, newTaskDate)
                    showAddDialog = false
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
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
}