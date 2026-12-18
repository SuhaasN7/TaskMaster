package com.suhaas.taskmaster.ui.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.ui.components.FocusTimerSheet
import com.suhaas.taskmaster.ui.components.MiniTimerBar
import com.suhaas.taskmaster.ui.components.TaskDetailSheet
import com.suhaas.taskmaster.ui.components.pressScale
import com.suhaas.taskmaster.ui.screens.AnytimeScreen
import com.suhaas.taskmaster.ui.screens.AreaScreen
import com.suhaas.taskmaster.ui.screens.CreateNamedEntityDialog
import com.suhaas.taskmaster.ui.screens.InboxScreen
import com.suhaas.taskmaster.ui.screens.LocalSnackbarHostState
import com.suhaas.taskmaster.ui.screens.LogbookScreen
import com.suhaas.taskmaster.ui.screens.ProjectScreen
import com.suhaas.taskmaster.ui.screens.SomedayScreen
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import com.suhaas.taskmaster.ui.screens.TodayScreen
import com.suhaas.taskmaster.ui.screens.UpcomingScreen
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

object Routes {
    const val INBOX = "inbox"
    const val TODAY = "today"
    const val UPCOMING = "upcoming"
    const val ANYTIME = "anytime"
    const val SOMEDAY = "someday"
    const val LOGBOOK = "logbook"
    const val AREA = "area/{areaId}"
    const val PROJECT = "project/{projectId}"

    fun area(areaId: Long) = "area/$areaId"
    fun project(projectId: Long) = "project/$projectId"
}

private data class DrawerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val order: Int
)

private val smartDestinations = listOf(
    DrawerDestination(Routes.INBOX, "Inbox", Icons.Rounded.Inbox, Things3Blue, 0),
    DrawerDestination(Routes.TODAY, "Today", Icons.Rounded.Star, Things3TodayYellow, 1),
    DrawerDestination(Routes.UPCOMING, "Upcoming", Icons.Rounded.DateRange, PriorityHighColor, 2),
    DrawerDestination(Routes.ANYTIME, "Anytime", Icons.Rounded.Layers, Things3AnytimeTeal, 3),
    DrawerDestination(Routes.SOMEDAY, "Someday", Icons.Rounded.Archive, Things3SomedayAmber, 4),
    DrawerDestination(Routes.LOGBOOK, "Logbook", Icons.AutoMirrored.Rounded.MenuBook, Things3LogbookGreen, 5)
)

private fun routeOrder(route: String?): Int =
    smartDestinations.find { it.route == route }?.order ?: 10

