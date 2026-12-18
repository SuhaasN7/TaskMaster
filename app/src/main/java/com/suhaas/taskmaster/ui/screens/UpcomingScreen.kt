package com.suhaas.taskmaster.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.SwipeableTaskRow
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import java.time.LocalDate

@Composable
fun UpcomingScreen(
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.upcomingTasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Upcoming",
        titleIcon = Icons.Rounded.DateRange,
        titleIconTint = PriorityHighColor,
        tasks = tasks,
        areas = areas,
        projects = projects,
        headingsProvider = viewModel::headingsForProject,
        defaultBucket = ScheduleBucket.SCHEDULED,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        onAddTask = { draft ->
            val tomorrowEpochDay = LocalDate.now().plusDays(1).toEpochDay()
            viewModel.addTaskDraft(
                draft.copy(
                    scheduledDateEpochDay = draft.scheduledDateEpochDay ?: tomorrowEpochDay,
                    scheduleBucket = if (draft.scheduledDateEpochDay == null) ScheduleBucket.SCHEDULED else draft.scheduleBucket
                )
            )
        },
        customListContent = { filteredTasks ->
            val grouped = filteredTasks.groupBy { it.scheduledDateEpochDay }
            grouped.forEach { (epochDay, dayTasks) ->
                if (epochDay != null) {
                    item(key = "upcoming_day_$epochDay", contentType = "header") {
                        Text(
                            text = formatUpcomingHeader(epochDay),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .animateItem()
                                .padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
                        )
                    }
                }
                items(
                    items = dayTasks,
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
