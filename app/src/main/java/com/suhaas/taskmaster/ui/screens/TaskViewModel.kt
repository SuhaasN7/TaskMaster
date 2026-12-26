package com.suhaas.taskmaster.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.suhaas.taskmaster.audio.FeedbackManager
import com.suhaas.taskmaster.audio.NoOpFeedbackManager
import com.suhaas.taskmaster.audio.SoundCue
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Attachment
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.NewTaskDraft
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ProjectHeading
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.Reminder
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Subtask
import com.suhaas.taskmaster.domain.model.Tag
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.domain.time.ClockProvider
import com.suhaas.taskmaster.notification.FocusTimerController
import com.suhaas.taskmaster.notification.ReminderScheduler
import com.suhaas.taskmaster.widget.NoOpWidgetUpdater
import com.suhaas.taskmaster.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

data class DailyFocusStats(
    val completedToday: Int = 0,
    val focusedSecondsToday: Int = 0,
    val currentStreakDays: Int = 0,
    val totalCompleted: Int = 0
)

data class PomodoroCompletionPrompt(
    val completedPhase: PomodoroPhase,
    val taskId: Long?,
    val completedAtMillis: Long
) {
    val suggestsBreak: Boolean get() = completedPhase == PomodoroPhase.FOCUS
    val nextPhase: PomodoroPhase
        get() = if (suggestsBreak) PomodoroPhase.SHORT_BREAK else PomodoroPhase.FOCUS
}

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val reminderScheduler: ReminderScheduler,
    private val focusTimerController: FocusTimerController,
    private val clockProvider: ClockProvider,
    private val feedbackManager: FeedbackManager = NoOpFeedbackManager,
    private val widgetUpdater: WidgetUpdater = NoOpWidgetUpdater
) : ViewModel() {

    private val _currentEpochDay = MutableStateFlow(clockProvider.today().toEpochDay())
    val currentEpochDay: StateFlow<Long> = _currentEpochDay.asStateFlow()

    private val _currentTimeMillis = MutableStateFlow(clockProvider.nowMillis())
    val currentTimeMillis: StateFlow<Long> = _currentTimeMillis.asStateFlow()

    val tasks: StateFlow<List<Task>> = repository.getTasks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val inboxTasks: StateFlow<List<Task>> = tasks
        .map { list ->
            list.filter {
                it.status == TaskStatus.OPEN && it.scheduleBucket == ScheduleBucket.INBOX
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayTasks: StateFlow<List<Task>> = combine(tasks, currentEpochDay) { list, today ->
        sortTodayListByTime(
            list.filter { task ->
                val isEvening = task.scheduleBucket == ScheduleBucket.EVENING
                val isOverdueOpen = task.status == TaskStatus.OPEN &&
                    task.scheduledDateEpochDay != null &&
                    task.scheduledDateEpochDay < today
                if (isOverdueOpen) return@filter false
                val scheduledForToday = task.scheduledDateEpochDay == today
                val isTodayBucket = task.scheduleBucket == ScheduleBucket.TODAY &&
                    (task.scheduledDateEpochDay == null || task.scheduledDateEpochDay == today)
                val openToday = task.status == TaskStatus.OPEN && !isEvening && (isTodayBucket || scheduledForToday)
                val completedToday = task.status == TaskStatus.COMPLETED && !isEvening && isCompletedToday(task, today) &&
                    (task.scheduleBucket == ScheduleBucket.TODAY ||
                        (task.scheduledDateEpochDay != null && task.scheduledDateEpochDay <= today))
                openToday || completedToday
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eveningTasks: StateFlow<List<Task>> = combine(tasks, currentEpochDay) { list, today ->
        sortTodayListByTime(
            list.filter { task ->
                val isOverdueOpen = task.status == TaskStatus.OPEN &&
                    task.scheduledDateEpochDay != null &&
                    task.scheduledDateEpochDay < today
                !isOverdueOpen &&
                    task.scheduleBucket == ScheduleBucket.EVENING &&
                    (task.status == TaskStatus.OPEN || isCompletedToday(task, today))
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingTasks: StateFlow<List<Task>> = combine(
        tasks,
        currentEpochDay,
        currentTimeMillis
    ) { list, today, nowMillis ->
        val zone = clockProvider.zoneId()
        list.mapNotNull { task ->
            val targetDay = resolveUpcomingEpochDay(
                task = task,
                todayEpochDay = today,
                nowMillis = nowMillis,
                zoneId = zone
            ) ?: return@mapNotNull null
            task to targetDay
        }.sortedWith(
            compareBy<Pair<Task, Long>> { it.second }
                .thenBy { (task, targetDay) ->
                    resolveUpcomingSortMinutes(
                        task = task,
                        upcomingEpochDay = targetDay,
                        todayEpochDay = today,
                        nowMillis = nowMillis,
                        zoneId = zone
                    )
                }
                .thenByDescending { it.first.priority.level }
        ).map { it.first }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun upcomingEpochDayFor(task: Task): Long? = resolveUpcomingEpochDay(
        task = task,
        todayEpochDay = _currentEpochDay.value,
        nowMillis = _currentTimeMillis.value,
        zoneId = clockProvider.zoneId()
    )

    val overdueTasks: StateFlow<List<Task>> = combine(tasks, currentEpochDay) { list, today ->
        list.filter { task ->
            task.status == TaskStatus.OPEN &&
                task.scheduledDateEpochDay != null &&
                task.scheduledDateEpochDay < today
        }.sortedWith(
            compareBy<Task> { it.scheduledDateEpochDay }
                .thenByDescending { it.priority.level }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val somedayTasks: StateFlow<List<Task>> = tasks
        .map { list ->
            list.filter {
                it.status == TaskStatus.OPEN && it.scheduleBucket == ScheduleBucket.SOMEDAY
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logbookTasks: StateFlow<List<Task>> = tasks
        .map { list ->
            list.filter {
                it.status == TaskStatus.COMPLETED || it.status == TaskStatus.CANCELED
            }.sortedByDescending { it.completedAt ?: it.updatedAt }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedTasks: StateFlow<List<Task>> = repository.getDeletedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val areas: StateFlow<List<Area>> = repository.getAreas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<Project>> = repository.getProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tags: StateFlow<List<Tag>> = repository.getTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProjects: StateFlow<List<Project>> = projects
        .map { list -> list.filter { it.status == TaskStatus.OPEN } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedProjects: StateFlow<List<Project>> = projects
        .map { list ->
            list.filter { it.status == TaskStatus.COMPLETED }
                .sortedByDescending { it.completedAt ?: it.updatedAt }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTimeSession: StateFlow<TimeSession?> = repository.getActiveTimeSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dailyFocusStats: StateFlow<DailyFocusStats> = combine(
        tasks,
        currentEpochDay,
        repository.getSessionsInRange(0L, Long.MAX_VALUE)
    ) { allTasks, todayDay, allSessions ->
        val zone = clockProvider.zoneId()
        val completedTasks = allTasks.filter { it.status == TaskStatus.COMPLETED }
        val completedDays = completedTasks.mapNotNull { t ->
            t.completedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toEpochDay() }
        }.toSet()
        val completedToday = completedTasks.count { t ->
            val ts = t.completedAt ?: return@count false
            Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().toEpochDay() == todayDay
        }
        val focusedSecondsToday = allSessions
            .filter { session ->
                (session.phase == PomodoroPhase.FOCUS || session.phase == PomodoroPhase.FREE_TRACK) &&
                    Instant.ofEpochMilli(session.startedAtMillis).atZone(zone).toLocalDate().toEpochDay() == todayDay
            }
            .sumOf { it.elapsedSeconds }

        var streak = 0
        var cursor = if (todayDay in completedDays) todayDay else todayDay - 1
        while (cursor in completedDays) {
            streak++
            cursor--
        }

        DailyFocusStats(
            completedToday = completedToday,
            focusedSecondsToday = focusedSecondsToday,
            currentStreakDays = streak,
            totalCompleted = completedTasks.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyFocusStats())

    private val _timerElapsedSeconds = MutableStateFlow(0)
    val timerElapsedSeconds: StateFlow<Int> = _timerElapsedSeconds.asStateFlow()

    private val _pomodoroCompletionPrompt = MutableStateFlow<PomodoroCompletionPrompt?>(null)
    val pomodoroCompletionPrompt: StateFlow<PomodoroCompletionPrompt?> = _pomodoroCompletionPrompt.asStateFlow()

    private val _deletedTaskEvents = MutableSharedFlow<Task>(extraBufferCapacity = 1)
    val deletedTaskEvents: SharedFlow<Task> = _deletedTaskEvents.asSharedFlow()

    private val _deletedBatchEvents = MutableSharedFlow<List<Task>>(extraBufferCapacity = 1)
    val deletedBatchEvents: SharedFlow<List<Task>> = _deletedBatchEvents.asSharedFlow()

    private var tickerJob: Job? = null

    init {
        observeActiveTimer()
        scheduleMidnightRollover()
        purgeExpiredTrash()
    }

    private fun observeActiveTimer() {
        viewModelScope.launch {
            activeTimeSession.collectLatest { session ->
                tickerJob?.cancel()
                if (session == null) {
                    _timerElapsedSeconds.value = 0
                    focusTimerController.syncSession(null, null)
                } else {
                    val now = clockProvider.nowMillis()
                    val currentElapsed = session.computeElapsedSeconds(now)
                    _timerElapsedSeconds.value = currentElapsed

                    if (session.isPomodoroExpired(now)) {
                        val target = session.targetDurationSeconds ?: currentElapsed
                        repository.updateTimeSession(
                            session.copy(
                                status = TimeSessionStatus.COMPLETED,
                                elapsedSeconds = target,
                                endedAtMillis = now
                            )
                        )
                        feedbackManager.playCue(SoundCue.POMODORO_COMPLETE)
                        if (session.mode == TimeTrackingMode.POMODORO) {
                            _pomodoroCompletionPrompt.value = PomodoroCompletionPrompt(
                                completedPhase = session.phase,
                                taskId = session.taskId,
                                completedAtMillis = now
                            )
                        }
                        focusTimerController.syncSession(null, null)
                        widgetUpdater.refreshAllWidgets()
                        return@collectLatest
                    }

                    val linkedTitle = session.taskId?.let { id ->
                        tasks.value.find { it.id == id }?.title
                            ?: repository.getTaskSnapshot(id)?.title
                    }
                    focusTimerController.syncSession(session, linkedTitle)

                    if (session.status == TimeSessionStatus.RUNNING) {
                        tickerJob = viewModelScope.launch {
                            while (true) {
                                delay(1000L)
                                val tickNow = clockProvider.nowMillis()
                                val updatedElapsed = session.computeElapsedSeconds(tickNow)
                                _timerElapsedSeconds.value = updatedElapsed
                                if (session.isPomodoroExpired(tickNow)) {
                                    val target = session.targetDurationSeconds ?: updatedElapsed
                                    repository.updateTimeSession(
                                        session.copy(
                                            status = TimeSessionStatus.COMPLETED,
                                            elapsedSeconds = target,
                                            endedAtMillis = tickNow
                                        )
                                    )
                                    feedbackManager.playCue(SoundCue.POMODORO_COMPLETE)
                                    if (session.mode == TimeTrackingMode.POMODORO) {
                                        _pomodoroCompletionPrompt.value = PomodoroCompletionPrompt(
                                            completedPhase = session.phase,
                                            taskId = session.taskId,
                                            completedAtMillis = tickNow
                                        )
                                    }
                                    widgetUpdater.refreshAllWidgets()
                                    break
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun scheduleMidnightRollover() {
        viewModelScope.launch {
            while (true) {
                val nowMillis = clockProvider.nowMillis()
                val zone = clockProvider.zoneId()
                val nextMidnightMillis = clockProvider.today()
                    .plusDays(1)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
                val waitMillis = (nextMidnightMillis - nowMillis).coerceAtLeast(1_000L)
                delay(waitMillis)
                refreshCurrentDate()
            }
        }
    }

    fun refreshCurrentDate() {
        val todayEpoch = clockProvider.today().toEpochDay()
        _currentTimeMillis.value = clockProvider.nowMillis()
        if (_currentEpochDay.value != todayEpoch) {
            _currentEpochDay.value = todayEpoch
            widgetUpdater.refreshAllWidgets()
        }
        val active = activeTimeSession.value
        if (active != null && active.status == TimeSessionStatus.RUNNING) {
            _timerElapsedSeconds.value = active.computeElapsedSeconds(clockProvider.nowMillis())
        }
        purgeExpiredTrash()
    }

    fun refreshCurrentTime() {
        val todayEpoch = clockProvider.today().toEpochDay()
        _currentTimeMillis.value = clockProvider.nowMillis()
        if (_currentEpochDay.value != todayEpoch) {
            _currentEpochDay.value = todayEpoch
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun purgeExpiredTrash() {
        viewModelScope.launch {
            val cutoff = clockProvider.nowMillis() - TRASH_RETENTION_MILLIS
            repository.purgeExpiredTrash(cutoff)
        }
    }

    // --- Task CRUD ---

    fun addTask(
        title: String,
        dueDate: Long? = null,
        scheduledDateEpochDay: Long? = null,
        priority: Priority = Priority.NONE,
        notes: String = "",
        scheduleBucket: ScheduleBucket? = null,
        scheduledTimeMinutes: Int? = null,
        endDateEpochDay: Long? = null,
        endTimeMinutes: Int? = null,
        deadlineEpochDay: Long? = null,
        deadlineTimeMinutes: Int? = null,
        areaId: Long? = null,
        projectId: Long? = null,
        headingId: Long? = null,
        recurrenceRule: RecurrenceRule = RecurrenceRule()
    ) {
        if (title.isBlank()) return
        refreshCurrentTime()
        viewModelScope.launch {
            repository.addTask(
                title = title.trim(),
                dueDate = dueDate,
                scheduledDateEpochDay = scheduledDateEpochDay,
                priority = priority,
                notes = notes,
                scheduleBucket = scheduleBucket,
                scheduledTimeMinutes = scheduledTimeMinutes,
                endDateEpochDay = endDateEpochDay,
                endTimeMinutes = endTimeMinutes,
                deadlineEpochDay = deadlineEpochDay,
                deadlineTimeMinutes = deadlineTimeMinutes,
                areaId = areaId,
                projectId = projectId,
                headingId = headingId,
                recurrenceRule = recurrenceRule
            )
            feedbackManager.playCue(SoundCue.TASK_SAVED)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun addTaskDraft(draft: NewTaskDraft) {
        if (draft.title.isBlank()) return
        refreshCurrentTime()
        viewModelScope.launch {
            val created = repository.createTaskWithExtras(draft)
            val now = clockProvider.nowMillis()
            created.createdReminders
                .filter { it.isEnabled && !it.isTriggered && it.triggerAtMillis > now }
                .forEach { reminder ->
                    reminderScheduler.scheduleReminder(
                        reminderId = reminder.id,
                        taskTitle = created.title,
                        taskNotes = created.notes,
                        triggerAtMillis = reminder.triggerAtMillis
                    )
                }
            feedbackManager.playCue(SoundCue.TASK_SAVED)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun updateTask(task: Task) {
        refreshCurrentTime()
        viewModelScope.launch {
            repository.updateTask(task)
            if (task.status == TaskStatus.OPEN) {
                rescheduleFutureReminders(task)
            } else {
                cancelTaskReminders(task)
            }
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun toggleComplete(task: Task) {
        viewModelScope.launch {
            val completing = !task.isCompleted
            repository.toggleComplete(task, completionDate = clockProvider.today())
            if (completing) {
                cancelTaskReminders(task)
                feedbackManager.playCue(SoundCue.TASK_COMPLETE)
            } else {
                rescheduleFutureReminders(task)
                feedbackManager.performLightTickHaptic()
            }
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun cancelTask(task: Task) {
        viewModelScope.launch {
            val now = clockProvider.nowMillis()
            val nextStatus = if (task.status == TaskStatus.CANCELED) TaskStatus.OPEN else TaskStatus.CANCELED
            val updated = task.copy(
                status = nextStatus,
                completedAt = if (nextStatus == TaskStatus.CANCELED) now else null
            )
            repository.updateTask(updated)
            if (nextStatus == TaskStatus.CANCELED) {
                cancelTaskReminders(updated)
            } else {
                rescheduleFutureReminders(updated)
            }
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            cancelTaskReminders(task)
            repository.softDeleteTask(task, deletedAtMillis = clockProvider.nowMillis())
            feedbackManager.playCue(SoundCue.SWIPE_DELETE)
            _deletedTaskEvents.tryEmit(task)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun restoreTask(task: Task) {
        viewModelScope.launch {
            repository.restoreTask(task)
            if (task.status == TaskStatus.OPEN) {
                rescheduleFutureReminders(task)
            }
            feedbackManager.performLightTickHaptic()
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun permanentlyDeleteTask(task: Task) {
        viewModelScope.launch {
            cancelTaskReminders(task)
            repository.permanentlyDeleteTask(task)
            feedbackManager.playCue(SoundCue.SWIPE_DELETE)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            trashedTasks.value.forEach { cancelTaskReminders(it) }
            repository.emptyTrash()
            feedbackManager.playCue(SoundCue.SWIPE_DELETE)
        }
    }

    fun bulkMoveToToday(selectedTasks: List<Task>) {
        if (selectedTasks.isEmpty()) return
        viewModelScope.launch {
            repository.bulkMoveToToday(selectedTasks, todayEpochDay = clockProvider.today().toEpochDay())
            feedbackManager.playCue(SoundCue.TASK_SAVED)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun bulkAssignAreaProject(selectedTasks: List<Task>, areaId: Long?, projectId: Long?) {
        if (selectedTasks.isEmpty()) return
        viewModelScope.launch {
            repository.bulkAssignAreaProject(selectedTasks, areaId = areaId, projectId = projectId)
            feedbackManager.playCue(SoundCue.TASK_SAVED)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun bulkSetPriority(selectedTasks: List<Task>, priority: Priority) {
        if (selectedTasks.isEmpty()) return
        viewModelScope.launch {
            repository.bulkSetPriority(selectedTasks, priority = priority)
            feedbackManager.playCue(SoundCue.TASK_SAVED)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun bulkDeleteTasks(selectedTasks: List<Task>) {
        if (selectedTasks.isEmpty()) return
        viewModelScope.launch {
            selectedTasks.forEach { cancelTaskReminders(it) }
            repository.softDeleteTasks(
                taskIds = selectedTasks.map { it.id },
                deletedAtMillis = clockProvider.nowMillis()
            )
            feedbackManager.playCue(SoundCue.SWIPE_DELETE)
            _deletedBatchEvents.tryEmit(selectedTasks)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun bulkRestoreTasks(selectedTasks: List<Task>) {
        if (selectedTasks.isEmpty()) return
        viewModelScope.launch {
            repository.restoreTasks(selectedTasks.map { it.id })
            selectedTasks.filter { it.status == TaskStatus.OPEN }.forEach { rescheduleFutureReminders(it) }
            feedbackManager.performLightTickHaptic()
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun setPriority(task: Task, priority: Priority) {
        updateTask(task.copy(priority = priority))
    }

    // --- Areas & Projects & Headings ---

    fun headingsForProject(projectId: Long): Flow<List<ProjectHeading>> =
        repository.getHeadingsForProject(projectId)

    fun addArea(
        title: String,
        colorHex: Long? = null,
        iconName: String? = null,
        onCreated: (Long) -> Unit = {}
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repository.addArea(
                Area(
                    title = title.trim(),
                    colorHex = colorHex,
                    iconName = iconName
                )
            )
            onCreated(id)
        }
    }

    fun updateArea(area: Area) {
        viewModelScope.launch { repository.updateArea(area) }
    }

    fun deleteArea(area: Area) {
        viewModelScope.launch { repository.deleteArea(area) }
    }

    fun addProject(
        title: String,
        areaId: Long? = null,
        notes: String = "",
        colorHex: Long? = null,
        iconName: String? = null,
        onCreated: (Long) -> Unit = {}
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repository.addProject(
                Project(
                    title = title.trim(),
                    areaId = areaId,
                    notes = notes,
                    colorHex = colorHex,
                    iconName = iconName
                )
            )
            onCreated(id)
        }
    }

    fun reorderTasks(orderedTasks: List<Task>) {
        viewModelScope.launch {
            repository.reorderTasks(orderedTasks)
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun reorderSubtasks(orderedSubtasks: List<Subtask>) {
        viewModelScope.launch { repository.reorderSubtasks(orderedSubtasks) }
    }

    fun reorderProjects(orderedProjects: List<Project>) {
        viewModelScope.launch { repository.reorderProjects(orderedProjects) }
    }

    fun moveProjectToArea(project: Project, targetAreaId: Long?) {
        viewModelScope.launch { repository.moveProjectToArea(project, targetAreaId) }
    }

    fun updateProject(project: Project) {
        viewModelScope.launch { repository.updateProject(project) }
    }

    fun toggleProjectComplete(project: Project) {
        val completing = project.status != TaskStatus.COMPLETED
        val nextStatus = if (completing) TaskStatus.COMPLETED else TaskStatus.OPEN
        updateProject(
            project.copy(
                status = nextStatus,
                completedAt = if (completing) clockProvider.nowMillis() else null
            )
        )
        if (completing) {
            feedbackManager.playCue(SoundCue.TASK_COMPLETE)
        } else {
            feedbackManager.performLightTickHaptic()
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch { repository.deleteProject(project) }
    }

    fun addHeading(projectId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addHeading(ProjectHeading(projectId = projectId, title = title.trim()))
        }
    }

    fun deleteHeading(heading: ProjectHeading) {
        viewModelScope.launch { repository.deleteHeading(heading) }
    }

    // --- Subtasks ---

    fun addSubtask(taskId: Long, title: String, sortOrder: Int = 0) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addSubtask(taskId = taskId, title = title.trim(), sortOrder = sortOrder)
        }
    }

    fun toggleSubtask(subtask: Subtask) {
        viewModelScope.launch {
            val completing = !subtask.isCompleted
            repository.toggleSubtask(subtask)
            if (completing) {
                feedbackManager.playCue(SoundCue.SUBTASK_TICK)
            } else {
                feedbackManager.performLightTickHaptic()
            }
        }
    }

    fun deleteSubtask(subtask: Subtask) {
        viewModelScope.launch { repository.deleteSubtask(subtask) }
    }

    // --- Reminders ---

    fun addReminder(task: Task, triggerAtMillis: Long, offsetMinutesBefore: Int? = null) {
        refreshCurrentTime()
        viewModelScope.launch {
            val reminderId = repository.addReminder(
                Reminder(
                    taskId = task.id,
                    triggerAtMillis = triggerAtMillis,
                    offsetMinutesBefore = offsetMinutesBefore
                )
            )
            if (task.status == TaskStatus.OPEN && triggerAtMillis > clockProvider.nowMillis()) {
                reminderScheduler.scheduleReminder(
                    reminderId = reminderId,
                    taskTitle = task.title,
                    taskNotes = task.notes,
                    triggerAtMillis = triggerAtMillis
                )
            }
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(reminder.id)
            repository.deleteReminder(reminder)
        }
    }

    private fun cancelTaskReminders(task: Task) {
        task.reminders.forEach { reminderScheduler.cancelReminder(it.id) }
    }

    private fun rescheduleFutureReminders(task: Task) {
        val now = clockProvider.nowMillis()
        task.reminders
            .filter { it.isEnabled && !it.isTriggered && it.triggerAtMillis > now }
            .forEach { reminder ->
                reminderScheduler.scheduleReminder(
                    reminderId = reminder.id,
                    taskTitle = task.title,
                    taskNotes = task.notes,
                    triggerAtMillis = reminder.triggerAtMillis
                )
            }
    }

    // --- Attachments ---

    fun addAttachment(
        taskId: Long,
        type: AttachmentType,
        uri: String,
        displayName: String,
        mimeType: String? = null,
        sizeBytes: Long? = null
    ) {
        if (uri.isBlank()) return
        viewModelScope.launch {
            repository.addAttachment(
                Attachment(
                    taskId = taskId,
                    type = type,
                    uri = uri.trim(),
                    displayName = displayName.ifBlank { uri.trim() },
                    mimeType = mimeType,
                    sizeBytes = sizeBytes
                )
            )
        }
    }

    fun deleteAttachment(attachment: Attachment) {
        viewModelScope.launch { repository.deleteAttachment(attachment) }
    }

    // --- Tags ---

    fun createTag(rawName: String) {
        viewModelScope.launch {
            val created = repository.getOrCreateTag(rawName)
            if (created != null) {
                feedbackManager.performLightTickHaptic()
            }
        }
    }

    fun addTagToTask(taskId: Long, rawName: String) {
        viewModelScope.launch {
            repository.addTagToTask(taskId, rawName)
            feedbackManager.performLightTickHaptic()
        }
    }

    fun removeTagFromTask(taskId: Long, tagId: Long) {
        viewModelScope.launch {
            repository.removeTagFromTask(taskId, tagId)
            feedbackManager.performLightTickHaptic()
        }
    }

    fun toggleTagOnTask(task: Task, tag: Tag) {
        val hasTag = task.tags.any { it.id == tag.id }
        if (hasTag) {
            removeTagFromTask(task.id, tag.id)
        } else {
            addTagToTask(task.id, tag.name)
        }
    }

    fun deleteTag(tag: Tag) {
        viewModelScope.launch {
            repository.deleteTag(tag)
        }
    }

    // --- Pomodoro & Simple Time Tracker ---

    fun dismissPomodoroCompletionPrompt() {
        _pomodoroCompletionPrompt.value = null
    }

    fun moveTaskToDate(
        task: Task,
        epochDay: Long,
        startTimeMinutes: Int? = task.scheduledTimeMinutes,
        endTimeMinutes: Int? = task.endTimeMinutes
    ) {
        val todayEpoch = clockProvider.today().toEpochDay()
        val bucket = when {
            epochDay <= todayEpoch -> ScheduleBucket.TODAY
            else -> ScheduleBucket.SCHEDULED
        }
        updateTask(
            task.copy(
                scheduleBucket = bucket,
                scheduledDateEpochDay = epochDay,
                scheduledTimeMinutes = startTimeMinutes,
                endDateEpochDay = if (endTimeMinutes != null) epochDay else null,
                endTimeMinutes = endTimeMinutes
            )
        )
    }

    fun moveTaskToSomeday(task: Task) {
        updateTask(
            task.copy(
                scheduleBucket = ScheduleBucket.SOMEDAY,
                scheduledDateEpochDay = null,
                scheduledTimeMinutes = null,
                endDateEpochDay = null,
                endTimeMinutes = null
            )
        )
    }

    fun scheduleTaskTimeSlot(
        task: Task,
        epochDay: Long,
        startTimeMinutes: Int,
        durationMinutes: Int? = null
    ) {
        val safeStart = startTimeMinutes.coerceIn(0, 23 * 60 + 59)
        val safeEnd = durationMinutes?.let { mins ->
            (safeStart + mins.coerceAtLeast(5)).coerceAtMost(24 * 60)
        }
        moveTaskToDate(
            task = task,
            epochDay = epochDay,
            startTimeMinutes = safeStart,
            endTimeMinutes = safeEnd
        )
    }

    fun addStarterPracticeTasks() {
        viewModelScope.launch {
            val existingTitles = tasks.value
                .filter { it.status == TaskStatus.OPEN }
                .map { it.title }
                .toSet()
            val starterDrafts = listOf(
                NewTaskDraft(
                    title = "Tap my clock icon to try Focus Timer",
                    notes = "Opens Focus Timer ready whenever you want to start.",
                    scheduleBucket = ScheduleBucket.INBOX
                ),
                NewTaskDraft(
                    title = "Long-press & drag me to reorder",
                    notes = "You can drag tasks up or down in any list.",
                    scheduleBucket = ScheduleBucket.INBOX
                ),
                NewTaskDraft(
                    title = "Swipe me left to test Trash & Undo",
                    notes = "Deleted tasks stay safe in Trash for 30 days.",
                    scheduleBucket = ScheduleBucket.INBOX
                )
            )
            var addedAny = false
            starterDrafts.forEach { draft ->
                if (draft.title !in existingTitles) {
                    repository.addTask(
                        title = draft.title,
                        notes = draft.notes,
                        scheduleBucket = draft.scheduleBucket
                    )
                    addedAny = true
                }
            }
            if (addedAny) {
                widgetUpdater.refreshAllWidgets()
            }
        }
    }

    fun startTimer(
        taskId: Long?,
        mode: TimeTrackingMode,
        phase: PomodoroPhase = if (mode == TimeTrackingMode.POMODORO) PomodoroPhase.FOCUS else PomodoroPhase.FREE_TRACK,
        targetDurationSeconds: Int? = if (mode == TimeTrackingMode.POMODORO) phaseDefaultSeconds(phase) else null
    ) {
        _pomodoroCompletionPrompt.value = null
        viewModelScope.launch {
            val now = clockProvider.nowMillis()
            val current = activeTimeSession.value ?: repository.getActiveTimeSessionOnce()
            if (current != null) {
                repository.updateTimeSession(
                    current.copy(
                        status = TimeSessionStatus.CANCELED,
                        elapsedSeconds = current.computeElapsedSeconds(now),
                        endedAtMillis = now
                    )
                )
            }
            repository.startTimeSession(
                taskId = taskId,
                mode = mode,
                phase = phase,
                targetDurationSeconds = targetDurationSeconds,
                startedAtMillis = now
            )
        }
    }

    fun pauseTimer() {
        viewModelScope.launch {
            val current = activeTimeSession.value ?: repository.getActiveTimeSessionOnce() ?: return@launch
            if (current.status != TimeSessionStatus.RUNNING) return@launch
            val now = clockProvider.nowMillis()
            val accumulated = current.computeElapsedSeconds(now)
            _timerElapsedSeconds.value = accumulated
            repository.updateTimeSession(
                current.copy(
                    status = TimeSessionStatus.PAUSED,
                    elapsedSeconds = accumulated
                )
            )
        }
    }

    fun resumeTimer() {
        viewModelScope.launch {
            val current = activeTimeSession.value ?: repository.getActiveTimeSessionOnce() ?: return@launch
            if (current.status != TimeSessionStatus.PAUSED) return@launch
            val now = clockProvider.nowMillis()
            repository.updateTimeSession(
                current.copy(
                    status = TimeSessionStatus.RUNNING,
                    startedAtMillis = now
                )
            )
        }
    }

    fun completeTimer() {
        viewModelScope.launch {
            val current = activeTimeSession.value ?: repository.getActiveTimeSessionOnce() ?: return@launch
            val now = clockProvider.nowMillis()
            repository.updateTimeSession(
                current.copy(
                    status = TimeSessionStatus.COMPLETED,
                    elapsedSeconds = current.computeElapsedSeconds(now),
                    endedAtMillis = now
                )
            )
            if (current.mode == TimeTrackingMode.POMODORO) {
                feedbackManager.playCue(SoundCue.POMODORO_COMPLETE)
                _pomodoroCompletionPrompt.value = PomodoroCompletionPrompt(
                    completedPhase = current.phase,
                    taskId = current.taskId,
                    completedAtMillis = now
                )
            } else {
                feedbackManager.playCue(SoundCue.TASK_COMPLETE)
            }
            widgetUpdater.refreshAllWidgets()
        }
    }

    fun cancelTimer() {
        _pomodoroCompletionPrompt.value = null
        viewModelScope.launch {
            val current = activeTimeSession.value ?: repository.getActiveTimeSessionOnce() ?: return@launch
            val now = clockProvider.nowMillis()
            repository.updateTimeSession(
                current.copy(
                    status = TimeSessionStatus.CANCELED,
                    elapsedSeconds = current.computeElapsedSeconds(now),
                    endedAtMillis = now
                )
            )
        }
    }

    private fun isCompletedToday(task: Task, todayEpochDay: Long): Boolean {
        val completedAt = task.completedAt ?: return false
        val completedDay = Instant.ofEpochMilli(completedAt)
            .atZone(clockProvider.zoneId())
            .toLocalDate()
            .toEpochDay()
        return completedDay == todayEpochDay
    }

    companion object {
        const val TRASH_RETENTION_DAYS = 30L
        const val TRASH_RETENTION_MILLIS = TRASH_RETENTION_DAYS * 24L * 60L * 60L * 1000L

        internal fun sortTodayListByTime(tasks: List<Task>): List<Task> =
            tasks.sortedWith(
                compareBy<Task> { it.isCompleted }
                    .thenBy { it.scheduledTimeMinutes ?: Int.MAX_VALUE }
                    .thenBy { it.endTimeMinutes ?: Int.MAX_VALUE }
                    .thenBy { it.sortOrder }
                    .thenByDescending { it.priority.level }
            )

        internal fun resolveUpcomingEpochDay(
            task: Task,
            todayEpochDay: Long,
            nowMillis: Long,
            zoneId: ZoneId
        ): Long? {
            if (task.status != TaskStatus.OPEN) return null

            val nowTime = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalTime()
            val currentMinuteOfDay = nowTime.hour * 60 + nowTime.minute

            val scheduledDay = task.scheduledDateEpochDay
                ?: if (task.scheduleBucket == ScheduleBucket.TODAY || task.scheduleBucket == ScheduleBucket.EVENING) {
                    todayEpochDay
                } else {
                    null
                }

            // 1. Scheduled for a future calendar day (tomorrow or later)
            if (scheduledDay != null && scheduledDay > todayEpochDay) {
                return scheduledDay
            }

            // 2. Scheduled for today at a time still ahead (start time or deadline time)
            if (scheduledDay == todayEpochDay) {
                val hasFutureStartTime = task.scheduledTimeMinutes != null &&
                    task.scheduledTimeMinutes >= currentMinuteOfDay
                val hasFutureDeadlineToday = task.deadlineEpochDay == todayEpochDay &&
                    task.deadlineTimeMinutes != null &&
                    task.deadlineTimeMinutes >= currentMinuteOfDay
                if (hasFutureStartTime || hasFutureDeadlineToday) {
                    return todayEpochDay
                }
            }

            // 3. Any open task with an active future reminder (including untimed/unscheduled tasks)
            val earliestFutureReminderMillis = task.reminders
                .asSequence()
                .filter { it.isEnabled && !it.isTriggered && it.triggerAtMillis > nowMillis }
                .minOfOrNull { it.triggerAtMillis }
            if (earliestFutureReminderMillis != null) {
                return Instant.ofEpochMilli(earliestFutureReminderMillis)
                    .atZone(zoneId)
                    .toLocalDate()
                    .toEpochDay()
            }

            return null
        }

        internal fun resolveUpcomingSortMinutes(
            task: Task,
            upcomingEpochDay: Long,
            todayEpochDay: Long,
            nowMillis: Long,
            zoneId: ZoneId
        ): Int {
            val effectiveScheduledDay = task.scheduledDateEpochDay
                ?: if (task.scheduleBucket == ScheduleBucket.TODAY || task.scheduleBucket == ScheduleBucket.EVENING) {
                    todayEpochDay
                } else {
                    null
                }
            if (effectiveScheduledDay == upcomingEpochDay && task.scheduledTimeMinutes != null) {
                return task.scheduledTimeMinutes
            }
            if (task.deadlineEpochDay == upcomingEpochDay && task.deadlineTimeMinutes != null) {
                return task.deadlineTimeMinutes
            }
            val reminderMinutes = task.reminders
                .asSequence()
                .filter { it.isEnabled && !it.isTriggered && it.triggerAtMillis > nowMillis }
                .map { Instant.ofEpochMilli(it.triggerAtMillis).atZone(zoneId) }
                .filter { it.toLocalDate().toEpochDay() == upcomingEpochDay }
                .map { it.hour * 60 + it.minute }
                .minOrNull()
            return reminderMinutes ?: Int.MAX_VALUE
        }

        fun phaseDefaultSeconds(phase: PomodoroPhase): Int? = when (phase) {
            PomodoroPhase.FOCUS -> 25 * 60
            PomodoroPhase.SHORT_BREAK -> 5 * 60
            PomodoroPhase.LONG_BREAK -> 15 * 60
            PomodoroPhase.FREE_TRACK -> null
        }
    }
}
