package com.suhaas.taskmaster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.CircularCheckbox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }

    // Tracks which task (if any) currently has the date picker open
    var taskPickingDate by remember { mutableStateOf<Task?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Inbox") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("New task") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    viewModel.addTask(text)
                    text = ""
                }) {
                    Text("Add")
                }
            }

            Spacer(Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tasks) { task ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularCheckbox(
                                checked = task.isCompleted,
                                onCheckedChange = { viewModel.toggleComplete(task) }
                            )
                            Spacer(Modifier.width(12.dp))

                            Text(
                                text = task.title,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { taskPickingDate = task }) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Set due date",
                                    tint = if (task.dueDate != null)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        Color.Gray
                                )
                            }
                            IconButton(onClick = { viewModel.deleteTask(task) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete task"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // The date picker dialog — only shows when a task is selected
    if (taskPickingDate != null) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = taskPickingDate?.dueDate
        )
        DatePickerDialog(
            onDismissRequest = { taskPickingDate = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setDueDate(
                        taskPickingDate!!,
                        datePickerState.selectedDateMillis
                    )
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
}