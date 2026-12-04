package com.suhaas.taskmaster.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun TodayScreen(
    onMenuClick: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.todayTasks.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Today",
        tasks = tasks,
        onMenuClick = onMenuClick,
        onToggleComplete = { viewModel.toggleComplete(it) },
        onDeleteTask = { viewModel.deleteTask(it) },
        onSetDueDate = { task, date -> viewModel.setDueDate(task, date) },
        onSetPriority = { task, priority -> viewModel.setPriority(task, priority) },
        onAddTask = { title, date, priority -> viewModel.addTask(title, date, priority) }
    )
}