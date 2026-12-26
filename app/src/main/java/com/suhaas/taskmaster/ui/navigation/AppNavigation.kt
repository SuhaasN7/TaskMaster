package com.suhaas.taskmaster.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.suhaas.taskmaster.audio.LocalFeedbackManager
import com.suhaas.taskmaster.audio.SoundCue
import com.suhaas.taskmaster.domain.model.DefaultStartScreen
import com.suhaas.taskmaster.domain.model.FocusTimerStyle
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.domain.model.TodayViewMode
import com.suhaas.taskmaster.ui.components.AreaProjectEditorDialog
import com.suhaas.taskmaster.ui.components.DragHit
import com.suhaas.taskmaster.ui.components.EntityGlyph
import com.suhaas.taskmaster.ui.components.FocusTimerSheet
import com.suhaas.taskmaster.ui.components.MiniTimerBar
import com.suhaas.taskmaster.ui.components.TaskDetailSheet
import com.suhaas.taskmaster.ui.components.containerVerticalDragToReorder
import com.suhaas.taskmaster.ui.components.containsPoint
import com.suhaas.taskmaster.ui.components.pressScale
import com.suhaas.taskmaster.ui.components.resolvedColor
import com.suhaas.taskmaster.ui.screens.AppTutorialOverlay
import com.suhaas.taskmaster.ui.screens.AreaScreen
import com.suhaas.taskmaster.ui.screens.CreateNamedEntityDialog
import com.suhaas.taskmaster.ui.screens.InboxScreen
import com.suhaas.taskmaster.ui.screens.LocalOpenSearch
import com.suhaas.taskmaster.ui.screens.LocalSnackbarHostState
import com.suhaas.taskmaster.ui.screens.LogbookScreen
import com.suhaas.taskmaster.ui.screens.ManageTagsScreen
import com.suhaas.taskmaster.ui.screens.ProjectScreen
import com.suhaas.taskmaster.ui.screens.SearchOverlay
import com.suhaas.taskmaster.ui.screens.SettingsScreen
import com.suhaas.taskmaster.ui.screens.SomedayScreen
import com.suhaas.taskmaster.ui.screens.TagScreen
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import com.suhaas.taskmaster.ui.screens.TodayScreen
import com.suhaas.taskmaster.ui.screens.TrashScreen
import com.suhaas.taskmaster.ui.screens.UpcomingScreen
import com.suhaas.taskmaster.ui.theme.LocalAppPreferences
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import com.suhaas.taskmaster.ui.theme.Things3TextSecondary
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import com.suhaas.taskmaster.widget.WidgetLaunchContract
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class WidgetLaunchRequest(
    val action: String,
    val taskId: Long? = null,
    val nonce: Long = System.nanoTime()
)

object Routes {
    const val INBOX = "inbox"
    const val TODAY = "today"
    const val UPCOMING = "upcoming"
    const val SOMEDAY = "someday"
    const val LOGBOOK = "logbook"
    const val TRASH = "trash"
    const val AREA = "area/{areaId}"
    const val PROJECT = "project/{projectId}"
    const val MANAGE_TAGS = "manage_tags"
    const val TAG = "tag/{tagId}"

    fun area(areaId: Long) = "area/$areaId"
    fun project(projectId: Long) = "project/$projectId"
    fun tag(tagId: Long) = "tag/$tagId"
}

private data class DrawerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val order: Int
)

private val smartDestinations = listOf(
    DrawerDestination(Routes.INBOX, "Inbox", TaskMasterIcons.Inbox, Things3Blue, 0),
    DrawerDestination(Routes.TODAY, "Today", TaskMasterIcons.Star, Things3TodayYellow, 1),
    DrawerDestination(Routes.UPCOMING, "Upcoming", TaskMasterIcons.DateRange, PriorityHighColor, 2),
    DrawerDestination(Routes.SOMEDAY, "Someday", TaskMasterIcons.Archive, Things3SomedayAmber, 3),
    DrawerDestination(Routes.LOGBOOK, "Logbook", TaskMasterIcons.MenuBook, Things3LogbookGreen, 4),
    DrawerDestination(Routes.TRASH, "Trash", TaskMasterIcons.Delete, Things3TextSecondary, 5)
)

private fun routeOrder(route: String?): Int =
    smartDestinations.find { it.route == route }?.order ?: 10

