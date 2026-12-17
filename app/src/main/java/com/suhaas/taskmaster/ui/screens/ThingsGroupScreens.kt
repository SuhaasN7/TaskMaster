package com.suhaas.taskmaster.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.ui.components.AnimatedIconButton
import com.suhaas.taskmaster.ui.components.SwipeableTaskRow
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import kotlinx.coroutines.delay

@Composable
fun AnytimeScreen(
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.anytimeTasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Anytime",
        titleIcon = Icons.Default.Layers,
        titleIconTint = Things3AnytimeTeal,
        tasks = tasks,
        areas = areas,
        projects = projects,
        defaultBucket = ScheduleBucket.ANYTIME,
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

@Composable
fun SomedayScreen(
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.somedayTasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Someday",
        titleIcon = Icons.Default.Archive,
        titleIconTint = Things3SomedayAmber,
        tasks = tasks,
        areas = areas,
        projects = projects,
        defaultBucket = ScheduleBucket.SOMEDAY,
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

@Composable
fun LogbookScreen(
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.logbookTasks.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Logbook",
        titleIcon = Icons.AutoMirrored.Filled.MenuBook,
        titleIconTint = Things3LogbookGreen,
        tasks = tasks,
        allowAdd = false,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        onAddTask = { _, _, _, _, _, _, _ -> }
    )
}

@Composable
fun AreaScreen(
    areaId: Long,
    onMenuClick: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    onNavigateInbox: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()

    val area = areas.find { it.id == areaId }
    val areaProjects = remember(projects, areaId) {
        projects.filter { it.areaId == areaId }
    }
    val directTasks = remember(allTasks, areaId) {
        allTasks.filter { it.areaId == areaId && it.projectId == null }
    }

    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var showDeleteAreaDialog by remember { mutableStateOf(false) }

    TaskListScreen(
        title = area?.title ?: "Area",
        titleIcon = Icons.Default.Folder,
        titleIconTint = Things3AnytimeTeal,
        tasks = directTasks,
        areas = areas,
        projects = projects,
        defaultBucket = ScheduleBucket.ANYTIME,
        defaultAreaId = areaId,
        showBelongsToBadge = false,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        extraTopBarActions = {
            if (area != null) {
                AnimatedIconButton(
                    onClick = { showDeleteAreaDialog = true }
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete area")
                }
            }
        },
        headerContent = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Projects",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    TextButton(onClick = { showCreateProjectDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Project")
                    }
                }
                areaProjects.forEach { project ->
                    val projectTasks = allTasks.filter { it.projectId == project.id }
                    ProjectSummaryCard(
                        project = project,
                        tasks = projectTasks,
                        onClick = { onOpenProject(project.id) }
                    )
                }
                if (directTasks.isNotEmpty()) {
                    Text(
                        text = "To-Dos",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        },
        onAddTask = { title, notes, scheduledEpochDay, priority, bucket, targetAreaId, targetProjectId ->
            viewModel.addTask(
                title = title,
                notes = notes,
                scheduledDateEpochDay = scheduledEpochDay,
                priority = priority,
                scheduleBucket = if (bucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else bucket,
                areaId = targetAreaId ?: areaId,
                projectId = targetProjectId
            )
        }
    )

    if (showCreateProjectDialog) {
        CreateNamedEntityDialog(
            dialogTitle = "New Project",
            fieldLabel = "Project title",
            onDismiss = { showCreateProjectDialog = false },
            onConfirm = { title ->
                viewModel.addProject(title = title, areaId = areaId)
                showCreateProjectDialog = false
            }
        )
    }

    if (showDeleteAreaDialog && area != null) {
        ConfirmDeleteDialog(
            title = "Delete \"${area.title}\"?",
            message = "This area will be permanently removed. Any projects and to-dos inside it will remain unassigned.",
            onDismiss = { showDeleteAreaDialog = false },
            onConfirm = {
                showDeleteAreaDialog = false
                viewModel.deleteArea(area)
                onNavigateInbox()
            }
        )
    }
}

