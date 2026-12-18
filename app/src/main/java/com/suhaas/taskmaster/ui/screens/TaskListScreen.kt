package com.suhaas.taskmaster.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.NewTaskDraft
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ProjectHeading
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.AddTaskComposerOverlay
import com.suhaas.taskmaster.ui.components.AnimatedIconButton
import com.suhaas.taskmaster.ui.components.ComposerStage
import com.suhaas.taskmaster.ui.components.DragHit
import com.suhaas.taskmaster.ui.components.PriorityFilterMenu
import com.suhaas.taskmaster.ui.components.RollingCountContent
import com.suhaas.taskmaster.ui.components.SwipeableTaskRow
import com.suhaas.taskmaster.ui.components.TaskListSection
import com.suhaas.taskmaster.ui.components.containerVerticalDragToReorder
import com.suhaas.taskmaster.ui.components.displayColor
import com.suhaas.taskmaster.ui.components.flagIcon
import com.suhaas.taskmaster.ui.components.pressScale
import com.suhaas.taskmaster.ui.theme.LocalAppPreferences
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState?> { null }
val LocalOpenSearch = staticCompositionLocalOf<() -> Unit> { {} }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    title: String,
    tasks: List<Task>,
    onMenuClick: () -> Unit,
    onTaskClick: (Task) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    onSetPriority: (Task, Priority) -> Unit,
    onStartTaskFocus: (Task) -> Unit,
    onOpenFocusTimer: () -> Unit,
    onAddTask: (NewTaskDraft) -> Unit,
    titleIcon: ImageVector? = null,
    titleEmoji: String? = null,
    titleIconTint: Color = MaterialTheme.colorScheme.primary,
    defaultBucket: ScheduleBucket = ScheduleBucket.INBOX,
    defaultAreaId: Long? = null,
    defaultProjectId: Long? = null,
    areas: List<Area> = emptyList(),
    projects: List<Project> = emptyList(),
    headingsProvider: (Long) -> Flow<List<ProjectHeading>> = { flowOf(emptyList()) },
    onCreateArea: (String, (Long) -> Unit) -> Unit = { _, _ -> },
    onCreateProject: (String, Long?, (Long) -> Unit) -> Unit = { _, _, _ -> },
    onReorderTasks: ((List<Task>) -> Unit)? = null,
    showBelongsToBadge: Boolean = true,
    allowAdd: Boolean = true,
    showListWhenEmpty: Boolean = false,
    extraTopBarActions: @Composable RowScope.() -> Unit = {},
    headerContent: @Composable () -> Unit = {},
    sectionsProvider: ((filteredTasks: List<Task>) -> List<TaskListSection>)? = null,
    customListContent: (LazyListScope.(filteredTasks: List<Task>) -> Unit)? = null
) {
    var composerStage by remember { mutableStateOf(ComposerStage.FAB) }
    var selectedPriorityFilter by remember { mutableStateOf<Priority?>(null) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<Task?>(null) }
    val appPrefs = LocalAppPreferences.current
    val openSearch = LocalOpenSearch.current

    val requestDeleteTask: (Task) -> Unit = { task ->
        if (appPrefs.confirmBeforeDelete) {
            pendingDeleteTask = task
        } else {
            onDeleteTask(task)
        }
    }

    val displayedTasks = remember(tasks, selectedPriorityFilter) {
        if (selectedPriorityFilter == null) {
            tasks
        } else {
            tasks.filter { it.priority == selectedPriorityFilter }
        }
    }
    val remainingCount = remember(displayedTasks) {
        displayedTasks.count { !it.isCompleted }
    }

    val backgroundScale by animateFloatAsState(
        targetValue = if (composerStage == ComposerStage.FAB) 1f else 0.96f,
        animationSpec = TaskMasterMotion.emphasizedTween(340),
        label = "composerBgScale"
    )
    val filterIconTint by animateColorAsState(
        targetValue = if (selectedPriorityFilter != null)
            MaterialTheme.colorScheme.primary
        else
            MaterialTheme.colorScheme.onSurface,
        animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast),
        label = "filterIconTint"
    )
    val filterIconRotation by animateFloatAsState(
        targetValue = if (selectedPriorityFilter != null) -12f else 0f,
        animationSpec = TaskMasterMotion.BouncySpringFloat,
        label = "filterIconRotation"
    )

    val snackbarHostState = LocalSnackbarHostState.current

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = backgroundScale
                    scaleY = backgroundScale
                },
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                if (snackbarHostState != null) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (allowAdd) 72.dp else 0.dp)
                    )
                }
            },
            topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!titleEmoji.isNullOrBlank()) {
                            Text(
                                text = titleEmoji,
                                fontSize = 20.sp,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        } else if (titleIcon != null) {
                            Icon(
                                imageVector = titleIcon,
                                contentDescription = null,
                                tint = titleIconTint,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(22.dp)
                            )
                        }
                        AnimatedContent(
                            targetState = title,
                            transitionSpec = {
                                fadeIn(TaskMasterMotion.emphasizedTween(220))
                                    .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(150)))
                            },
                            label = "topBarTitle"
                        ) { screenTitle ->
                            Text(screenTitle)
                        }
                        AnimatedVisibility(
                            visible = remainingCount > 0,
                            enter = scaleIn(TaskMasterMotion.BouncySpringFloat) +
                                fadeIn(TaskMasterMotion.emphasizedTween(180)),
                            exit = scaleOut(TaskMasterMotion.SnappySpringFloat) +
                                fadeOut(TaskMasterMotion.emphasizedTween(140))
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = CircleShape,
                                modifier = Modifier.padding(start = 10.dp)
                            ) {
                                RollingCountContent(
                                    count = remainingCount,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) { count ->
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    AnimatedIconButton(onClick = onMenuClick) {
                        Icon(
                            imageVector = TaskMasterIcons.Menu,
                            contentDescription = "Open menu"
                        )
                    }
                },
                actions = {
                    extraTopBarActions()
                    AnimatedIconButton(onClick = onOpenFocusTimer) {
                        Icon(
                            imageVector = TaskMasterIcons.Timer,
                            contentDescription = "Open Focus Timer"
                        )
                    }
                    Box {
                        FilterActionButton(
                            selectedPriority = selectedPriorityFilter,
                            filterIconTint = filterIconTint,
                            filterIconRotation = filterIconRotation,
                            onClick = { showFilterMenu = true }
                        )
                        PriorityFilterMenu(
                            expanded = showFilterMenu,
                            selectedPriority = selectedPriorityFilter,
                            onSelectPriority = { priority ->
                                selectedPriorityFilter = priority
                                showFilterMenu = false
                            },
                            onDismiss = { showFilterMenu = false }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(vertical = 4.dp)
        ) {
            AnimatedVisibility(
                visible = selectedPriorityFilter != null,
                enter = expandVertically(TaskMasterMotion.emphasizedTween()) +
                    fadeIn(TaskMasterMotion.emphasizedTween()),
                exit = shrinkVertically(TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast)) +
                    fadeOut(TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast)),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                val activePriority = selectedPriorityFilter
                if (activePriority != null) {
                    ActiveFilterChipBar(
                        priority = activePriority,
                        onClear = { selectedPriorityFilter = null }
                    )
                }
            }

            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                headerContent()
            }

            val showEmptyState = displayedTasks.isEmpty() && !showListWhenEmpty
            AnimatedContent(
                targetState = showEmptyState,
                transitionSpec = {
                    fadeIn(TaskMasterMotion.emphasizedTween(240))
                        .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(160)))
                },
                modifier = Modifier.fillMaxSize(),
                label = "taskListOrEmpty"
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyTaskState(
                        filteredPriority = selectedPriorityFilter,
                        onClearFilter = { selectedPriorityFilter = null }
                    )
                } else {
                    val sections = remember(displayedTasks, sectionsProvider, onReorderTasks) {
                        sectionsProvider?.invoke(displayedTasks)
                            ?: listOf(
                                TaskListSection(
                                    id = "default",
                                    tasks = displayedTasks,
                                    onReorderSection = onReorderTasks
                                )
                            )
                    }
                    val lazyListState = rememberLazyListState()
                    var localSectionTasks by remember {
                        mutableStateOf(sections.associate { it.id to it.tasks })
                    }
                    var draggedTaskId by remember { mutableStateOf<Long?>(null) }
                    var draggedSectionId by remember { mutableStateOf<String?>(null) }
                    var dragOffsetY by remember { mutableFloatStateOf(0f) }
                    val haptic = LocalHapticFeedback.current

                    LaunchedEffect(sections) {
                        if (draggedTaskId == null) {
                            localSectionTasks = sections.associate { it.id to it.tasks }
                        }
                    }

                    val hasAnyReorderableSection = remember(sections, customListContent) {
                        customListContent == null && sections.any { it.onReorderSection != null && it.tasks.size > 1 }
                    }

                    val dragContainerModifier = Modifier.containerVerticalDragToReorder(
                        enabled = hasAnyReorderableSection,
                        findItemAt = { downPos ->
                            val adjustedY = downPos.y - lazyListState.layoutInfo.beforeContentPadding
                            val hitInfo = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                adjustedY >= info.offset && adjustedY <= info.offset + info.size
                            } ?: return@containerVerticalDragToReorder null
                            val taskId = hitInfo.key as? Long ?: return@containerVerticalDragToReorder null
                            val owning = sections.firstOrNull { sec ->
                                sec.onReorderSection != null &&
                                    (localSectionTasks[sec.id] ?: sec.tasks).let { list ->
                                        list.size > 1 && list.any { it.id == taskId }
                                    }
                            } ?: return@containerVerticalDragToReorder null
                            DragHit(id = taskId, isDirectHandle = false)
                        },
                        onDragStart = { taskId, _ ->
                            val owning = sections.firstOrNull { sec ->
                                (localSectionTasks[sec.id] ?: sec.tasks).any { it.id == taskId }
                            }
                            if (owning != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggedTaskId = taskId
                                draggedSectionId = owning.id
                                dragOffsetY = 0f
                            }
                        },
                        onDrag = { deltaY, _ ->
                            val activeId = draggedTaskId ?: return@containerVerticalDragToReorder
                            val secId = draggedSectionId ?: return@containerVerticalDragToReorder
                            val currentList = localSectionTasks[secId] ?: return@containerVerticalDragToReorder
                            dragOffsetY += deltaY

                            val visible = lazyListState.layoutInfo.visibleItemsInfo
                            val draggedInfo = visible.firstOrNull { it.key == activeId }
                                ?: return@containerVerticalDragToReorder
                            val curIdx = currentList.indexOfFirst { it.id == activeId }
                            if (curIdx < 0) return@containerVerticalDragToReorder

                            val draggedCenterY = draggedInfo.offset + draggedInfo.size / 2f + dragOffsetY
                            if (dragOffsetY > 0f && curIdx < currentList.lastIndex) {
                                val nextTask = currentList[curIdx + 1]
                                val nextInfo = visible.firstOrNull { it.key == nextTask.id }
                                if (nextInfo != null && draggedCenterY > nextInfo.offset + nextInfo.size / 2f) {
                                    val spacing = (nextInfo.offset - (draggedInfo.offset + draggedInfo.size)).coerceAtLeast(0)
                                    val mutable = currentList.toMutableList()
                                    val moved = mutable.removeAt(curIdx)
                                    mutable.add(curIdx + 1, moved)
                                    localSectionTasks = localSectionTasks + (secId to mutable)
                                    dragOffsetY -= (nextInfo.size + spacing).toFloat()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            } else if (dragOffsetY < 0f && curIdx > 0) {
                                val prevTask = currentList[curIdx - 1]
                                val prevInfo = visible.firstOrNull { it.key == prevTask.id }
                                if (prevInfo != null && draggedCenterY < prevInfo.offset + prevInfo.size / 2f) {
                                    val shift = (draggedInfo.offset - prevInfo.offset).coerceAtLeast(prevInfo.size)
                                    val mutable = currentList.toMutableList()
                                    val moved = mutable.removeAt(curIdx)
                                    mutable.add(curIdx - 1, moved)
                                    localSectionTasks = localSectionTasks + (secId to mutable)
                                    dragOffsetY += shift.toFloat()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        },
                        onDragEnd = {
                            val secId = draggedSectionId
                            val finalOrder = secId?.let { localSectionTasks[it] }
                            val sec = secId?.let { id -> sections.firstOrNull { it.id == id } }
                            draggedTaskId = null
                            draggedSectionId = null
                            dragOffsetY = 0f
                            if (sec != null && finalOrder != null && finalOrder.map { it.id } != sec.tasks.map { it.id }) {
                                sec.onReorderSection?.invoke(finalOrder)
                            }
                        },
                        onDragCancel = {
                            draggedTaskId = null
                            draggedSectionId = null
                            dragOffsetY = 0f
                            localSectionTasks = sections.associate { it.id to it.tasks }
                        }
                    )

                    LazyColumn(
                        state = lazyListState,
                        userScrollEnabled = draggedTaskId == null,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(if (appPrefs.compactTaskRows) 4.dp else 6.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .then(dragContainerModifier)
                    ) {
                        if (customListContent != null) {
                            customListContent(displayedTasks)
                        } else {
                            sections.forEach { section ->
                                val sectionHeader = section.header
                                if (sectionHeader != null) {
                                    item(key = "section_header_${section.id}", contentType = "header") {
                                        Box(modifier = Modifier.animateItem()) {
                                            sectionHeader()
                                        }
                                    }
                                }
                                val sectionTasks = localSectionTasks[section.id] ?: section.tasks
                                items(
                                    items = sectionTasks,
                                    key = { it.id },
                                    contentType = { "task" }
                                ) { task ->
                                    val isDragging = draggedTaskId == task.id
                                    val placementModifier = if (isDragging) {
                                        Modifier
                                    } else {
                                        Modifier.animateItem(
                                            fadeInSpec = TaskMasterMotion.emphasizedTween(220),
                                            placementSpec = TaskMasterMotion.ItemPlacementSpring,
                                            fadeOutSpec = TaskMasterMotion.emphasizedTween(180)
                                        )
                                    }
                                    val dragScale by animateFloatAsState(
                                        targetValue = if (isDragging) 1.015f else 1f,
                                        animationSpec = TaskMasterMotion.emphasizedTween(140),
                                        label = "taskDragScale"
                                    )
                                    Box(
                                        modifier = placementModifier
                                            .zIndex(if (isDragging) 20f else 0f)
                                            .graphicsLayer {
                                                translationY = if (isDragging) dragOffsetY else 0f
                                                scaleX = dragScale
                                                scaleY = dragScale
                                            }
                                    ) {
                                        SwipeableTaskRow(
                                            task = task,
                                            showBelongsToBadge = showBelongsToBadge,
                                            isDragging = isDragging,
                                            onTaskClick = { onTaskClick(task) },
                                            onToggleComplete = { onToggleComplete(task) },
                                            onSelectPriority = { priority -> onSetPriority(task, priority) },
                                            onStartFocus = { onStartTaskFocus(task) },
                                            onDelete = { requestDeleteTask(task) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        AnimatedVisibility(
            visible = composerStage == ComposerStage.FAB,
            enter = fadeIn(TaskMasterMotion.emphasizedTween(220)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = TaskMasterMotion.emphasizedTween(220)
            ),
            exit = fadeOut(TaskMasterMotion.emphasizedTween(130)) + scaleOut(
                targetScale = 0.94f,
                animationSpec = TaskMasterMotion.emphasizedTween(130)
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
        ) {
            val searchInteraction = remember { MutableInteractionSource() }
            val accent = MaterialTheme.colorScheme.primary
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val pillSurface = if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surface
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = if (allowAdd) 84.dp else 16.dp,
                        top = 12.dp,
                        bottom = 18.dp
                    )
            ) {
                Surface(
                    color = pillSurface,
                    shape = CircleShape,
                    shadowElevation = if (isDark) 10.dp else 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .pressScale(searchInteraction, pressedScale = 0.97f)
                        .shadow(
                            elevation = if (isDark) 12.dp else 10.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f),
                            clip = false
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = searchInteraction,
                                indication = ripple(color = accent),
                                onClick = openSearch
                            )
                            .padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            imageVector = TaskMasterIcons.Search,
                            contentDescription = "Search tasks",
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Search tasks...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.75f else 0.62f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (allowAdd) {
            AddTaskComposerOverlay(
                stage = composerStage,
                onStageChange = { composerStage = it },
                initialPriority = selectedPriorityFilter ?: Priority.NONE,
                defaultBucket = defaultBucket,
                defaultAreaId = defaultAreaId,
                defaultProjectId = defaultProjectId,
                areas = areas,
                projects = projects,
                headingsProvider = headingsProvider,
                onCreateArea = onCreateArea,
                onCreateProject = onCreateProject,
                onSaveDraft = onAddTask
            )
        }

        pendingDeleteTask?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingDeleteTask = null },
                title = { Text("Delete To-Do?") },
                text = { Text("Are you sure you want to delete \"${target.title}\"?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDeleteTask = null
                            onDeleteTask(target)
                        }
                    ) { Text("Delete", color = PriorityHighColor) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteTask = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun FilterActionButton(
    selectedPriority: Priority?,
    filterIconTint: Color,
    filterIconRotation: Float,
    onClick: () -> Unit
) {
    AnimatedIconButton(onClick = onClick) {
        Box {
            Icon(
                imageVector = TaskMasterIcons.FilterList,
                contentDescription = "Filter by priority",
                tint = filterIconTint,
                modifier = Modifier.graphicsLayer {
                    rotationZ = filterIconRotation
                }
            )
            AnimatedVisibility(
                visible = selectedPriority != null,
                enter = scaleIn(TaskMasterMotion.BouncySpringFloat) + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            selectedPriority?.displayColor()
                                ?: MaterialTheme.colorScheme.primary
                        )
                )
            }
        }
    }
}

@Composable
private fun ActiveFilterChipBar(
    priority: Priority,
    onClear: () -> Unit
) {
    val chipInteraction = remember { MutableInteractionSource() }
    val chipColor by animateColorAsState(
        targetValue = priority.displayColor(),
        animationSpec = TaskMasterMotion.emphasizedTween(),
        label = "activeFilterChipColor"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InputChip(
            selected = true,
            onClick = onClear,
            interactionSource = chipInteraction,
            modifier = Modifier.pressScale(chipInteraction, pressedScale = 0.94f),
            label = {
                AnimatedContent(
                    targetState = priority,
                    transitionSpec = {
                        fadeIn(TaskMasterMotion.emphasizedTween(180))
                            .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(120)))
                    },
                    label = "filterChipLabel"
                ) { target ->
                    Text("${target.label} priority")
                }
            },
            leadingIcon = {
                Icon(
                    imageVector = priority.flagIcon(),
                    contentDescription = null,
                    tint = chipColor,
                    modifier = Modifier.size(16.dp)
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = TaskMasterIcons.Close,
                    contentDescription = "Clear filter",
                    modifier = Modifier.size(16.dp)
                )
            }
        )
    }
}

@Composable
fun EmptyTaskState(
    filteredPriority: Priority?,
    onClearFilter: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "emptyFloat")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = TaskMasterMotion.EmphasizedEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emptyFloatOffset"
    )
    val clearInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = if (filteredPriority != null) TaskMasterIcons.FlagOutlined else TaskMasterIcons.DoneAll,
                contentDescription = null,
                tint = filteredPriority?.displayColor()?.copy(alpha = 0.75f)
                    ?: MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        translationY = floatOffset.dp.toPx()
                    }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (filteredPriority != null) {
                    "No ${filteredPriority.label.lowercase()} priority tasks"
                } else {
                    "All caught up"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            AnimatedVisibility(
                visible = filteredPriority != null,
                enter = fadeIn() + scaleIn(TaskMasterMotion.BouncySpringFloat),
                exit = fadeOut() + scaleOut()
            ) {
                TextButton(
                    onClick = onClearFilter,
                    interactionSource = clearInteraction,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .pressScale(clearInteraction)
                ) {
                    Text("Clear filter")
                }
            }
        }
    }
}
