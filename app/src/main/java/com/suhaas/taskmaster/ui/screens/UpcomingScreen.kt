package com.suhaas.taskmaster.ui.screens

import androidx.compose.foundation.layout.padding
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.TaskListSection
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import kotlinx.coroutines.delay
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
    val todayEpochDay by viewModel.currentEpochDay.collectAsStateWithLifecycle()
    val currentTimeMillis by viewModel.currentTimeMillis.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        while (true) {
            viewModel.refreshCurrentTime()
            delay(30_000L)
        }
    }

    val todayDate = LocalDate.ofEpochDay(todayEpochDay)

    TaskListScreen(
        title = "Upcoming",
        titleIcon = TaskMasterIcons.DateRange,
        titleIconTint = PriorityHighColor,
        tasks = tasks,
        areas = areas,
        projects = projects,
        tags = tags,
        headingsProvider = viewModel::headingsForProject,
        onCreateArea = { title, cb -> viewModel.addArea(title, onCreated = cb) },
        onCreateProject = { title, areaId, cb -> viewModel.addProject(title, areaId, onCreated = cb) },
        defaultBucket = ScheduleBucket.SCHEDULED,
        onBulkMoveToToday = viewModel::bulkMoveToToday,
        onBulkAssignAreaProject = viewModel::bulkAssignAreaProject,
        onBulkSetPriority = viewModel::bulkSetPriority,
        onBulkDelete = viewModel::bulkDeleteTasks,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        onAddTask = { draft ->
            val tomorrowEpochDay = todayDate.plusDays(1).toEpochDay()
            viewModel.addTaskDraft(
                draft.copy(
                    scheduledDateEpochDay = draft.scheduledDateEpochDay ?: tomorrowEpochDay,
                    scheduleBucket = if (draft.scheduledDateEpochDay == null) ScheduleBucket.SCHEDULED else draft.scheduleBucket
                )
            )
        },
        sectionsProvider = { filteredTasks ->
            // Read currentTimeMillis so day-grouping stays synced with live clock updates
            val grouped = currentTimeMillis.let {
                filteredTasks.groupBy { task ->
                    viewModel.upcomingEpochDayFor(task) ?: task.scheduledDateEpochDay
                }
            }
            grouped.map { (epochDay, dayTasks) ->
                TaskListSection(
                    id = "upcoming_day_${epochDay ?: "none"}",
                    tasks = dayTasks,
                    onReorderSection = viewModel::reorderTasks,
                    header = if (epochDay != null) {
                        {
                            Text(
                                text = formatUpcomingHeader(epochDay, today = todayDate),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
    )
}
