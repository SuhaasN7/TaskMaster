package com.suhaas.taskmaster.ui.screens

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
fun InboxScreen(
    onMenuClick: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Inbox",
        tasks = tasks,
        onMenuClick = onMenuClick,
        onToggleComplete = { viewModel.toggleComplete(it) },
        onDeleteTask = { viewModel.deleteTask(it) },
        onSetDueDate = { task, date -> viewModel.setDueDate(task, date) },
        onSetPriority = { task, priority -> viewModel.setPriority(task, priority) },
        onAddTask = { title, date, priority -> viewModel.addTask(title, date, priority) }
    )
}