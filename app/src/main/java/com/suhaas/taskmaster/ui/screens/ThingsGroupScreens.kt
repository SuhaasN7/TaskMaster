package com.suhaas.taskmaster.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.audio.LocalFeedbackManager
import com.suhaas.taskmaster.audio.SoundCue
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.ui.components.AnimatedIconButton
import com.suhaas.taskmaster.ui.components.AreaProjectEditorDialog
import com.suhaas.taskmaster.ui.components.DailySummaryStatsCard
import com.suhaas.taskmaster.ui.components.DragHit
import com.suhaas.taskmaster.ui.components.EntityGlyph
import com.suhaas.taskmaster.ui.components.TaskListSection
import com.suhaas.taskmaster.ui.components.TaskMasterMenuItem
import com.suhaas.taskmaster.ui.components.containerVerticalDragToReorder
import com.suhaas.taskmaster.ui.components.containsPoint
import com.suhaas.taskmaster.ui.components.resolvedColor
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import kotlinx.coroutines.delay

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
    val projects by viewModel.activeProjects.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Someday",
        titleIcon = TaskMasterIcons.Archive,
        titleIconTint = Things3SomedayAmber,
        tasks = tasks,
        areas = areas,
        projects = projects,
        headingsProvider = viewModel::headingsForProject,
        onCreateArea = { title, cb -> viewModel.addArea(title, onCreated = cb) },
        onCreateProject = { title, areaId, cb -> viewModel.addProject(title, areaId, onCreated = cb) },
        onReorderTasks = viewModel::reorderTasks,
        onBulkMoveToToday = viewModel::bulkMoveToToday,
        onBulkAssignAreaProject = viewModel::bulkAssignAreaProject,
        onBulkSetPriority = viewModel::bulkSetPriority,
        onBulkDelete = viewModel::bulkDeleteTasks,
        defaultBucket = ScheduleBucket.SOMEDAY,
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        onAddTask = viewModel::addTaskDraft
    )
}