@Composable
fun AppNavigation(
    widgetLaunchRequest: WidgetLaunchRequest? = null,
    onConsumeWidgetLaunchRequest: () -> Unit = {},
    onMarkTutorialSeen: () -> Unit = {},
    onCustomPomodoroMinutesChange: (Int) -> Unit = {},
    onFocusTimerStyleChange: (FocusTimerStyle) -> Unit = {},
    onTodayViewModeChange: (TodayViewMode) -> Unit = {},
    viewModel: TaskViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCurrentDate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            viewModel.refreshCurrentTime()
        }
    }

    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.deletedTaskEvents.collectLatest { deletedTask ->
            val shortTitle = if (deletedTask.title.length > 32) {
                "${deletedTask.title.take(31)}…"
            } else {
                deletedTask.title
            }
            val result = snackbarHostState.showSnackbar(
                message = "Moved \"$shortTitle\" to Trash",
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreTask(deletedTask)
            }
        }
    }

    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.deletedBatchEvents.collectLatest { deletedTasks ->
            val count = deletedTasks.size
            val result = snackbarHostState.showSnackbar(
                message = "Moved $count ${if (count == 1) "task" else "tasks"} to Trash",
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.bulkRestoreTasks(deletedTasks)
            }
        }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.INBOX
    val currentAreaId = backStackEntry?.arguments?.getLong("areaId")
    val currentProjectId = backStackEntry?.arguments?.getLong("projectId")
    val currentTagId = backStackEntry?.arguments?.getLong("tagId")

    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()
    val inboxTasks by viewModel.inboxTasks.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayTasks.collectAsStateWithLifecycle()
    val eveningTasks by viewModel.eveningTasks.collectAsStateWithLifecycle()
    val upcomingTasks by viewModel.upcomingTasks.collectAsStateWithLifecycle()
    val somedayTasks by viewModel.somedayTasks.collectAsStateWithLifecycle()
    val trashedTasks by viewModel.trashedTasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val allProjects by viewModel.projects.collectAsStateWithLifecycle()
    val projects by viewModel.activeProjects.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeTimeSession.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.timerElapsedSeconds.collectAsStateWithLifecycle()
    val dailyStats by viewModel.dailyFocusStats.collectAsStateWithLifecycle()
    val pomodoroCompletionPrompt by viewModel.pomodoroCompletionPrompt.collectAsStateWithLifecycle()

    var selectedTaskId by remember { mutableStateOf<Long?>(null) }
    var quickAddTodayNonce by remember { mutableStateOf<Long?>(null) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showSearchOverlay by remember { mutableStateOf(false) }
    var showSettingsOverlay by remember { mutableStateOf(false) }
    var timerTargetTaskId by remember { mutableStateOf<Long?>(null) }
    var timerSuggestedMinutes by remember { mutableStateOf<Int?>(null) }
    var showNewAreaDialog by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var draggedDrawerProject by remember { mutableStateOf<Project?>(null) }

    val appPrefs = LocalAppPreferences.current
    val isEInk = LocalIsEInkTheme.current
    var showTutorialOverlay by remember {
        mutableStateOf(!appPrefs.hasSeenTutorial && widgetLaunchRequest == null)
    }

    LaunchedEffect(pomodoroCompletionPrompt, showTimerSheet) {
        val prompt = pomodoroCompletionPrompt ?: return@LaunchedEffect
        if (!showTimerSheet) {
            val message = if (prompt.suggestsBreak) "Focus session complete" else "Break complete"
            val action = if (prompt.suggestsBreak) "Start 5m Break" else "Back to Focus"
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = action,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                timerTargetTaskId = prompt.taskId
                if (prompt.suggestsBreak) {
                    viewModel.startTimer(
                        taskId = prompt.taskId,
                        mode = TimeTrackingMode.POMODORO,
                        phase = PomodoroPhase.SHORT_BREAK,
                        targetDurationSeconds = 5 * 60
                    )
                } else {
                    viewModel.startTimer(
                        taskId = prompt.taskId,
                        mode = TimeTrackingMode.POMODORO,
                        phase = PomodoroPhase.FOCUS,
                        targetDurationSeconds = appPrefs.defaultPomodoroMinutes * 60
                    )
                }
                showTimerSheet = true
            } else {
                viewModel.dismissPomodoroCompletionPrompt()
            }
        }
    }
    val initialStartRoute = remember {
        when (appPrefs.defaultStartScreen) {
            DefaultStartScreen.TODAY -> Routes.TODAY
            DefaultStartScreen.INBOX -> Routes.INBOX
        }
    }

    val selectedTask = remember(allTasks, selectedTaskId) {
        selectedTaskId?.let { id -> allTasks.find { it.id == id } }
    }
    val headingsForSelectedTask by remember(selectedTask?.projectId) {
        val pid = selectedTask?.projectId
        if (pid != null) viewModel.headingsForProject(pid) else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val timerLinkedTask = remember(allTasks, activeSession, timerTargetTaskId) {
        val id = activeSession?.taskId ?: timerTargetTaskId
        id?.let { taskId -> allTasks.find { it.id == taskId } }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(widgetLaunchRequest) {
        val req = widgetLaunchRequest ?: return@LaunchedEffect
        showTutorialOverlay = false
        showSearchOverlay = false
        showSettingsOverlay = false
        showTimerSheet = false
        when (req.action) {
            WidgetLaunchContract.ACTION_QUICK_ADD_TODAY -> {
                selectedTaskId = null
                navigateToRoute(Routes.TODAY)
                quickAddTodayNonce = req.nonce
            }
            WidgetLaunchContract.ACTION_OPEN_TODAY -> {
                navigateToRoute(Routes.TODAY)
                if (req.taskId != null) {
                    selectedTaskId = req.taskId
                }
            }
            WidgetLaunchContract.ACTION_OPEN_LOGBOOK -> {
                selectedTaskId = null
                navigateToRoute(Routes.LOGBOOK)
            }
        }
        onConsumeWidgetLaunchRequest()
    }

    CompositionLocalProvider(
        LocalSnackbarHostState provides snackbarHostState,
        LocalOpenSearch provides { showSearchOverlay = true }
    ) {
        val detailRecedeScale by animateFloatAsState(
            targetValue = if (selectedTask != null) 0.97f else 1f,
            animationSpec = TaskMasterMotion.emphasizedTween(260),
            label = "detailBackgroundRecede"
        )
        Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
        modifier = Modifier.graphicsLayer {
            scaleX = detailRecedeScale
            scaleY = detailRecedeScale
        },
        drawerState = drawerState,
        gesturesEnabled = selectedTask == null && !showSearchOverlay && !showSettingsOverlay && draggedDrawerProject == null,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState(), enabled = draggedDrawerProject == null)
                        .padding(vertical = 16.dp)
                ) {
                    smartDestinations.forEach { destination ->
                        val selected = currentRoute == destination.route
                        val badgeCount = when (destination.route) {
                            Routes.INBOX -> inboxTasks.size
                            Routes.TODAY -> todayTasks.count { !it.isCompleted } + eveningTasks.count { !it.isCompleted }
                            Routes.UPCOMING -> upcomingTasks.size
                            Routes.SOMEDAY -> somedayTasks.size
                            Routes.TRASH -> trashedTasks.size
                            else -> 0
                        }
                        AnimatedDrawerItem(
                            label = destination.label,
                            icon = destination.icon,
                            iconTint = if (isEInk) MaterialTheme.colorScheme.primary else destination.tint,
                            selected = selected,
                            badgeCount = badgeCount,
                            onClick = {
                                if (currentRoute != destination.route) {
                                    navigateToRoute(destination.route)
                                } else {
                                    scope.launch { drawerState.close() }
                                }
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))

                    AnimatedDrawerItem(
                        label = "Focus Timer",
                        icon = TaskMasterIcons.Timer,
                        iconTint = Things3Blue,
                        selected = false,
                        badgeCount = 0,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showTimerSheet = true
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Areas & Projects",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row {
                            TextButton(onClick = { showNewAreaDialog = true }) {
                                Icon(TaskMasterIcons.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Area")
                            }
                            TextButton(onClick = { showNewProjectDialog = true }) {
                                Icon(TaskMasterIcons.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Project")
                            }
                        }
                    }

                    // Cross-area Project drag-and-drop state inside drawer (container-level Initial pass)
                    val drawerFeedback = LocalFeedbackManager.current
                    val drawerHandleZonePx = with(LocalDensity.current) { 56.dp.toPx() }
                    var draggedProjectDeltaY by remember { mutableFloatStateOf(0f) }
                    var draggedStartCenterY by remember { mutableFloatStateOf(0f) }
                    val areaBounds = remember { mutableStateMapOf<Long, Rect>() }
                    val projectBounds = remember { mutableStateMapOf<Long, Rect>() }
                    var standaloneDropBounds by remember { mutableStateOf<Rect?>(null) }

                    val livePointerY = draggedStartCenterY + draggedProjectDeltaY
                    val hoveredAreaId: Long? = remember(draggedDrawerProject, draggedProjectDeltaY, areaBounds.toMap(), projectBounds.toMap()) {
                        val active = draggedDrawerProject ?: return@remember null
                        areaBounds.entries.firstOrNull { (_, rect) -> livePointerY in rect.top..rect.bottom }?.key
                            ?: projectBounds.entries.firstOrNull { (pid, rect) ->
                                pid != active.id && livePointerY in rect.top..rect.bottom
                            }?.let { (pid, _) -> projects.find { it.id == pid }?.areaId }
                    }
                    val hoveredProjectId: Long? = remember(draggedDrawerProject, draggedProjectDeltaY, projectBounds.toMap()) {
                        val active = draggedDrawerProject ?: return@remember null
                        projectBounds.entries.firstOrNull { (pid, rect) ->
                            pid != active.id && livePointerY in rect.top..rect.bottom
                        }?.key
                    }
                    val hoveringStandalone = remember(draggedDrawerProject, draggedProjectDeltaY, standaloneDropBounds) {
                        val active = draggedDrawerProject ?: return@remember false
                        val bounds = standaloneDropBounds ?: return@remember false
                        active.areaId != null && livePointerY in bounds.top..bounds.bottom
                    }

                    fun finishProjectDrag() {
                        val active = draggedDrawerProject ?: return
                        val y = draggedStartCenterY + draggedProjectDeltaY
                        val hitProjectEntry = projectBounds.entries.firstOrNull { (pid, rect) ->
                            pid != active.id && y in rect.top..rect.bottom
                        }
                        val hitAreaId = areaBounds.entries.firstOrNull { (_, rect) ->
                            y in rect.top..rect.bottom
                        }?.key
                        val hitStandalone = standaloneDropBounds?.let { y in it.top..it.bottom } == true

                        when {
                            hitAreaId != null && hitAreaId != active.areaId -> {
                                viewModel.moveProjectToArea(active, hitAreaId)
                            }
                            hitProjectEntry != null -> {
                                val targetProj = projects.find { it.id == hitProjectEntry.key }
                                if (targetProj != null) {
                                    if (targetProj.areaId != active.areaId) {
                                        viewModel.moveProjectToArea(active, targetProj.areaId)
                                    } else {
                                        val siblings = projects.filter { it.areaId == active.areaId }.toMutableList()
                                        val fromIdx = siblings.indexOfFirst { it.id == active.id }
                                        val toIdx = siblings.indexOfFirst { it.id == targetProj.id }
                                        if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                            val moved = siblings.removeAt(fromIdx)
                                            siblings.add(toIdx, moved)
                                            viewModel.reorderProjects(siblings)
                                        }
                                    }
                                }
                            }
                            hitStandalone && active.areaId != null -> {
                                viewModel.moveProjectToArea(active, null)
                            }
                        }
                        draggedDrawerProject = null
                        draggedProjectDeltaY = 0f
                    }

                    if (draggedDrawerProject != null) {
                        Text(
                            text = "Drop on an Area to move, or on a Project to reorder",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .containerVerticalDragToReorder(
                                enabled = projects.isNotEmpty(),
                                findItemAt = { pos ->
                                    val hit = projects.firstOrNull { proj ->
                                        projectBounds[proj.id]?.containsPoint(pos) == true
                                    } ?: return@containerVerticalDragToReorder null
                                    val rect = projectBounds[hit.id]!!
                                    DragHit(
                                        id = hit.id,
                                        isDirectHandle = pos.x >= rect.right - drawerHandleZonePx
                                    )
                                },
                                onDragStart = { id, _ ->
                                    val proj = projects.find { it.id == id } ?: return@containerVerticalDragToReorder
                                    drawerFeedback.playCue(SoundCue.DRAG_PICKUP)
                                    draggedDrawerProject = proj
                                    draggedProjectDeltaY = 0f
                                    draggedStartCenterY = projectBounds[proj.id]?.center?.y ?: 0f
                                },
                                onDrag = { deltaY, _ ->
                                    draggedProjectDeltaY += deltaY
                                },
                                onDragEnd = { finishProjectDrag() },
                                onDragCancel = {
                                    draggedDrawerProject = null
                                    draggedProjectDeltaY = 0f
                                }
                            )
                    ) {
                        areas.forEach { area ->
                            val isAreaSelected = currentRoute == Routes.AREA && currentAreaId == area.id
                            val isDropTarget = draggedDrawerProject != null && hoveredAreaId == area.id && draggedDrawerProject?.areaId != area.id
                            val areaTint = if (isEInk) MaterialTheme.colorScheme.primary else area.resolvedColor()
                            Surface(
                                color = if (isDropTarget) areaTint.copy(alpha = 0.12f) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (isDropTarget) 8.dp else 0.dp)
                                    .onGloballyPositioned { coords ->
                                        areaBounds[area.id] = coords.boundsInParent()
                                    }
                            ) {
                                AnimatedDrawerItem(
                                    label = area.title,
                                    icon = TaskMasterIcons.Folder,
                                    emoji = area.iconName,
                                    iconTint = areaTint,
                                    selected = isAreaSelected,
                                    badgeCount = allTasks.count { it.areaId == area.id && !it.isCompleted },
                                    trailingHint = if (isDropTarget) "Drop here" else null,
                                    onClick = { navigateToRoute(Routes.area(area.id)) }
                                )
                            }
                            projects.filter { it.areaId == area.id }.forEach { project ->
                                val isProjectSelected = currentRoute == Routes.PROJECT && currentProjectId == project.id
                                val isDraggingThis = draggedDrawerProject?.id == project.id
                                val isHoveredSibling = draggedDrawerProject != null && hoveredProjectId == project.id && draggedDrawerProject?.areaId == project.areaId
                                val projTint = if (isEInk) MaterialTheme.colorScheme.primary else project.resolvedColor()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDraggingThis) 20f else 0f)
                                        .onGloballyPositioned { coords ->
                                            projectBounds[project.id] = coords.boundsInParent()
                                        }
                                ) {
                                    Surface(
                                        color = when {
                                            isDraggingThis -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            isHoveredSibling -> projTint.copy(alpha = 0.08f)
                                            else -> Color.Transparent
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = if (isDraggingThis) 8.dp else 0.dp)
                                            .graphicsLayer {
                                                translationY = if (isDraggingThis) draggedProjectDeltaY else 0f
                                                scaleX = if (isDraggingThis) 1.015f else 1f
                                                scaleY = if (isDraggingThis) 1.015f else 1f
                                            }
                                    ) {
                                        AnimatedDrawerItem(
                                            label = project.title,
                                            icon = TaskMasterIcons.ViewAgenda,
                                            emoji = project.iconName,
                                            iconTint = projTint,
                                            selected = isProjectSelected && !isDraggingThis,
                                            badgeCount = allTasks.count { it.projectId == project.id && !it.isCompleted },
                                            showDragHandle = true,
                                            indent = true,
                                            onClick = { navigateToRoute(Routes.project(project.id)) }
                                        )
                                    }
                                }
                            }
                        }

                        val standaloneProjects = projects.filter { it.areaId == null }
                        if (draggedDrawerProject != null && draggedDrawerProject?.areaId != null) {
                            Surface(
                                color = if (hoveringStandalone) Things3Blue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .onGloballyPositioned { coords ->
                                        standaloneDropBounds = coords.boundsInParent()
                                    }
                            ) {
                                Text(
                                    text = "Drop here to move out of Area",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hoveringStandalone) Things3Blue else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }

                        standaloneProjects.forEach { project ->
                            val isProjectSelected = currentRoute == Routes.PROJECT && currentProjectId == project.id
                            val isDraggingThis = draggedDrawerProject?.id == project.id
                            val isHoveredSibling = draggedDrawerProject != null && hoveredProjectId == project.id && draggedDrawerProject?.areaId == null
                            val projTint = if (isEInk) MaterialTheme.colorScheme.primary else project.resolvedColor()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDraggingThis) 20f else 0f)
                                    .onGloballyPositioned { coords ->
                                        projectBounds[project.id] = coords.boundsInParent()
                                    }
                            ) {
                                Surface(
                                    color = when {
                                        isDraggingThis -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        isHoveredSibling -> projTint.copy(alpha = 0.08f)
                                        else -> Color.Transparent
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = if (isDraggingThis) 8.dp else 0.dp)
                                        .graphicsLayer {
                                            translationY = if (isDraggingThis) draggedProjectDeltaY else 0f
                                            scaleX = if (isDraggingThis) 1.015f else 1f
                                            scaleY = if (isDraggingThis) 1.015f else 1f
                                        }
                                ) {
                                    AnimatedDrawerItem(
                                        label = project.title,
                                        icon = TaskMasterIcons.ViewAgenda,
                                        emoji = project.iconName,
                                        iconTint = projTint,
                                        selected = isProjectSelected && !isDraggingThis,
                                        badgeCount = allTasks.count { it.projectId == project.id && !it.isCompleted },
                                        showDragHandle = true,
                                        onClick = { navigateToRoute(Routes.project(project.id)) }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))

                    AnimatedDrawerItem(
                        label = "Manage Tags",
                        icon = TaskMasterIcons.Tag,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        selected = currentRoute == Routes.MANAGE_TAGS || currentRoute == Routes.TAG,
                        badgeCount = tags.size,
                        onClick = { navigateToRoute(Routes.MANAGE_TAGS) }
                    )

                    AnimatedDrawerItem(
                        label = "Settings",
                        icon = TaskMasterIcons.Settings,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        selected = showSettingsOverlay,
                        badgeCount = 0,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showSettingsOverlay = true
                        }
                    )
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                NavHost(
                    navController = navController,
                    startDestination = initialStartRoute,
                    enterTransition = {
                        val forward = routeOrder(targetState.destination.route) >= routeOrder(initialState.destination.route)
                        slideInHorizontally(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationMedium),
                            initialOffsetX = { fullWidth -> if (forward) fullWidth / 6 else -fullWidth / 6 }
                        ) + fadeIn(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationMedium)
                        ) + scaleIn(
                            initialScale = 0.97f,
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationMedium)
                        )
                    },
                    exitTransition = {
                        val forward = routeOrder(targetState.destination.route) >= routeOrder(initialState.destination.route)
                        slideOutHorizontally(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast),
                            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 10 else fullWidth / 10 }
                        ) + fadeOut(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast)
                        ) + scaleOut(
                            targetScale = 0.98f,
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast)
                        )
                    },
                    popEnterTransition = {
                        slideInHorizontally(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationMedium),
                            initialOffsetX = { fullWidth -> -fullWidth / 6 }
                        ) + fadeIn(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationMedium)
                        )
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast),
                            targetOffsetX = { fullWidth -> fullWidth / 10 }
                        ) + fadeOut(
                            animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast)
                        )
                    }
                ) {
                    val openMenu: () -> Unit = { scope.launch { drawerState.open() } }
                    val openTask: (Task) -> Unit = { task -> selectedTaskId = task.id }
                    val openTaskFocus: (Task) -> Unit = { task ->
                        timerTargetTaskId = task.id
                        timerSuggestedMinutes = null
                        showTimerSheet = true
                    }
                    val openTaskFocusWithMinutes: (Task, Int?) -> Unit = { task, suggestedMins ->
                        timerTargetTaskId = task.id
                        timerSuggestedMinutes = suggestedMins
                        showTimerSheet = true
                    }
                    val openTimer: () -> Unit = {
                        if (activeSession == null) {
                            timerTargetTaskId = null
                            timerSuggestedMinutes = null
                        }
                        showTimerSheet = true
                    }

                    composable(Routes.INBOX) {
                        InboxScreen(openMenu, openTask, openTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.TODAY) {
                        TodayScreen(
                            onMenuClick = openMenu,
                            onOpenTask = openTask,
                            onStartTaskFocus = openTaskFocusWithMinutes,
                            onOpenFocusTimer = openTimer,
                            onTodayViewModeChange = onTodayViewModeChange,
                            externalQuickAddNonce = quickAddTodayNonce,
                            onConsumeExternalQuickAdd = { quickAddTodayNonce = null },
                            viewModel = viewModel
                        )
                    }
                    composable(Routes.UPCOMING) {
                        UpcomingScreen(openMenu, openTask, openTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.SOMEDAY) {
                        SomedayScreen(openMenu, openTask, openTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.LOGBOOK) {
                        LogbookScreen(
                            onMenuClick = openMenu,
                            onOpenProject = { pid -> navigateToRoute(Routes.project(pid)) },
                            onOpenTask = openTask,
                            onStartTaskFocus = openTaskFocus,
                            onOpenFocusTimer = openTimer,
                            viewModel = viewModel
                        )
                    }
                    composable(Routes.TRASH) {
                        TrashScreen(openMenu, viewModel)
                    }
                    composable(
                        route = Routes.AREA,
                        arguments = listOf(navArgument("areaId") { type = NavType.LongType })
                    ) { entry ->
                        val areaId = entry.arguments?.getLong("areaId") ?: 0L
                        AreaScreen(
                            areaId = areaId,
                            onMenuClick = openMenu,
                            onOpenProject = { pid -> navigateToRoute(Routes.project(pid)) },
                            onOpenTask = openTask,
                            onStartTaskFocus = openTaskFocus,
                            onOpenFocusTimer = openTimer,
                            onNavigateInbox = { navigateToRoute(Routes.INBOX) },
                            viewModel = viewModel
                        )
                    }
                    composable(
                        route = Routes.PROJECT,
                        arguments = listOf(navArgument("projectId") { type = NavType.LongType })
                    ) { entry ->
                        val projectId = entry.arguments?.getLong("projectId") ?: 0L
                        ProjectScreen(
                            projectId = projectId,
                            onMenuClick = openMenu,
                            onOpenTask = openTask,
                            onStartTaskFocus = openTaskFocus,
                            onOpenFocusTimer = openTimer,
                            onNavigateInbox = { navigateToRoute(Routes.INBOX) },
                            viewModel = viewModel
                        )
                    }
                    composable(Routes.MANAGE_TAGS) {
                        ManageTagsScreen(
                            onMenuClick = openMenu,
                            onOpenTag = { tagId -> navigateToRoute(Routes.tag(tagId)) },
                            viewModel = viewModel
                        )
                    }
                    composable(
                        route = Routes.TAG,
                        arguments = listOf(navArgument("tagId") { type = NavType.LongType })
                    ) { entry ->
                        val tagId = entry.arguments?.getLong("tagId") ?: 0L
                        TagScreen(
                            tagId = tagId,
                            onMenuClick = openMenu,
                            onOpenTask = openTask,
                            onStartTaskFocus = openTaskFocus,
                            onOpenFocusTimer = openTimer,
                            onNavigateInbox = { navigateToRoute(Routes.MANAGE_TAGS) },
                            viewModel = viewModel
                        )
                    }
                }
            }

            MiniTimerBar(
                session = activeSession,
                elapsedSeconds = elapsedSeconds,
                linkedTask = timerLinkedTask,
                onPause = viewModel::pauseTimer,
                onResume = viewModel::resumeTimer,
                onComplete = viewModel::completeTimer,
                onExpand = { showTimerSheet = true }
            )
        }
    }

        AnimatedVisibility(
            visible = showSearchOverlay,
            enter = fadeIn(TaskMasterMotion.emphasizedTween(200)),
            exit = fadeOut(TaskMasterMotion.emphasizedTween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            SearchOverlay(
                allTasks = allTasks,
                areas = areas,
                projects = allProjects,
                tags = tags,
                onDismiss = { showSearchOverlay = false },
                onOpenTask = { task -> selectedTaskId = task.id },
                onOpenArea = { areaId -> navigateToRoute(Routes.area(areaId)) },
                onOpenProject = { projectId -> navigateToRoute(Routes.project(projectId)) },
                onToggleComplete = viewModel::toggleComplete,
                onDeleteTask = viewModel::deleteTask,
                onSetPriority = viewModel::setPriority,
                onStartTaskFocus = { task ->
                    timerTargetTaskId = task.id
                    showTimerSheet = true
                }
            )
        }

        var lastVisibleTask by remember { mutableStateOf<Task?>(null) }
        if (selectedTask != null) {
            lastVisibleTask = selectedTask
        }
        AnimatedVisibility(
            visible = selectedTask != null,
            enter = slideInHorizontally(TaskMasterMotion.emphasizedTween(260)) { it / 8 } + fadeIn(TaskMasterMotion.emphasizedTween(200)),
            exit = slideOutHorizontally(TaskMasterMotion.emphasizedTween(190)) { it / 8 } + fadeOut(TaskMasterMotion.emphasizedTween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            val taskToShow = selectedTask ?: lastVisibleTask
            if (taskToShow != null) {
                TaskDetailSheet(
                    task = taskToShow,
                    areas = areas,
                    projects = projects,
                    availableTags = tags,
                    headingsForSelectedProject = headingsForSelectedTask,
                    onDismiss = { selectedTaskId = null },
                    onUpdateTask = viewModel::updateTask,
                    onToggleComplete = viewModel::toggleComplete,
                    onCancelTask = viewModel::cancelTask,
                    onDeleteTask = { viewModel.deleteTask(taskToShow) },
                    onAddSubtask = { title -> viewModel.addSubtask(taskToShow.id, title) },
                    onToggleSubtask = viewModel::toggleSubtask,
                    onDeleteSubtask = viewModel::deleteSubtask,
                    onReorderSubtasks = viewModel::reorderSubtasks,
                    onAddTag = { tagName -> viewModel.addTagToTask(taskToShow.id, tagName) },
                    onRemoveTag = { tagId -> viewModel.removeTagFromTask(taskToShow.id, tagId) },
                    onAddReminder = viewModel::addReminder,
                    onDeleteReminder = viewModel::deleteReminder,
                    onAddAttachment = { type, uri, name, mime, size ->
                        viewModel.addAttachment(taskToShow.id, type, uri, name, mime, size)
                    },
                    onDeleteAttachment = viewModel::deleteAttachment,
                    onCreateArea = { title, cb -> viewModel.addArea(title, onCreated = cb) },
                    onCreateProject = { title, areaId, cb -> viewModel.addProject(title, areaId, onCreated = cb) },
                    onStartTimer = { mode, phase, target ->
                        timerTargetTaskId = taskToShow.id
                        viewModel.startTimer(taskToShow.id, mode, phase, target)
                        selectedTaskId = null
                        showTimerSheet = true
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showSettingsOverlay,
            enter = slideInHorizontally(TaskMasterMotion.emphasizedTween(260)) { it / 6 } + fadeIn(TaskMasterMotion.emphasizedTween(200)),
            exit = slideOutHorizontally(TaskMasterMotion.emphasizedTween(200)) { it / 6 } + fadeOut(TaskMasterMotion.emphasizedTween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            SettingsScreen(
                onBack = { showSettingsOverlay = false },
                onOpenTutorial = { showTutorialOverlay = true }
            )
        }

        AnimatedVisibility(
            visible = showTutorialOverlay,
            enter = fadeIn(TaskMasterMotion.emphasizedTween(220)),
            exit = fadeOut(TaskMasterMotion.emphasizedTween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            AppTutorialOverlay(
                hasExistingTasks = allTasks.isNotEmpty(),
                onAddStarterTasks = {
                    viewModel.addStarterPracticeTasks()
                    showSettingsOverlay = false
                    navigateToRoute(Routes.INBOX)
                },
                onFinish = {
                    showTutorialOverlay = false
                    if (!appPrefs.hasSeenTutorial) {
                        onMarkTutorialSeen()
                    }
                }
            )
        }
        }
    }

    if (showTimerSheet) {
        FocusTimerSheet(
            activeSession = activeSession,
            elapsedSeconds = elapsedSeconds,
            linkedTask = timerLinkedTask,
            dailyStats = dailyStats,
            suggestedMinutes = timerSuggestedMinutes,
            completionPrompt = pomodoroCompletionPrompt,
            onDismissCompletionPrompt = viewModel::dismissPomodoroCompletionPrompt,
            onCustomMinutesChange = onCustomPomodoroMinutesChange,
            onTimerStyleChange = onFocusTimerStyleChange,
            onStart = { mode, phase, target ->
                timerSuggestedMinutes = null
                viewModel.startTimer(
                    taskId = activeSession?.taskId ?: timerTargetTaskId,
                    mode = mode,
                    phase = phase,
                    targetDurationSeconds = target
                )
            },
            onPause = viewModel::pauseTimer,
            onResume = viewModel::resumeTimer,
            onComplete = {
                val wasPomodoro = activeSession?.mode == TimeTrackingMode.POMODORO
                viewModel.completeTimer()
                if (!wasPomodoro) {
                    showTimerSheet = false
                    timerTargetTaskId = null
                    timerSuggestedMinutes = null
                }
            },
            onCancel = {
                viewModel.cancelTimer()
                showTimerSheet = false
                timerTargetTaskId = null
                timerSuggestedMinutes = null
            },
            onDismiss = {
                showTimerSheet = false
                timerSuggestedMinutes = null
                viewModel.dismissPomodoroCompletionPrompt()
                if (activeSession == null) {
                    timerTargetTaskId = null
                }
            }
        )
    }

    if (showNewAreaDialog) {
        AreaProjectEditorDialog(
            dialogTitle = "New Area",
            fieldLabel = "Area name",
            showColorPicker = false,
            confirmLabel = "Create",
            onDismiss = { showNewAreaDialog = false },
            onConfirm = { name, _, emoji ->
                viewModel.addArea(title = name, colorHex = null, iconName = emoji)
                showNewAreaDialog = false
            }
        )
    }

    if (showNewProjectDialog) {
        AreaProjectEditorDialog(
            dialogTitle = "New Project",
            fieldLabel = "Project title",
            confirmLabel = "Create",
            onDismiss = { showNewProjectDialog = false },
            onConfirm = { name, colorHex, emoji ->
                viewModel.addProject(title = name, colorHex = colorHex, iconName = emoji)
                showNewProjectDialog = false
            }
        )
    }
}

@Composable
private fun AnimatedDrawerItem(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    badgeCount: Int,
    emoji: String? = null,
    trailingHint: String? = null,
    showDragHandle: Boolean = false,
    indent: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.14f else 1f,
        animationSpec = TaskMasterMotion.BouncySpringFloat,
        label = "drawerIconScale"
    )
    NavigationDrawerItem(
        label = { Text(label) },
        icon = {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
            ) {
                EntityGlyph(
                    emoji = emoji,
                    fallbackIcon = icon,
                    tint = iconTint,
                    size = 20.dp
                )
            }
        },
        badge = when {
            trailingHint != null -> {
                {
                    Text(
                        text = trailingHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = iconTint
                    )
                }
            }
            showDragHandle || badgeCount > 0 -> {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (badgeCount > 0) {
                            Text(
                                text = badgeCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (showDragHandle) {
                            Icon(
                                imageVector = TaskMasterIcons.DragHandle,
                                contentDescription = "Drag to move or reorder project",
                                tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            else -> null
        },
        selected = selected,
        interactionSource = interactionSource,
        onClick = onClick,
        modifier = Modifier
            .padding(
                start = if (indent) 28.dp else 12.dp,
                end = 12.dp,
                top = 1.dp,
                bottom = 1.dp
            )
            .pressScale(interactionSource, pressedScale = 0.96f)
    )
}
