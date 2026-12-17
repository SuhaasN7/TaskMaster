package com.suhaas.taskmaster.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.AddTaskDialog
import com.suhaas.taskmaster.ui.components.AnimatedIconButton
import com.suhaas.taskmaster.ui.components.PriorityFilterMenu
import com.suhaas.taskmaster.ui.components.RollingCountContent
import com.suhaas.taskmaster.ui.components.SwipeableTaskRow
import com.suhaas.taskmaster.ui.components.displayColor
import com.suhaas.taskmaster.ui.components.flagIcon
import com.suhaas.taskmaster.ui.components.pressScale
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion

val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState?> { null }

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
    onAddTask: (
        title: String,
        notes: String,
        scheduledEpochDay: Long?,
        priority: Priority,
        bucket: ScheduleBucket,
        areaId: Long?,
        projectId: Long?
    ) -> Unit,
    titleIcon: ImageVector? = null,
    titleIconTint: Color = MaterialTheme.colorScheme.primary,
    defaultBucket: ScheduleBucket = ScheduleBucket.INBOX,
    defaultAreaId: Long? = null,
    defaultProjectId: Long? = null,
    areas: List<Area> = emptyList(),
    projects: List<Project> = emptyList(),
    showBelongsToBadge: Boolean = true,
    allowAdd: Boolean = true,
    showListWhenEmpty: Boolean = false,
    extraTopBarActions: @Composable RowScope.() -> Unit = {},
    headerContent: @Composable () -> Unit = {},
    customListContent: (LazyListScope.(filteredTasks: List<Task>) -> Unit)? = null
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedPriorityFilter by remember { mutableStateOf<Priority?>(null) }
    var showFilterMenu by remember { mutableStateOf(false) }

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

    val fabInteractionSource = remember { MutableInteractionSource() }
    val fabEntryScale = remember { Animatable(0.8f) }
    LaunchedEffect(Unit) {
        fabEntryScale.animateTo(1f, animationSpec = TaskMasterMotion.BouncySpringFloat)
    }
    val fabIconRotation by animateFloatAsState(
        targetValue = if (showAddDialog) 45f else 0f,
        animationSpec = TaskMasterMotion.BouncySpringFloat,
        label = "fabIconRotation"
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(hostState = snackbarHostState)
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (titleIcon != null) {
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
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open menu"
                        )
                    }
                },
                actions = {
                    extraTopBarActions()
                    AnimatedIconButton(onClick = onOpenFocusTimer) {
                        Icon(
                            imageVector = Icons.Default.Timer,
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            if (allowAdd) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    interactionSource = fabInteractionSource,
                    modifier = Modifier
                        .graphicsLayer {
                            val s = fabEntryScale.value
                            scaleX = s
                            scaleY = s
                        }
                        .pressScale(fabInteractionSource, pressedScale = 0.88f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add task",
                        modifier = Modifier.graphicsLayer {
                            rotationZ = fabIconRotation
                        }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            AnimatedVisibility(
                visible = selectedPriorityFilter != null,
                enter = expandVertically(TaskMasterMotion.emphasizedTween()) +
                    fadeIn(TaskMasterMotion.emphasizedTween()),
                exit = shrinkVertically(TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast)) +
                    fadeOut(TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast))
            ) {
                val activePriority = selectedPriorityFilter
                if (activePriority != null) {
                    ActiveFilterChipBar(
                        priority = activePriority,
                        onClear = { selectedPriorityFilter = null }
                    )
                }
            }

            headerContent()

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
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (customListContent != null) {
                            customListContent(displayedTasks)
                        } else {
                            items(
                                items = displayedTasks,
                                key = { it.id },
                                contentType = { "task" }
                            ) { task ->
                                SwipeableTaskRow(
                                    task = task,
                                    showBelongsToBadge = showBelongsToBadge,
                                    onTaskClick = { onTaskClick(task) },
                                    onToggleComplete = { onToggleComplete(task) },
                                    onSelectPriority = { priority -> onSetPriority(task, priority) },
                                    onStartFocus = { onStartTaskFocus(task) },
                                    onDelete = { onDeleteTask(task) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = TaskMasterMotion.emphasizedTween(220),
                                        placementSpec = TaskMasterMotion.ItemPlacementSpring,
                                        fadeOutSpec = TaskMasterMotion.emphasizedTween(180)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            initialPriority = selectedPriorityFilter ?: Priority.NONE,
            initialBucket = defaultBucket,
            initialAreaId = defaultAreaId,
            initialProjectId = defaultProjectId,
            areas = areas,
            projects = projects,
            onDismiss = { showAddDialog = false },
            onAddTask = { newTitle, newNotes, newDate, newPriority, newBucket, areaId, projectId ->
                onAddTask(newTitle, newNotes, newDate, newPriority, newBucket, areaId, projectId)
                showAddDialog = false
            }
        )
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
                imageVector = Icons.Default.FilterList,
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
                    imageVector = Icons.Default.Close,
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
                imageVector = if (filteredPriority != null) Icons.Outlined.Flag else Icons.Default.DoneAll,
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