@Composable
fun LogbookScreen(
    onMenuClick: () -> Unit,
    onOpenProject: (Long) -> Unit,
    onOpenTask: (Task) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.logbookTasks.collectAsStateWithLifecycle()
    val dailyStats by viewModel.dailyFocusStats.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val activeProjects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val completedProjects by viewModel.completedProjects.collectAsStateWithLifecycle()
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()

    TaskListScreen(
        title = "Logbook",
        titleIcon = TaskMasterIcons.MenuBook,
        titleIconTint = Things3LogbookGreen,
        tasks = tasks,
        areas = areas,
        projects = activeProjects,
        allowAdd = false,
        showListWhenEmpty = true,
        onBulkMoveToToday = viewModel::bulkMoveToToday,
        onBulkAssignAreaProject = viewModel::bulkAssignAreaProject,
        onBulkSetPriority = viewModel::bulkSetPriority,
        onBulkDelete = viewModel::bulkDeleteTasks,
        headerContent = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DailySummaryStatsCard(
                    stats = dailyStats,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
                if (completedProjects.isNotEmpty()) {
                    Text(
                        text = "Completed Projects",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                    )
                    completedProjects.forEach { project ->
                        val projectTasks = allTasks.filter { it.projectId == project.id }
                        CompletedProjectCard(
                            project = project,
                            taskCount = projectTasks.size,
                            onOpen = { onOpenProject(project.id) },
                            onReopen = { viewModel.toggleProjectComplete(project) }
                        )
                    }
                    if (tasks.isNotEmpty()) {
                        Text(
                            text = "Completed To-Dos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                        )
                    }
                }
            }
        },
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        onAddTask = {}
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
    val projects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()

    val area = areas.find { it.id == areaId }
    val areaProjects = remember(projects, areaId) {
        projects.filter { it.areaId == areaId }
    }
    val directTasks = remember(allTasks, areaId) {
        allTasks.filter { it.areaId == areaId && it.projectId == null }
    }

    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var showEditAreaDialog by remember { mutableStateOf(false) }
    var showDeleteAreaDialog by remember { mutableStateOf(false) }

    TaskListScreen(
        title = area?.title ?: "Area",
        titleIcon = TaskMasterIcons.Folder,
        titleEmoji = area?.iconName,
        titleIconTint = area?.resolvedColor() ?: Things3AnytimeTeal,
        tasks = directTasks,
        areas = areas,
        projects = projects,
        headingsProvider = viewModel::headingsForProject,
        onCreateArea = { title, cb -> viewModel.addArea(title, onCreated = cb) },
        onCreateProject = { title, areaId, cb -> viewModel.addProject(title, areaId, onCreated = cb) },
        onReorderTasks = viewModel::reorderTasks,
        onBulkMoveToToday = viewModel::bulkMoveToToday,
        onBulkAssignAreaProject = viewModel::bulkAssignAreaProject,
        onBulkSetPriority = viewModel::bulkSetPriority,
        onBulkDelete = viewModel::bulkDeleteTasks,
        defaultBucket = ScheduleBucket.ANYTIME,
        defaultAreaId = areaId,
        showBelongsToBadge = false,
        showListWhenEmpty = areaProjects.isNotEmpty(),
        onMenuClick = onMenuClick,
        onTaskClick = onOpenTask,
        onToggleComplete = viewModel::toggleComplete,
        onDeleteTask = viewModel::deleteTask,
        onSetPriority = viewModel::setPriority,
        onStartTaskFocus = onStartTaskFocus,
        onOpenFocusTimer = onOpenFocusTimer,
        extraOverflowMenuItems = { dismiss ->
            if (area != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                TaskMasterMenuItem(
                    text = "Customize Area",
                    icon = TaskMasterIcons.Edit,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = {
                        dismiss()
                        showEditAreaDialog = true
                    }
                )
                TaskMasterMenuItem(
                    text = "Delete Area",
                    icon = TaskMasterIcons.Delete,
                    iconTint = PriorityHighColor,
                    textColor = PriorityHighColor,
                    onClick = {
                        dismiss()
                        showDeleteAreaDialog = true
                    }
                )
            }
        },
        headerContent = {
            var localProjects by remember { mutableStateOf(areaProjects) }
            var draggedProjectId by remember { mutableStateOf<Long?>(null) }
            var projectDragOffsetY by remember { mutableFloatStateOf(0f) }
            val projectRects = remember { mutableStateMapOf<Long, Rect>() }
            val haptic = LocalHapticFeedback.current
            val feedbackManager = LocalFeedbackManager.current
            val handleZonePx = with(LocalDensity.current) { 52.dp.toPx() }

            LaunchedEffect(areaProjects) {
                if (draggedProjectId == null) {
                    localProjects = areaProjects
                }
            }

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
                        Icon(TaskMasterIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Project")
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .containerVerticalDragToReorder(
                            enabled = localProjects.size > 1,
                            findItemAt = { pos ->
                                val hit = localProjects.firstOrNull { proj ->
                                    projectRects[proj.id]?.containsPoint(pos) == true
                                } ?: return@containerVerticalDragToReorder null
                                val rect = projectRects[hit.id]!!
                                DragHit(
                                    id = hit.id,
                                    isDirectHandle = pos.x >= rect.right - handleZonePx
                                )
                            },
                            onDragStart = { id, _ ->
                                feedbackManager.playCue(SoundCue.DRAG_PICKUP)
                                draggedProjectId = id
                                projectDragOffsetY = 0f
                            },
                            onDrag = { deltaY, _ ->
                                val activeId = draggedProjectId ?: return@containerVerticalDragToReorder
                                projectDragOffsetY += deltaY
                                val idx = localProjects.indexOfFirst { it.id == activeId }
                                val activeRect = projectRects[activeId] ?: return@containerVerticalDragToReorder
                                val centerY = activeRect.center.y + projectDragOffsetY
                                if (projectDragOffsetY > 0f && idx in 0 until localProjects.lastIndex) {
                                    val nextId = localProjects[idx + 1].id
                                    val nextRect = projectRects[nextId]
                                    if (nextRect != null && centerY > nextRect.center.y) {
                                        val spacing = (nextRect.top - activeRect.bottom).coerceAtLeast(0f)
                                        val mutable = localProjects.toMutableList()
                                        val moved = mutable.removeAt(idx)
                                        mutable.add(idx + 1, moved)
                                        localProjects = mutable
                                        projectDragOffsetY -= (nextRect.height + spacing)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                } else if (projectDragOffsetY < 0f && idx > 0) {
                                    val prevId = localProjects[idx - 1].id
                                    val prevRect = projectRects[prevId]
                                    if (prevRect != null && centerY < prevRect.center.y) {
                                        val shift = (activeRect.top - prevRect.top).coerceAtLeast(prevRect.height)
                                        val mutable = localProjects.toMutableList()
                                        val moved = mutable.removeAt(idx)
                                        mutable.add(idx - 1, moved)
                                        localProjects = mutable
                                        projectDragOffsetY += shift
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onDragEnd = {
                                val finalOrder = localProjects
                                draggedProjectId = null
                                projectDragOffsetY = 0f
                                if (finalOrder.map { it.id } != areaProjects.map { it.id }) {
                                    viewModel.reorderProjects(finalOrder)
                                }
                            },
                            onDragCancel = {
                                draggedProjectId = null
                                projectDragOffsetY = 0f
                                localProjects = areaProjects
                            }
                        )
                ) {
                    localProjects.forEach { project ->
                        val projectTasks = allTasks.filter { it.projectId == project.id }
                        val isDraggingProj = draggedProjectId == project.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDraggingProj) 20f else 0f)
                                .onGloballyPositioned { coords ->
                                    projectRects[project.id] = coords.boundsInParent()
                                }
                        ) {
                            ProjectSummaryCard(
                                project = project,
                                tasks = projectTasks,
                                showDragHandle = localProjects.size > 1,
                                isDragging = isDraggingProj,
                                onClick = { onOpenProject(project.id) },
                                modifier = Modifier.graphicsLayer {
                                    translationY = if (isDraggingProj) projectDragOffsetY else 0f
                                    scaleX = if (isDraggingProj) 1.02f else 1f
                                    scaleY = if (isDraggingProj) 1.02f else 1f
                                }
                            )
                        }
                    }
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
        onAddTask = { draft ->
            viewModel.addTaskDraft(
                draft.copy(
                    scheduleBucket = if (draft.scheduleBucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else draft.scheduleBucket,
                    areaId = draft.areaId ?: areaId
                )
            )
        }
    )

    if (showCreateProjectDialog) {
        AreaProjectEditorDialog(
            dialogTitle = "New Project",
            fieldLabel = "Project title",
            confirmLabel = "Create",
            onDismiss = { showCreateProjectDialog = false },
            onConfirm = { title, colorHex, emoji ->
                viewModel.addProject(
                    title = title,
                    areaId = areaId,
                    colorHex = colorHex,
                    iconName = emoji
                )
                showCreateProjectDialog = false
            }
        )
    }

    if (showEditAreaDialog && area != null) {
        AreaProjectEditorDialog(
            dialogTitle = "Customize Area",
            fieldLabel = "Area name",
            initialTitle = area.title,
            initialColorHex = area.colorHex,
            initialEmoji = area.iconName,
            confirmLabel = "Save",
            onDismiss = { showEditAreaDialog = false },
            onConfirm = { title, colorHex, emoji ->
                viewModel.updateArea(
                    area.copy(
                        title = title,
                        colorHex = colorHex,
                        iconName = emoji,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                showEditAreaDialog = false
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
    val allProjects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProjects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()
    val headings by viewModel.headingsForProject(projectId).collectAsStateWithLifecycle(initialValue = emptyList())

    val project = allProjects.find { it.id == projectId }
    val isProjectCompleted = project?.status == TaskStatus.COMPLETED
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
    var showEditProjectDialog by remember { mutableStateOf(false) }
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
        titleIcon = TaskMasterIcons.ViewAgenda,
        titleEmoji = project?.iconName,
        titleIconTint = project?.resolvedColor() ?: Things3Blue,
        tasks = projectTasks,
        areas = areas,
        projects = activeProjects,
        headingsProvider = viewModel::headingsForProject,
        onCreateArea = { title, cb -> viewModel.addArea(title, onCreated = cb) },
        onCreateProject = { title, areaId, cb -> viewModel.addProject(title, areaId, onCreated = cb) },
        onReorderTasks = viewModel::reorderTasks,
        onBulkMoveToToday = viewModel::bulkMoveToToday,
        onBulkAssignAreaProject = viewModel::bulkAssignAreaProject,
        onBulkSetPriority = viewModel::bulkSetPriority,
        onBulkDelete = viewModel::bulkDeleteTasks,
        allowAdd = !isProjectCompleted,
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
        extraOverflowMenuItems = { dismiss ->
            if (project != null) {
                val isCompleted = project.status == TaskStatus.COMPLETED
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                TaskMasterMenuItem(
                    text = "Customize Project",
                    icon = TaskMasterIcons.Edit,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = {
                        dismiss()
                        showEditProjectDialog = true
                    }
                )
                TaskMasterMenuItem(
                    text = if (isCompleted) "Reopen Project" else "Complete Project",
                    icon = TaskMasterIcons.CheckCircle,
                    iconTint = Things3LogbookGreen,
                    onClick = {
                        dismiss()
                        lastFlushedNotes = projectNotes
                        viewModel.toggleProjectComplete(project.copy(notes = projectNotes))
                    }
                )
                TaskMasterMenuItem(
                    text = "Delete Project",
                    icon = TaskMasterIcons.Delete,
                    iconTint = PriorityHighColor,
                    textColor = PriorityHighColor,
                    onClick = {
                        dismiss()
                        showDeleteProjectDialog = true
                    }
                )
            }
        },
        headerContent = {
            if (project != null) {
                val isEInk = LocalIsEInkTheme.current
                val doneAccent = if (isEInk) MaterialTheme.colorScheme.primary else Things3LogbookGreen
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    AnimatedVisibility(
                        visible = isProjectCompleted,
                        enter = expandVertically(TaskMasterMotion.emphasizedTween(220)) + fadeIn(),
                        exit = shrinkVertically(TaskMasterMotion.emphasizedTween(160)) + fadeOut()
                    ) {
                        Surface(
                            color = if (isEInk) MaterialTheme.colorScheme.surface else doneAccent.copy(alpha = 0.11f),
                            shape = RoundedCornerShape(14.dp),
                            border = if (isEInk) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = TaskMasterIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = doneAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Project completed · archived in Logbook",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        lastFlushedNotes = projectNotes
                                        viewModel.toggleProjectComplete(project.copy(notes = projectNotes))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("Reopen", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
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
                        if (!isProjectCompleted) {
                            TextButton(onClick = { showCreateHeadingDialog = true }) {
                                Icon(TaskMasterIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Heading")
                            }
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
        sectionsProvider = { filteredTasks ->
            val ungrouped = filteredTasks.filter { task ->
                task.headingId == null || headings.none { it.id == task.headingId }
            }
            buildList {
                if (ungrouped.isNotEmpty() || headings.isEmpty()) {
                    add(
                        TaskListSection(
                            id = "project_${projectId}_ungrouped",
                            tasks = ungrouped,
                            onReorderSection = viewModel::reorderTasks
                        )
                    )
                }
                headings.forEach { heading ->
                    val headingTasks = filteredTasks.filter { it.headingId == heading.id }
                    add(
                        TaskListSection(
                            id = "project_heading_${heading.id}",
                            tasks = headingTasks,
                            onReorderSection = viewModel::reorderTasks,
                            header = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
                                ) {
                                    Text(
                                        text = heading.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = project?.resolvedColor() ?: Things3Blue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AnimatedIconButton(
                                        onClick = { viewModel.deleteHeading(heading) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = TaskMasterIcons.Close,
                                            contentDescription = "Delete heading",
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        )
                    )
                }
            }
        },
        onAddTask = { draft ->
            viewModel.addTaskDraft(
                draft.copy(
                    scheduleBucket = if (draft.scheduleBucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else draft.scheduleBucket,
                    areaId = draft.areaId ?: project?.areaId,
                    projectId = draft.projectId ?: projectId
                )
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

    if (showEditProjectDialog && project != null) {
        AreaProjectEditorDialog(
            dialogTitle = "Customize Project",
            fieldLabel = "Project title",
            initialTitle = project.title,
            initialColorHex = project.colorHex,
            initialEmoji = project.iconName,
            confirmLabel = "Save",
            onDismiss = { showEditProjectDialog = false },
            onConfirm = { title, colorHex, emoji ->
                viewModel.updateProject(
                    project.copy(
                        title = title,
                        colorHex = colorHex,
                        iconName = emoji,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                showEditProjectDialog = false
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
private fun CompletedProjectCard(
    project: Project,
    taskCount: Int,
    onOpen: () -> Unit,
    onReopen: () -> Unit
) {
    val isEInk = LocalIsEInkTheme.current
    val accent = if (isEInk) MaterialTheme.colorScheme.primary else Things3LogbookGreen
    val reopenTint = if (isEInk) MaterialTheme.colorScheme.primary else Things3Blue

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = if (isEInk) 0.dp else 1.5.dp,
        border = if (isEInk) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = TaskMasterIcons.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!project.iconName.isNullOrBlank()) "${project.iconName} ${project.title}" else project.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.LineThrough,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (taskCount > 0) {
                    Text(
                        text = "$taskCount ${if (taskCount == 1) "to-do" else "to-dos"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(reopenTint.copy(alpha = 0.11f))
                    .clickable(onClick = onReopen)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = TaskMasterIcons.Restore,
                    contentDescription = "Reopen project",
                    tint = reopenTint,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Reopen",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = reopenTint
                )
            }
        }
    }
}

@Composable
private fun ProjectSummaryCard(
    project: Project,
    tasks: List<Task>,
    showDragHandle: Boolean = false,
    isDragging: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = tasks.size
    val completed = tasks.count { it.isCompleted }
    val progress = if (total > 0) completed.toFloat() / total.toFloat() else 0f
    val accent = project.resolvedColor()

    Surface(
        color = if (isDragging) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (!project.iconName.isNullOrBlank()) {
                EntityGlyph(
                    emoji = project.iconName,
                    fallbackIcon = TaskMasterIcons.ViewAgenda,
                    tint = accent,
                    size = 16.dp,
                    badgeSize = 26.dp
                )
            } else {
                ProjectProgressRing(progress = progress, accentColor = accent, modifier = Modifier.size(18.dp))
            }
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
            if (showDragHandle) {
                Spacer(Modifier.width(6.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = TaskMasterIcons.DragHandle,
                        contentDescription = "Reorder project",
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectProgressRing(
    progress: Float,
    accentColor: Color = Things3Blue,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = TaskMasterMotion.emphasizedTween(300),
        label = "projectProgress"
    )
    val trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
    val fillColor = accentColor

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