@Composable
fun ProjectScreen(
    projectId: Long,
    onMenuClick: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    onNavigateInbox: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()
    val headings by viewModel.headingsForProject(projectId).collectAsStateWithLifecycle(initialValue = emptyList())

    val project = projects.find { it.id == projectId }
    val projectTasks = remember(allTasks, projectId) {
        allTasks.filter { it.projectId == projectId }
    }
    val latestProject by rememberUpdatedState(project)
    var projectNotes by remember(project?.id) {
        mutableStateOf(project?.notes.orEmpty())
    }
    val latestProjectNotes by rememberUpdatedState(projectNotes)
    var lastFlushedNotes by remember(project?.id) {
        mutableStateOf(project?.notes.orEmpty())
    }
    var isDeletingProject by remember(project?.id) { mutableStateOf(false) }
    var showCreateHeadingDialog by remember { mutableStateOf(false) }
    var showDeleteProjectDialog by remember { mutableStateOf(false) }

    fun flushProjectNotesIfNeeded() {
        if (isDeletingProject) return
        val current = latestProject ?: return
        val draft = latestProjectNotes
        if (draft != lastFlushedNotes) {
            lastFlushedNotes = draft
            viewModel.updateProject(current.copy(notes = draft))
        }
    }

    LaunchedEffect(project?.id, projectNotes) {
        if (latestProject == null || projectNotes == lastFlushedNotes) return@LaunchedEffect
        delay(400L)
        flushProjectNotesIfNeeded()
    }

    DisposableEffect(project?.id) {
        onDispose {
            flushProjectNotesIfNeeded()
        }
    }

    val totalCount = projectTasks.size
    val completedCount = projectTasks.count { it.isCompleted }
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    TaskListScreen(
        title = project?.title ?: "Project",
        titleIcon = Icons.Default.ViewAgenda,
        titleIconTint = Things3Blue,
        tasks = projectTasks,
        areas = areas,
        projects = projects,
        defaultBucket = ScheduleBucket.ANYTIME,
        defaultAreaId = project?.areaId,
        defaultProjectId = projectId,
        showBelongsToBadge = false,
        showListWhenEmpty = headings.isNotEmpty(),
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        extraTopBarActions = {
            if (project != null) {
                AnimatedIconButton(
                    onClick = {
                        lastFlushedNotes = projectNotes
                        viewModel.toggleProjectComplete(project.copy(notes = projectNotes))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Complete project",
                        tint = if (project.status == TaskStatus.COMPLETED) Things3LogbookGreen else MaterialTheme.colorScheme.secondary
                    )
                }
                AnimatedIconButton(
                    onClick = { showDeleteProjectDialog = true }
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete project")
                }
            }
        },
        headerContent = {
            if (project != null) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProjectProgressRing(progress = progress, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (totalCount == 0) "No to-dos yet" else "$completedCount of $totalCount completed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showCreateHeadingDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Heading")
                        }
                    }
                    OutlinedTextField(
                        value = projectNotes,
                        onValueChange = { projectNotes = it },
                        placeholder = { Text("Project notes...") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        customListContent = { filteredTasks ->
            val ungrouped = filteredTasks.filter { task ->
                task.headingId == null || headings.none { it.id == task.headingId }
            }
            items(
                items = ungrouped,
                key = { it.id },
                contentType = { "task" }
            ) { task ->
                SwipeableTaskRow(
                    task = task,
                    showBelongsToBadge = false,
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

            headings.forEach { heading ->
                val headingTasks = filteredTasks.filter { it.headingId == heading.id }
                item(key = "heading_${heading.id}", contentType = "header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
                    ) {
                        Text(
                            text = heading.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Things3Blue,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedIconButton(
                            onClick = { viewModel.deleteHeading(heading) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Delete heading",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                items(
                    items = headingTasks,
                    key = { it.id },
                    contentType = { "task" }
                ) { task ->
                    SwipeableTaskRow(
                        task = task,
                        showBelongsToBadge = false,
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
        },
        onAddTask = { title, notes, scheduledEpochDay, priority, bucket, targetAreaId, targetProjectId ->
            viewModel.addTask(
                title = title,
                notes = notes,
                scheduledDateEpochDay = scheduledEpochDay,
                priority = priority,
                scheduleBucket = if (bucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else bucket,
                areaId = targetAreaId ?: project?.areaId,
                projectId = targetProjectId ?: projectId
            )
        }
    )

    if (showCreateHeadingDialog) {
        CreateNamedEntityDialog(
            dialogTitle = "New Heading",
            fieldLabel = "Heading title",
            onDismiss = { showCreateHeadingDialog = false },
            onConfirm = { title ->
                viewModel.addHeading(projectId = projectId, title = title)
                showCreateHeadingDialog = false
            }
        )
    }

    if (showDeleteProjectDialog && project != null) {
        ConfirmDeleteDialog(
            title = "Delete \"${project.title}\"?",
            message = "This project and its headings will be permanently removed. Its to-dos will remain available without a project.",
            onDismiss = { showDeleteProjectDialog = false },
            onConfirm = {
                showDeleteProjectDialog = false
                isDeletingProject = true
                viewModel.deleteProject(project)
                onNavigateInbox()
            }
        )
    }
}

@Composable
private fun ProjectSummaryCard(
    project: Project,
    tasks: List<Task>,
    onClick: () -> Unit
) {
    val total = tasks.size
    val completed = tasks.count { it.isCompleted }
    val progress = if (total > 0) completed.toFloat() / total.toFloat() else 0f

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            ProjectProgressRing(progress = progress, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = project.title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$completed/$total",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
fun ProjectProgressRing(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = TaskMasterMotion.emphasizedTween(300),
        label = "projectProgress"
    )
    val trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
    val fillColor = Things3Blue

    Canvas(modifier = modifier) {
        val stroke = 2.5.dp.toPx()
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        if (animatedProgress > 0f) {
            drawArc(
                color = fillColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun CreateNamedEntityDialog(
    dialogTitle: String,
    fieldLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(fieldLabel) },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name) },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = PriorityHighColor)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
