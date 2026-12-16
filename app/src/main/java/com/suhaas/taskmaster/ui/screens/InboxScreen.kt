package com.suhaas.taskmaster.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.theme.Things3Blue

@Composable
fun InboxScreen(
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.inboxTasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Inbox",
        titleIcon = Icons.Default.Inbox,
        titleIconTint = Things3Blue,
        tasks = tasks,
        areas = areas,
        projects = projects,
        defaultBucket = ScheduleBucket.INBOX,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        onAddTask = { title, notes, scheduledEpochDay, priority, bucket, areaId, projectId ->
            viewModel.addTask(
                title = title,
                notes = notes,
                scheduledDateEpochDay = scheduledEpochDay,
                priority = priority,
                scheduleBucket = bucket,
                areaId = areaId,
                projectId = projectId
            )
        }
    )
}
