package com.suhaas.taskmaster.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun UpcomingScreen(
    onMenuClick: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.upcomingTasks.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Upcoming",
        tasks = tasks,
        onMenuClick = onMenuClick,
        onToggleComplete = { viewModel.toggleComplete(it) },
        onDeleteTask = { viewModel.deleteTask(it) },
        onSetDueDate = { task, date -> viewModel.setDueDate(task, date) },
        onAddTask = { title, date -> viewModel.addTask(title, date) }
    )
}