@Composable
fun AppNavigation(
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

    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.deletedTaskEvents.collectLatest { deletedTask ->
            val shortTitle = if (deletedTask.title.length > 32) {
                "${deletedTask.title.take(31)}…"
            } else {
                deletedTask.title
            }
            val result = snackbarHostState.showSnackbar(
                message = "Deleted \"$shortTitle\"",
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreTask(deletedTask)
            }
        }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.INBOX
    val currentAreaId = backStackEntry?.arguments?.getLong("areaId")
    val currentProjectId = backStackEntry?.arguments?.getLong("projectId")

    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()
    val inboxTasks by viewModel.inboxTasks.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayTasks.collectAsStateWithLifecycle()
    val eveningTasks by viewModel.eveningTasks.collectAsStateWithLifecycle()
    val areas by viewModel.areas.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeTimeSession.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.timerElapsedSeconds.collectAsStateWithLifecycle()

    var selectedTaskId by remember { mutableStateOf<Long?>(null) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var timerTargetTaskId by remember { mutableStateOf<Long?>(null) }
    var showNewAreaDialog by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }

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

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    smartDestinations.forEach { destination ->
                        val selected = currentRoute == destination.route
                        val badgeCount = when (destination.route) {
                            Routes.INBOX -> inboxTasks.size
                            Routes.TODAY -> todayTasks.count { !it.isCompleted } + eveningTasks.count { !it.isCompleted }
                            else -> 0
                        }
                        AnimatedDrawerItem(
                            label = destination.label,
                            icon = destination.icon,
                            iconTint = destination.tint,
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
                        icon = Icons.Rounded.Timer,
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
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Area")
                            }
                            TextButton(onClick = { showNewProjectDialog = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Project")
                            }
                        }
                    }

                    areas.forEach { area ->
                        val isAreaSelected = currentRoute == Routes.AREA && currentAreaId == area.id
                        AnimatedDrawerItem(
                            label = area.title,
                            icon = Icons.Rounded.Folder,
                            iconTint = Things3AnytimeTeal,
                            selected = isAreaSelected,
                            badgeCount = allTasks.count { it.areaId == area.id && !it.isCompleted },
                            onClick = { navigateToRoute(Routes.area(area.id)) }
                        )
                        projects.filter { it.areaId == area.id }.forEach { project ->
                            val isProjectSelected = currentRoute == Routes.PROJECT && currentProjectId == project.id
                            AnimatedDrawerItem(
                                label = project.title,
                                icon = Icons.Rounded.ViewAgenda,
                                iconTint = Things3Blue,
                                selected = isProjectSelected,
                                badgeCount = allTasks.count { it.projectId == project.id && !it.isCompleted },
                                indent = true,
                                onClick = { navigateToRoute(Routes.project(project.id)) }
                            )
                        }
                    }

                    projects.filter { it.areaId == null }.forEach { project ->
                        val isProjectSelected = currentRoute == Routes.PROJECT && currentProjectId == project.id
                        AnimatedDrawerItem(
                            label = project.title,
                            icon = Icons.Rounded.ViewAgenda,
                            iconTint = Things3Blue,
                            selected = isProjectSelected,
                            badgeCount = allTasks.count { it.projectId == project.id && !it.isCompleted },
                            onClick = { navigateToRoute(Routes.project(project.id)) }
                        )
                    }
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.INBOX,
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
                    val startTaskFocus: (Task) -> Unit = { task ->
                        timerTargetTaskId = task.id
                        viewModel.startTimer(
                            taskId = task.id,
                            mode = TimeTrackingMode.POMODORO,
                            phase = PomodoroPhase.FOCUS
                        )
                        showTimerSheet = true
                    }
                    val openTimer: () -> Unit = { showTimerSheet = true }

                    composable(Routes.INBOX) {
                        InboxScreen(openMenu, openTask, startTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.TODAY) {
                        TodayScreen(openMenu, openTask, startTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.UPCOMING) {
                        UpcomingScreen(openMenu, openTask, startTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.ANYTIME) {
                        AnytimeScreen(openMenu, openTask, startTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.SOMEDAY) {
                        SomedayScreen(openMenu, openTask, startTaskFocus, openTimer, viewModel)
                    }
                    composable(Routes.LOGBOOK) {
                        LogbookScreen(openMenu, openTask, startTaskFocus, openTimer, viewModel)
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
                            onStartTaskFocus = startTaskFocus,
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
                            onStartTaskFocus = startTaskFocus,
                            onOpenFocusTimer = openTimer,
                            onNavigateInbox = { navigateToRoute(Routes.INBOX) },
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
    }

    if (selectedTask != null) {
        TaskDetailSheet(
            task = selectedTask,
            areas = areas,
            projects = projects,
            headingsForSelectedProject = headingsForSelectedTask,
            onDismiss = { selectedTaskId = null },
            onUpdateTask = viewModel::updateTask,
            onToggleComplete = viewModel::toggleComplete,
            onCancelTask = viewModel::cancelTask,
            onDeleteTask = { viewModel.deleteTask(selectedTask) },
            onAddSubtask = { title -> viewModel.addSubtask(selectedTask.id, title) },
            onToggleSubtask = viewModel::toggleSubtask,
            onDeleteSubtask = viewModel::deleteSubtask,
            onAddReminder = viewModel::addReminder,
            onDeleteReminder = viewModel::deleteReminder,
            onAddAttachment = { type, uri, name, mime, size ->
                viewModel.addAttachment(selectedTask.id, type, uri, name, mime, size)
            },
            onDeleteAttachment = viewModel::deleteAttachment,
            onStartTimer = { mode, phase, target ->
                timerTargetTaskId = selectedTask.id
                viewModel.startTimer(selectedTask.id, mode, phase, target)
                selectedTaskId = null
                showTimerSheet = true
            }
        )
    }

    if (showTimerSheet) {
        FocusTimerSheet(
            activeSession = activeSession,
            elapsedSeconds = elapsedSeconds,
            linkedTask = timerLinkedTask,
            onStart = { mode, phase, target ->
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
                viewModel.completeTimer()
                showTimerSheet = false
            },
            onCancel = {
                viewModel.cancelTimer()
                showTimerSheet = false
            },
            onDismiss = { showTimerSheet = false }
        )
    }

    if (showNewAreaDialog) {
        CreateNamedEntityDialog(
            dialogTitle = "New Area",
            fieldLabel = "Area name",
            onDismiss = { showNewAreaDialog = false },
            onConfirm = { name ->
                viewModel.addArea(name)
                showNewAreaDialog = false
            }
        )
    }

    if (showNewProjectDialog) {
        CreateNamedEntityDialog(
            dialogTitle = "New Project",
            fieldLabel = "Project title",
            onDismiss = { showNewProjectDialog = false },
            onConfirm = { name ->
                viewModel.addProject(name)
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
            )
        },
        badge = if (badgeCount > 0) {
            {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            null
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
