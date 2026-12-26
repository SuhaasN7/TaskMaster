package com.suhaas.taskmaster.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.suhaas.taskmaster.audio.LocalFeedbackManager
import com.suhaas.taskmaster.audio.SoundCue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.NewTaskDraft
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ProjectHeading
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Tag
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.AddTaskComposerOverlay
import com.suhaas.taskmaster.ui.components.AnimatedIconButton
import com.suhaas.taskmaster.ui.components.ComposerStage
import com.suhaas.taskmaster.ui.components.DragHit
import com.suhaas.taskmaster.ui.components.EntityGlyph
import com.suhaas.taskmaster.ui.components.PriorityFilterMenu
import com.suhaas.taskmaster.ui.components.PriorityMenu
import com.suhaas.taskmaster.ui.components.RollingCountContent
import com.suhaas.taskmaster.ui.components.SwipeableTaskRow
import com.suhaas.taskmaster.ui.components.TaskListSection
import com.suhaas.taskmaster.ui.components.TaskMasterDropdownMenu
import com.suhaas.taskmaster.ui.components.TaskMasterMenuItem
import com.suhaas.taskmaster.ui.components.containerVerticalDragToReorder
import com.suhaas.taskmaster.ui.components.displayColor
import com.suhaas.taskmaster.ui.components.flagIcon
import com.suhaas.taskmaster.ui.components.pressScale
import com.suhaas.taskmaster.ui.components.resolvedColor
import com.suhaas.taskmaster.ui.theme.LocalAppPreferences
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.PriorityMediumColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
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
    defaultScheduledEpochDay: Long? = null,
    defaultScheduledTimeMinutes: Int? = null,
    defaultEndTimeMinutes: Int? = null,
    defaultAreaId: Long? = null,
    defaultProjectId: Long? = null,
    areas: List<Area> = emptyList(),
    projects: List<Project> = emptyList(),
    tags: List<Tag> = emptyList(),
    headingsProvider: (Long) -> Flow<List<ProjectHeading>> = { flowOf(emptyList()) },
    onCreateArea: (String, (Long) -> Unit) -> Unit = { _, _ -> },
    onCreateProject: (String, Long?, (Long) -> Unit) -> Unit = { _, _, _ -> },
    onReorderTasks: ((List<Task>) -> Unit)? = null,
    onBulkMoveToToday: ((List<Task>) -> Unit)? = null,
    onBulkAssignAreaProject: ((List<Task>, Long?, Long?) -> Unit)? = null,
    onBulkSetPriority: ((List<Task>, Priority) -> Unit)? = null,
    onBulkDelete: ((List<Task>) -> Unit)? = null,
    showBelongsToBadge: Boolean = true,
    allowAdd: Boolean = true,
    allowSelection: Boolean = true,
    showListWhenEmpty: Boolean = false,
    externalQuickAddNonce: Long? = null,
    onConsumeExternalQuickAdd: () -> Unit = {},
    topBarExtraAction: @Composable () -> Unit = {},
    extraOverflowMenuItems: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit = {},
    headerContent: @Composable () -> Unit = {},
    bodyContentOverride: (@Composable (defaultBody: @Composable () -> Unit) -> Unit)? = null,
    sectionsProvider: ((filteredTasks: List<Task>) -> List<TaskListSection>)? = null,
    customListContent: (LazyListScope.(filteredTasks: List<Task>) -> Unit)? = null
) {
    var composerStage by remember { mutableStateOf(ComposerStage.FAB) }
    var selectedPriorityFilter by remember { mutableStateOf<Priority?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<Task?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedTaskIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBulkAssignDialog by remember { mutableStateOf(false) }
    var showBulkPriorityMenu by remember { mutableStateOf(false) }
    var pendingBulkDeleteTasks by remember { mutableStateOf<List<Task>?>(null) }
    val appPrefs = LocalAppPreferences.current
    val openSearch = LocalOpenSearch.current
    val feedbackManager = LocalFeedbackManager.current

    val hasBulkActions = allowSelection && (
        onBulkMoveToToday != null ||
            onBulkAssignAreaProject != null ||
            onBulkSetPriority != null ||
            onBulkDelete != null
        )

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

    LaunchedEffect(displayedTasks, isSelectionMode) {
        if (isSelectionMode) {
            val validIds = displayedTasks.mapTo(mutableSetOf()) { it.id }
            val pruned = selectedTaskIds.intersect(validIds)
            if (pruned.size != selectedTaskIds.size) {
                selectedTaskIds = pruned
            }
            if (displayedTasks.isEmpty()) {
                isSelectionMode = false
                selectedTaskIds = emptySet()
            }
        }
    }

    val selectedTasks = remember(displayedTasks, selectedTaskIds) {
        displayedTasks.filter { it.id in selectedTaskIds }
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        selectedTaskIds = emptySet()
        showBulkPriorityMenu = false
        showBulkAssignDialog = false
    }

    BackHandler(enabled = isSelectionMode) {
        exitSelectionMode()
    }

    LaunchedEffect(externalQuickAddNonce) {
        if (externalQuickAddNonce != null && allowAdd) {
            exitSelectionMode()
            composerStage = ComposerStage.MINI
            onConsumeExternalQuickAdd()
        }
    }

    val backgroundScale by animateFloatAsState(
        targetValue = if (composerStage == ComposerStage.FAB) 1f else 0.96f,
        animationSpec = TaskMasterMotion.emphasizedTween(340),
        label = "composerBgScale"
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
                AnimatedContent(
                    targetState = isSelectionMode,
                    transitionSpec = {
                        fadeIn(TaskMasterMotion.emphasizedTween(180))
                            .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(140)))
                    },
                    label = "topBarSelectionMode"
                ) { selecting ->
                    if (selecting) {
                        val allSelected = displayedTasks.isNotEmpty() && selectedTaskIds.size == displayedTasks.size
                        TopAppBar(
                            title = {
                                Text(
                                    text = if (selectedTaskIds.isEmpty()) "Select tasks" else "${selectedTaskIds.size} selected",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                AnimatedIconButton(onClick = { exitSelectionMode() }) {
                                    Icon(
                                        imageVector = TaskMasterIcons.Close,
                                        contentDescription = "Exit selection"
                                    )
                                }
                            },
                            actions = {
                                TextButton(
                                    onClick = {
                                        feedbackManager.performLightTickHaptic()
                                        selectedTaskIds = if (allSelected) {
                                            emptySet()
                                        } else {
                                            displayedTasks.mapTo(mutableSetOf()) { it.id }
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (allSelected) "None" else "All",
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground,
                                navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    } else {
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
                                        modifier = Modifier.weight(1f, fill = false),
                                        label = "topBarTitle"
                                    ) { screenTitle ->
                                        Text(
                                            text = screenTitle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
                                topBarExtraAction()
                                Box {
                                    AnimatedIconButton(onClick = { showOverflowMenu = true }) {
                                        Box {
                                            Icon(
                                                imageVector = TaskMasterIcons.MoreHoriz,
                                                contentDescription = "More options",
                                                tint = if (selectedPriorityFilter != null) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = selectedPriorityFilter != null,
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
                                                            selectedPriorityFilter?.displayColor()
                                                                ?: MaterialTheme.colorScheme.primary
                                                        )
                                                )
                                            }
                                        }
                                    }

                                    val isEInkMenu = LocalIsEInkTheme.current
                                    TaskMasterDropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = { showOverflowMenu = false }
                                    ) {
                                        if (hasBulkActions && displayedTasks.isNotEmpty()) {
                                            TaskMasterMenuItem(
                                                text = "Select Tasks",
                                                icon = TaskMasterIcons.SelectMultiple,
                                                iconTint = if (isEInkMenu) MaterialTheme.colorScheme.primary else Things3Blue,
                                                onClick = {
                                                    showOverflowMenu = false
                                                    feedbackManager.performLightTickHaptic()
                                                    isSelectionMode = true
                                                    selectedTaskIds = emptySet()
                                                }
                                            )
                                        }
                                        TaskMasterMenuItem(
                                            text = "Focus Timer",
                                            icon = TaskMasterIcons.Timer,
                                            iconTint = if (isEInkMenu) MaterialTheme.colorScheme.primary else Things3PomodoroCoral,
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenFocusTimer()
                                            }
                                        )
                                        TaskMasterMenuItem(
                                            text = selectedPriorityFilter?.let { "Priority: ${it.label}" } ?: "Filter by Priority",
                                            icon = selectedPriorityFilter?.flagIcon() ?: TaskMasterIcons.FilterList,
                                            iconTint = when {
                                                selectedPriorityFilter != null -> selectedPriorityFilter!!.displayColor()
                                                isEInkMenu -> MaterialTheme.colorScheme.primary
                                                else -> PriorityMediumColor
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showFilterMenu = true
                                            }
                                        )
                                        extraOverflowMenuItems { showOverflowMenu = false }
                                    }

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
                }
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

            val defaultBody: @Composable () -> Unit = {
                Column(modifier = Modifier.fillMaxSize()) {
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

                    val hasAnyReorderableSection = remember(sections, customListContent, isSelectionMode) {
                        !isSelectionMode && customListContent == null && sections.any { it.onReorderSection != null && it.tasks.size > 1 }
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
                                feedbackManager.playCue(SoundCue.DRAG_PICKUP)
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
                                            selectionMode = isSelectionMode,
                                            isSelected = task.id in selectedTaskIds,
                                            confirmBeforeDelete = appPrefs.confirmBeforeDelete,
                                            onToggleSelect = {
                                                feedbackManager.performLightTickHaptic()
                                                selectedTaskIds = if (task.id in selectedTaskIds) {
                                                    selectedTaskIds - task.id
                                                } else {
                                                    selectedTaskIds + task.id
                                                }
                                            },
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

            if (bodyContentOverride != null) {
                bodyContentOverride(defaultBody)
            } else {
                defaultBody()
            }
        }
        }

        AnimatedVisibility(
            visible = composerStage == ComposerStage.FAB && !isSelectionMode,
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

        if (allowAdd && !isSelectionMode) {
            AddTaskComposerOverlay(
                stage = composerStage,
                onStageChange = { composerStage = it },
                initialPriority = selectedPriorityFilter ?: Priority.NONE,
                defaultBucket = defaultBucket,
                defaultScheduledEpochDay = defaultScheduledEpochDay,
                defaultScheduledTimeMinutes = defaultScheduledTimeMinutes,
                defaultEndTimeMinutes = defaultEndTimeMinutes,
                defaultAreaId = defaultAreaId,
                defaultProjectId = defaultProjectId,
                areas = areas,
                projects = projects,
                availableTags = tags,
                headingsProvider = headingsProvider,
                onCreateArea = onCreateArea,
                onCreateProject = onCreateProject,
                onSaveDraft = onAddTask
            )
        }

        // Floating Bulk Multi-Select Action Bar
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(TaskMasterMotion.emphasizedTween(240)) { it / 2 } +
                fadeIn(TaskMasterMotion.emphasizedTween(200)),
            exit = slideOutVertically(TaskMasterMotion.emphasizedTween(180)) { it / 2 } +
                fadeOut(TaskMasterMotion.emphasizedTween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            BulkSelectionActionBar(
                enabled = selectedTasks.isNotEmpty(),
                showMoveToToday = onBulkMoveToToday != null,
                showAssign = onBulkAssignAreaProject != null,
                showPriority = onBulkSetPriority != null,
                showDelete = onBulkDelete != null,
                priorityMenuExpanded = showBulkPriorityMenu,
                onDismissPriorityMenu = { showBulkPriorityMenu = false },
                onMoveToToday = {
                    val batch = selectedTasks
                    exitSelectionMode()
                    onBulkMoveToToday?.invoke(batch)
                },
                onOpenAssign = { showBulkAssignDialog = true },
                onOpenPriority = { showBulkPriorityMenu = true },
                onSelectPriority = { priority ->
                    val batch = selectedTasks
                    exitSelectionMode()
                    onBulkSetPriority?.invoke(batch, priority)
                },
                onDelete = {
                    val batch = selectedTasks
                    if (appPrefs.confirmBeforeDelete) {
                        pendingBulkDeleteTasks = batch
                    } else {
                        exitSelectionMode()
                        onBulkDelete?.invoke(batch)
                    }
                }
            )
        }

        if (showBulkAssignDialog && selectedTasks.isNotEmpty()) {
            BulkAssignAreaProjectDialog(
                selectedCount = selectedTasks.size,
                areas = areas,
                projects = projects,
                onDismiss = { showBulkAssignDialog = false },
                onAssign = { areaId, projectId ->
                    val batch = selectedTasks
                    exitSelectionMode()
                    onBulkAssignAreaProject?.invoke(batch, areaId, projectId)
                }
            )
        }

        pendingBulkDeleteTasks?.let { targets ->
            AlertDialog(
                onDismissRequest = { pendingBulkDeleteTasks = null },
                title = { Text("Delete ${targets.size} ${if (targets.size == 1) "To-Do" else "To-Dos"}?") },
                text = { Text("Selected tasks will be moved to Trash and kept for 30 days.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val batch = targets
                            pendingBulkDeleteTasks = null
                            exitSelectionMode()
                            onBulkDelete?.invoke(batch)
                        }
                    ) { Text("Delete", color = PriorityHighColor, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingBulkDeleteTasks = null }) { Text("Cancel") }
                }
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

@Composable
private fun BulkSelectionActionBar(
    enabled: Boolean,
    showMoveToToday: Boolean,
    showAssign: Boolean,
    showPriority: Boolean,
    showDelete: Boolean,
    priorityMenuExpanded: Boolean,
    onDismissPriorityMenu: () -> Unit,
    onMoveToToday: () -> Unit,
    onOpenAssign: () -> Unit,
    onOpenPriority: () -> Unit,
    onSelectPriority: (Priority) -> Unit,
    onDelete: () -> Unit
) {
    val isEInk = LocalIsEInkTheme.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barSurface = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        color = barSurface,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = if (isEInk) 0.dp else if (isDark) 10.dp else 6.dp,
        border = if (isEInk) BorderStroke(1.25.dp, MaterialTheme.colorScheme.outline) else null,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isEInk) {
                    Modifier
                } else {
                    Modifier.shadow(
                        elevation = if (isDark) 12.dp else 10.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f),
                        clip = false
                    )
                }
            )
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (showMoveToToday) {
                BulkActionButton(
                    icon = TaskMasterIcons.Star,
                    label = "Today",
                    tint = if (isEInk) MaterialTheme.colorScheme.primary else Things3TodayYellow,
                    enabled = enabled,
                    onClick = onMoveToToday,
                    modifier = Modifier.weight(1f)
                )
            }
            if (showAssign) {
                BulkActionButton(
                    icon = TaskMasterIcons.Folder,
                    label = "Move",
                    tint = if (isEInk) MaterialTheme.colorScheme.primary else Things3Blue,
                    enabled = enabled,
                    onClick = onOpenAssign,
                    modifier = Modifier.weight(1f)
                )
            }
            if (showPriority) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    BulkActionButton(
                        icon = TaskMasterIcons.Flag,
                        label = "Priority",
                        tint = if (isEInk) MaterialTheme.colorScheme.primary else PriorityMediumColor,
                        enabled = enabled,
                        onClick = onOpenPriority,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PriorityMenu(
                        expanded = priorityMenuExpanded,
                        selectedPriority = Priority.NONE,
                        onSelectPriority = onSelectPriority,
                        onDismiss = onDismissPriorityMenu
                    )
                }
            }
            if (showDelete) {
                BulkActionButton(
                    icon = TaskMasterIcons.Delete,
                    label = "Delete",
                    tint = if (isEInk) MaterialTheme.colorScheme.primary else PriorityHighColor,
                    enabled = enabled,
                    onClick = onDelete,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BulkActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val contentAlpha = if (enabled) 1f else 0.38f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .pressScale(interaction, pressedScale = 0.93f)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            )
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint.copy(alpha = contentAlpha),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BulkAssignAreaProjectDialog(
    selectedCount: Int,
    areas: List<Area>,
    projects: List<Project>,
    onDismiss: () -> Unit,
    onAssign: (areaId: Long?, projectId: Long?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Move $selectedCount ${if (selectedCount == 1) "task" else "tasks"}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                BulkAssignOptionRow(
                    label = "No Area or Project (Inbox)",
                    icon = TaskMasterIcons.Inbox,
                    emoji = null,
                    tint = Things3Blue,
                    indented = false,
                    onClick = { onAssign(null, null) }
                )

                if (areas.isNotEmpty() || projects.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }

                areas.forEach { area ->
                    BulkAssignOptionRow(
                        label = area.title,
                        icon = TaskMasterIcons.Folder,
                        emoji = area.iconName,
                        tint = area.resolvedColor(),
                        indented = false,
                        onClick = { onAssign(area.id, null) }
                    )
                    projects.filter { it.areaId == area.id }.forEach { project ->
                        BulkAssignOptionRow(
                            label = project.title,
                            icon = TaskMasterIcons.ViewAgenda,
                            emoji = project.iconName,
                            tint = project.resolvedColor(),
                            indented = true,
                            onClick = { onAssign(area.id, project.id) }
                        )
                    }
                }

                val standalone = projects.filter { it.areaId == null }
                if (standalone.isNotEmpty()) {
                    if (areas.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    standalone.forEach { project ->
                        BulkAssignOptionRow(
                            label = project.title,
                            icon = TaskMasterIcons.ViewAgenda,
                            emoji = project.iconName,
                            tint = project.resolvedColor(),
                            indented = false,
                            onClick = { onAssign(null, project.id) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BulkAssignOptionRow(
    label: String,
    icon: ImageVector,
    emoji: String?,
    tint: Color,
    indented: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(
                start = if (indented) 28.dp else 8.dp,
                end = 8.dp,
                top = 9.dp,
                bottom = 9.dp
            )
    ) {
        EntityGlyph(
            emoji = emoji,
            fallbackIcon = icon,
            tint = tint,
            size = 18.dp
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
