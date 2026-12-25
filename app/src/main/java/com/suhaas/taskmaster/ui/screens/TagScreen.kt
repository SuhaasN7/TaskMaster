package com.suhaas.taskmaster.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.ui.components.TaskMasterMenuItem
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.theme.PriorityHighColor

@Composable
fun TagScreen(
    tagId: Long,
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    onNavigateInbox: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()

    val tag = remember(tags, tagId) { tags.find { it.id == tagId } }
    val taggedTasks = remember(allTasks, tagId) {
        allTasks.filter { task ->
            task.status == TaskStatus.OPEN && task.tags.any { it.id == tagId }
        }
    }

    var showDeleteTagDialog by remember { mutableStateOf(false) }

    TaskListScreen(
        title = tag?.name ?: "Tag",
        titleIcon = TaskMasterIcons.Tag,
        titleIconTint = MaterialTheme.colorScheme.secondary,
        tasks = taggedTasks,
        areas = areas,
        projects = projects,
        tags = tags,
        headingsProvider = viewModel::headingsForProject,
        onCreateArea = { title, cb -> viewModel.addArea(title, onCreated = cb) },
        onCreateProject = { title, areaId, cb -> viewModel.addProject(title, areaId, onCreated = cb) },
        onReorderTasks = viewModel::reorderTasks,
        onBulkMoveToToday = viewModel::bulkMoveToToday,
        onBulkAssignAreaProject = viewModel::bulkAssignAreaProject,
        onBulkSetPriority = viewModel::bulkSetPriority,
        onBulkDelete = viewModel::bulkDeleteTasks,
        defaultBucket = ScheduleBucket.INBOX,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        extraOverflowMenuItems = { dismiss ->
            if (tag != null) {
                TaskMasterMenuItem(
                    text = "Delete Tag",
                    icon = TaskMasterIcons.Delete,
                    iconTint = PriorityHighColor,
                    textColor = PriorityHighColor,
                    onClick = {
                        dismiss()
                        showDeleteTagDialog = true
                    }
                )
            }
        },
        onAddTask = { draft ->
            val withTag = if (tag != null && tag.name !in draft.tagNames) {
                draft.copy(tagNames = draft.tagNames + tag.name)
            } else {
                draft
            }
            viewModel.addTaskDraft(withTag)
        }
    )

    if (showDeleteTagDialog && tag != null) {
        AlertDialog(
            onDismissRequest = { showDeleteTagDialog = false },
            title = { Text("Delete #${tag.name}?") },
            text = { Text("Your tasks will stay untouched — only the tag label will be removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteTagDialog = false
                        viewModel.deleteTag(tag)
                        onNavigateInbox()
                    }
                ) {
                    Text("Delete", color = PriorityHighColor, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteTagDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
