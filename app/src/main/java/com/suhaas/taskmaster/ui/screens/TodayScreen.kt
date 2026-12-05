package com.suhaas.taskmaster.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.SwipeableTaskRow
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3EveningIndigo
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import java.time.LocalDate

@Composable
fun TodayScreen(
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val todayTasks by viewModel.todayTasks.collectAsStateWithLifecycle()
    val eveningTasks by viewModel.eveningTasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()

    val combinedTasks = remember(todayTasks, eveningTasks) { todayTasks + eveningTasks }

    TaskListScreen(
        title = "Today",
        titleIcon = Icons.Default.Star,
        titleIconTint = Things3TodayYellow,
        tasks = combinedTasks,
        areas = areas,
        projects = projects,
        defaultBucket = ScheduleBucket.TODAY,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        onAddTask = { title, notes, dueDate, priority, bucket, areaId, projectId ->
            val resolvedDate = dueDate ?: if (bucket == ScheduleBucket.TODAY || bucket == ScheduleBucket.EVENING) {
                LocalDate.now().toEpochDay().let { epochDay ->
                    LocalDate.ofEpochDay(epochDay).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
            } else null
            viewModel.addTask(
                title = title,
                notes = notes,
                dueDate = resolvedDate,
                priority = priority,
                scheduleBucket = bucket,
                areaId = areaId,
                projectId = projectId
            )
        },
        customListContent = { filteredTasks ->
            val dayItems = filteredTasks.filter { it.scheduleBucket != ScheduleBucket.EVENING }
            val eveningItems = filteredTasks.filter { it.scheduleBucket == ScheduleBucket.EVENING }

            items(
                items = dayItems,
                key = { it.id },
                contentType = { "task" }
            ) { task ->
                SwipeableTaskRow(
                    task = task,
                    onTaskClick = { onOpenTask(task) },
                    onToggleComplete = { viewModel.toggleComplete(task) },
                    onSelectPriority = { priority -> viewModel.setPriority(task, priority) },
                    onStartFocus = { onStartTaskFocus(task) },
                    onDelete = { viewModel.deleteTask(task) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = TaskMasterMotion.emphasizedTween(220),
                        placementSpec = TaskMasterMotion.ItemPlacementSpring,
                        fadeOutSpec = TaskMasterMotion.emphasizedTween(180)
                    )
                )
            }

            if (eveningItems.isNotEmpty()) {
                item(key = "evening_header", contentType = "header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .animateItem()
                            .padding(top = 18.dp, bottom = 6.dp, start = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightsStay,
                            contentDescription = null,
                            tint = Things3EveningIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "This Evening",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Things3EveningIndigo
                        )
                    }
                }
                items(
                    items = eveningItems,
                    key = { it.id },
                    contentType = { "task" }
                ) { task ->
                    SwipeableTaskRow(
                        task = task,
                        onTaskClick = { onOpenTask(task) },
                        onToggleComplete = { viewModel.toggleComplete(task) },
                        onSelectPriority = { priority -> viewModel.setPriority(task, priority) },
                        onStartFocus = { onStartTaskFocus(task) },
                        onDelete = { viewModel.deleteTask(task) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = TaskMasterMotion.emphasizedTween(220),
                            placementSpec = TaskMasterMotion.ItemPlacementSpring,
                            fadeOutSpec = TaskMasterMotion.emphasizedTween(180)
                        )
                    )
                }
            }
        }
    )
}
