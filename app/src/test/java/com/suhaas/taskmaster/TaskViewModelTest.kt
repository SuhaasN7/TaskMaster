package com.suhaas.taskmaster

import androidx.lifecycle.viewModelScope
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.DraftAttachment
import com.suhaas.taskmaster.domain.model.DraftReminder
import com.suhaas.taskmaster.domain.model.NewTaskDraft
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.domain.time.ClockProvider
import com.suhaas.taskmaster.notification.FocusTimerController
import com.suhaas.taskmaster.notification.ReminderScheduler
import com.suhaas.taskmaster.ui.components.computeRescheduledEndMinutes
import com.suhaas.taskmaster.ui.components.nextHalfHourSlotMinutes
import com.suhaas.taskmaster.ui.components.normalizeAttachmentUrl
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun midnightRollover_movesTomorrowsTaskFromUpcomingIntoToday() = runTest(testDispatcher) {
        val dec17 = LocalDate.of(2026, 12, 17)
        val dec18 = LocalDate.of(2026, 12, 18)
        val clock = FakeClockProvider(
            currentMillis = LocalDateTime.of(2026, 12, 17, 23, 59, 0)
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli(),
            zone = ZoneOffset.UTC
        )
        val taskDao = FakeTaskDao(
            listOf(
                TaskEntity(
                    id = 1L,
                    title = "Tomorrow standup",
                    scheduleBucket = ScheduleBucket.SCHEDULED,
                    scheduledDateEpochDay = dec18.toEpochDay()
                ),
                TaskEntity(
                    id = 2L,
                    title = "Today errand",
                    scheduleBucket = ScheduleBucket.TODAY,
                    scheduledDateEpochDay = dec17.toEpochDay()
                )
            )
        )
        val viewModel = createViewModel(taskDao = taskDao, clock = clock)
        val collectors = collectBuckets(viewModel)
        try {
            runCurrent()
            assertEquals(listOf("Today errand"), viewModel.todayTasks.value.map { it.title })
            assertEquals(listOf("Tomorrow standup"), viewModel.upcomingTasks.value.map { it.title })

            // Advance clock past midnight and trigger resume/date refresh
            clock.currentMillis = LocalDateTime.of(2026, 12, 18, 0, 1, 0)
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli()
            viewModel.refreshCurrentDate()
            runCurrent()

            // Today now shows only Dec 18 tasks; Dec 17 unfinished errand moves into Overdue Review
            assertEquals(
                listOf("Tomorrow standup"),
                viewModel.todayTasks.value.map { it.title }
            )
            assertEquals(
                listOf("Today errand"),
                viewModel.overdueTasks.value.map { it.title }
            )
            assertTrue(viewModel.upcomingTasks.value.isEmpty())
        } finally {
            collectors.forEach { it.cancel() }
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun reminderLifecycle_syncsOnCompleteReopenEditDeleteAndRestore() = runTest(testDispatcher) {
        val now = 1_700_000_000_000L
        val futureTrigger = now + 3_600_000L
        val clock = FakeClockProvider(currentMillis = now, zone = ZoneOffset.UTC)
        val reminderDao = FakeReminderDao()
        val taskDao = FakeTaskDao(reminderDao = reminderDao)
        val scheduler = RecordingReminderScheduler()
        val viewModel = createViewModel(
            taskDao = taskDao,
            reminderDao = reminderDao,
            scheduler = scheduler,
            clock = clock
        )
        val collector = backgroundScope.launch { viewModel.tasks.collect {} }
        val deletedEvents = mutableListOf<Long>()
        val deletedCollector = backgroundScope.launch {
            viewModel.deletedTaskEvents.collect { deletedEvents.add(it.id) }
        }
        try {
            viewModel.addTask(title = "Pay rent")
            runCurrent()
            val task = viewModel.tasks.value.single()

            // Add reminder -> scheduled
            viewModel.addReminder(task, triggerAtMillis = futureTrigger)
            runCurrent()
            assertEquals(1, scheduler.scheduled.size)
            assertEquals("Pay rent", scheduler.scheduled.last().title)

            // Edit task -> reschedules with updated title
            val taskWithReminder = viewModel.tasks.value.single()
            viewModel.updateTask(taskWithReminder.copy(title = "Pay rent early"))
            runCurrent()
            assertEquals("Pay rent early", scheduler.scheduled.last().title)

            // Complete task -> cancels alarm
            val editedTask = viewModel.tasks.value.single()
            viewModel.toggleComplete(editedTask)
            runCurrent()
            assertEquals(listOf(editedTask.reminders.single().id), scheduler.canceled)

            // Reopen task -> reschedules future untriggered alarm
            val completedTask = viewModel.tasks.value.single()
            val scheduledBeforeReopen = scheduler.scheduled.size
            viewModel.toggleComplete(completedTask)
            runCurrent()
            assertEquals(scheduledBeforeReopen + 1, scheduler.scheduled.size)

            // Delete task -> cancels alarm and emits undo event
            val reopenedTask = viewModel.tasks.value.single()
            viewModel.deleteTask(reopenedTask)
            runCurrent()
            assertEquals(listOf(reopenedTask.id), deletedEvents)
            assertTrue(viewModel.tasks.value.isEmpty())

            // Restore task -> restores task and reschedules reminder
            val scheduledBeforeRestore = scheduler.scheduled.size
            viewModel.restoreTask(reopenedTask)
            runCurrent()
            assertEquals(1, viewModel.tasks.value.size)
            assertEquals(scheduledBeforeRestore + 1, scheduler.scheduled.size)
        } finally {
            collector.cancel()
            deletedCollector.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun focusTimer_usesWallClockAcrossPauseResumeAndBackgroundExpiry() = runTest(testDispatcher) {
        val startMillis = 1_700_000_000_000L
        val clock = FakeClockProvider(currentMillis = startMillis, zone = ZoneOffset.UTC)
        val timeSessionDao = FakeTimeSessionDao()
        val controller = RecordingFocusTimerController()
        val viewModel = createViewModel(
            timeSessionDao = timeSessionDao,
            focusTimerController = controller,
            clock = clock
        )
        val activeCollector = backgroundScope.launch { viewModel.activeTimeSession.collect {} }
        try {
            viewModel.startTimer(
                taskId = null,
                mode = TimeTrackingMode.POMODORO,
                phase = PomodoroPhase.SHORT_BREAK,
                targetDurationSeconds = 300
            )
            runCurrent()
            assertNotNull(viewModel.activeTimeSession.value)
            assertEquals(TimeSessionStatus.RUNNING, controller.syncedSessions.last()?.status)

            // Simulate 90 seconds passing on wall clock while app was backgrounded
            clock.currentMillis = startMillis + 90_000L
            viewModel.refreshCurrentDate()
            assertEquals(90, viewModel.timerElapsedSeconds.value)

            // Pause preserves 90s accumulated and stops foreground service
            viewModel.pauseTimer()
            runCurrent()
            val paused = viewModel.activeTimeSession.value
            assertEquals(TimeSessionStatus.PAUSED, paused?.status)
            assertEquals(90, paused?.elapsedSeconds)
            assertEquals(TimeSessionStatus.PAUSED, controller.syncedSessions.last()?.status)

            // 10 minutes pass while paused — elapsed MUST stay 90s
            clock.currentMillis = startMillis + 690_000L
            assertEquals(90, paused?.computeElapsedSeconds(clock.currentMillis))

            // Resume starts fresh wall-clock segment at 690s
            viewModel.resumeTimer()
            runCurrent()
            assertEquals(TimeSessionStatus.RUNNING, viewModel.activeTimeSession.value?.status)
            assertEquals(clock.currentMillis, viewModel.activeTimeSession.value?.startedAtMillis)

            // Simulate remaining 210s+ elapsing -> next tick auto-completes Pomodoro at exact target 300s
            clock.currentMillis += 220_000L
            advanceTimeBy(1_000L)
            runCurrent()

            assertNull(viewModel.activeTimeSession.value)
            val saved = timeSessionDao.items.value.single()
            assertEquals(TimeSessionStatus.COMPLETED, saved.status)
            assertEquals(300, saved.elapsedSeconds)
        } finally {
            activeCollector.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun getActiveFutureRemindersWithTasks_excludesCompletedTasksAndTriggeredOrPastReminders() = runTest {
        val now = 1_700_000_000_000L
        val reminderDao = FakeReminderDao()
        val taskDao = FakeTaskDao(
            initial = listOf(
                TaskEntity(id = 1L, title = "Open task", status = TaskStatus.OPEN),
                TaskEntity(id = 2L, title = "Done task", status = TaskStatus.COMPLETED)
            ),
            reminderDao = reminderDao
        )
        reminderDao.insertReminders(
            listOf(
                ReminderEntity(id = 10L, taskId = 1L, triggerAtMillis = now + 60_000L, isEnabled = true, isTriggered = false),
                ReminderEntity(id = 11L, taskId = 1L, triggerAtMillis = now - 60_000L, isEnabled = true, isTriggered = false),
                ReminderEntity(id = 12L, taskId = 1L, triggerAtMillis = now + 120_000L, isEnabled = true, isTriggered = true),
                ReminderEntity(id = 13L, taskId = 2L, triggerAtMillis = now + 180_000L, isEnabled = true, isTriggered = false)
            )
        )
        val repository = createTestRepository(taskDao = taskDao, reminderDao = reminderDao)

        val active = repository.getActiveFutureRemindersWithTasks(nowMillis = now)

        assertEquals(1, active.size)
        assertEquals(10L, active.single().first.id)
        assertEquals("Open task", active.single().second.title)
    }

    @Test
    fun timeSessionHelpers_computeElapsedAndRemainingAccurately() {
        val session = TimeSession(
            id = 1L,
            mode = TimeTrackingMode.POMODORO,
            phase = PomodoroPhase.FOCUS,
            status = TimeSessionStatus.RUNNING,
            startedAtMillis = 10_000L,
            targetDurationSeconds = 100,
            elapsedSeconds = 20
        )

        assertEquals(50, session.computeElapsedSeconds(nowMillis = 40_000L))
        assertEquals(50_000L, session.remainingMillis(nowMillis = 40_000L))
        assertFalse(session.isPomodoroExpired(nowMillis = 40_000L))

        assertEquals(100, session.computeElapsedSeconds(nowMillis = 200_000L))
        assertEquals(0L, session.remainingMillis(nowMillis = 200_000L))
        assertTrue(session.isPomodoroExpired(nowMillis = 200_000L))
    }

    @Test
    fun normalizeAttachmentUrl_prependsHttpsOnlyWhenSchemeMissing() {
        assertEquals("https://example.com/docs", normalizeAttachmentUrl("example.com/docs"))
        assertEquals("https://example.com", normalizeAttachmentUrl("  example.com  "))
        assertEquals("http://localhost:8080", normalizeAttachmentUrl("http://localhost:8080"))
        assertEquals("https://kotlinlang.org", normalizeAttachmentUrl("https://kotlinlang.org"))
        assertEquals("", normalizeAttachmentUrl("   "))
    }

    @Test
    fun addTaskDraft_atomicallyCreatesTaskWithExtrasAndSchedulesFutureReminders() = runTest(testDispatcher) {
        val now = 1_700_000_000_000L
        val futureTrigger = now + 900_000L
        val pastTrigger = now - 60_000L
        val clock = FakeClockProvider(currentMillis = now, zone = ZoneOffset.UTC)
        val reminderDao = FakeReminderDao()
        val subtaskDao = FakeSubtaskDao()
        val attachmentDao = FakeAttachmentDao()
        val taskDao = FakeTaskDao(reminderDao = reminderDao)
        val scheduler = RecordingReminderScheduler()
        val repository = createTestRepository(
            taskDao = taskDao,
            subtaskDao = subtaskDao,
            reminderDao = reminderDao,
            attachmentDao = attachmentDao
        )
        val viewModel = TaskViewModel(
            repository = repository,
            reminderScheduler = scheduler,
            focusTimerController = RecordingFocusTimerController(),
            clockProvider = clock
        )
        val collector = backgroundScope.launch { viewModel.tasks.collect {} }
        try {
            viewModel.addTaskDraft(
                NewTaskDraft(
                    title = "  Ship composer  ",
                    notes = "Full 3-stage flow",
                    priority = Priority.HIGH,
                    scheduleBucket = ScheduleBucket.TODAY,
                    scheduledDateEpochDay = LocalDate.of(2026, 12, 18).toEpochDay(),
                    scheduledTimeMinutes = 10 * 60 + 30,
                    endDateEpochDay = LocalDate.of(2026, 12, 19).toEpochDay(),
                    endTimeMinutes = 16 * 60,
                    deadlineEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                    deadlineTimeMinutes = 17 * 60 + 45,
                    recurrenceRule = RecurrenceRule(
                        mode = RecurrenceMode.FIXED_SCHEDULE,
                        frequency = RecurrenceFrequency.WEEKLY,
                        interval = 1
                    ),
                    subtasks = listOf("Build mini card", "  ", "Wire BackHandler"),
                    reminders = listOf(
                        DraftReminder(triggerAtMillis = futureTrigger, offsetMinutesBefore = 15),
                        DraftReminder(triggerAtMillis = pastTrigger, offsetMinutesBefore = null)
                    ),
                    attachments = listOf(
                        DraftAttachment(
                            type = AttachmentType.LINK,
                            uri = "https://example.com/spec",
                            displayName = "Design Spec"
                        )
                    )
                )
            )
            runCurrent()

            val created = viewModel.tasks.value.single()
            assertEquals("Ship composer", created.title)
            assertEquals(Priority.HIGH, created.priority)
            assertEquals(10 * 60 + 30, created.scheduledTimeMinutes)
            assertEquals(LocalDate.of(2026, 12, 19).toEpochDay(), created.endDateEpochDay)
            assertEquals(16 * 60, created.endTimeMinutes)
            assertEquals(LocalDate.of(2026, 12, 20).toEpochDay(), created.deadlineEpochDay)
            assertEquals(17 * 60 + 45, created.deadlineTimeMinutes)
            assertTrue(created.recurrenceRule.isRecurring)

            val savedSubtasks = subtaskDao.getSubtasksForTaskOnce(created.id)
            assertEquals(listOf("Build mini card", "Wire BackHandler"), savedSubtasks.map { it.title })
            assertEquals(2, reminderDao.items.value.size)
            assertEquals(1, attachmentDao.items.value.size)

            // Only the future reminder should be scheduled with AlarmManager
            assertEquals(1, scheduler.scheduled.size)
            assertEquals("Ship composer", scheduler.scheduled.single().title)
            assertEquals(futureTrigger, scheduler.scheduled.single().triggerAtMillis)
        } finally {
            collector.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun overdueTasksTriageMovesBetweenTodayTomorrowAndSomeday() = runTest {
        val todayDate = LocalDate.of(2026, 12, 25)
        val todayEpoch = todayDate.toEpochDay()
        val yesterdayEpoch = todayEpoch - 1L
        val tomorrowEpoch = todayEpoch + 1L
        val clock = FakeClockProvider(
            currentMillis = todayDate.atTime(14, 15).toInstant(ZoneOffset.UTC).toEpochMilli()
        )
        val taskDao = FakeTaskDao()
        val viewModel = createViewModel(taskDao = taskDao, clock = clock)
        val collectors = listOf(
            backgroundScope.launch { viewModel.tasks.collect {} },
            backgroundScope.launch { viewModel.todayTasks.collect {} },
            backgroundScope.launch { viewModel.upcomingTasks.collect {} },
            backgroundScope.launch { viewModel.somedayTasks.collect {} },
            backgroundScope.launch { viewModel.overdueTasks.collect {} }
        )

        try {
            viewModel.addTask("Overdue 1", scheduledDateEpochDay = yesterdayEpoch, scheduleBucket = ScheduleBucket.SCHEDULED)
            viewModel.addTask("Overdue 2", scheduledDateEpochDay = yesterdayEpoch, scheduleBucket = ScheduleBucket.SCHEDULED)
            viewModel.addTask("Overdue 3", scheduledDateEpochDay = yesterdayEpoch, scheduleBucket = ScheduleBucket.SCHEDULED)
            viewModel.addTask("Today item", scheduledDateEpochDay = todayEpoch, scheduleBucket = ScheduleBucket.TODAY)
            runCurrent()

            assertEquals(3, viewModel.overdueTasks.value.size)

            val t1 = viewModel.overdueTasks.value.first { it.title == "Overdue 1" }
            val t2 = viewModel.overdueTasks.value.first { it.title == "Overdue 2" }
            val t3 = viewModel.overdueTasks.value.first { it.title == "Overdue 3" }

            viewModel.moveTaskToDate(t1, todayEpoch)
            viewModel.moveTaskToDate(t2, tomorrowEpoch)
            viewModel.moveTaskToSomeday(t3)
            runCurrent()

            assertEquals(0, viewModel.overdueTasks.value.size)
            assertTrue(viewModel.todayTasks.value.any { it.title == "Overdue 1" && it.scheduledDateEpochDay == todayEpoch })
            assertTrue(viewModel.upcomingTasks.value.any { it.title == "Overdue 2" && it.scheduledDateEpochDay == tomorrowEpoch })
            assertTrue(viewModel.somedayTasks.value.any { it.title == "Overdue 3" && it.scheduledDateEpochDay == null })
        } finally {
            collectors.forEach { it.cancel() }
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun scheduleTaskTimeSlotSetsStartAndEndTimeOnTargetDay() = runTest {
        val todayDate = LocalDate.of(2026, 12, 25)
        val todayEpoch = todayDate.toEpochDay()
        val tomorrowEpoch = todayEpoch + 1L
        val clock = FakeClockProvider(
            currentMillis = todayDate.atTime(10, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        )
        val taskDao = FakeTaskDao()
        val viewModel = createViewModel(taskDao = taskDao, clock = clock)
        val collector = backgroundScope.launch { viewModel.tasks.collect {} }

        try {
            viewModel.addTask("Untimed task", scheduledDateEpochDay = todayEpoch, scheduleBucket = ScheduleBucket.TODAY)
            runCurrent()

            val original = viewModel.tasks.value.single()
            assertNull(original.scheduledTimeMinutes)

            viewModel.scheduleTaskTimeSlot(original, tomorrowEpoch, startTimeMinutes = 15 * 60 + 30, durationMinutes = 45)
            runCurrent()

            val updated = viewModel.tasks.value.single()
            assertEquals(ScheduleBucket.SCHEDULED, updated.scheduleBucket)
            assertEquals(tomorrowEpoch, updated.scheduledDateEpochDay)
            assertEquals(15 * 60 + 30, updated.scheduledTimeMinutes)
            assertEquals(16 * 60 + 15, updated.endTimeMinutes)
            assertEquals(tomorrowEpoch, updated.endDateEpochDay)
        } finally {
            collector.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun upcomingTasks_includesLaterTodayTimedAndReminderTasksAndDropsOncePassed() = runTest(testDispatcher) {
        val today = LocalDate.of(2026, 12, 26)
        val todayEpoch = today.toEpochDay()
        val tomorrowEpoch = todayEpoch + 1L
        val clock = FakeClockProvider(
            currentMillis = LocalDateTime.of(2026, 12, 26, 10, 24, 0)
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli(),
            zone = ZoneOffset.UTC
        )
        val reminderDao = FakeReminderDao()
        val taskDao = FakeTaskDao(
            initial = listOf(
                TaskEntity(
                    id = 1L,
                    title = "Evening task 8pm",
                    scheduleBucket = ScheduleBucket.TODAY,
                    scheduledDateEpochDay = todayEpoch,
                    scheduledTimeMinutes = 20 * 60
                ),
                TaskEntity(
                    id = 2L,
                    title = "Morning task 7am",
                    scheduleBucket = ScheduleBucket.TODAY,
                    scheduledDateEpochDay = todayEpoch,
                    scheduledTimeMinutes = 7 * 60
                ),
                TaskEntity(
                    id = 3L,
                    title = "Untimed today task",
                    scheduleBucket = ScheduleBucket.TODAY,
                    scheduledDateEpochDay = todayEpoch
                ),
                TaskEntity(
                    id = 4L,
                    title = "Reminder only at 3pm",
                    scheduleBucket = ScheduleBucket.INBOX
                ),
                TaskEntity(
                    id = 5L,
                    title = "Tomorrow task",
                    scheduleBucket = ScheduleBucket.SCHEDULED,
                    scheduledDateEpochDay = tomorrowEpoch,
                    scheduledTimeMinutes = 9 * 60
                )
            ),
            reminderDao = reminderDao
        )
        reminderDao.insertReminder(
            ReminderEntity(
                id = 10L,
                taskId = 4L,
                triggerAtMillis = LocalDateTime.of(2026, 12, 26, 15, 0, 0)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()
            )
        )

        val viewModel = createViewModel(taskDao = taskDao, reminderDao = reminderDao, clock = clock)
        val collectors = collectBuckets(viewModel)
        try {
            runCurrent()
            // At 10:24 AM: 3pm reminder, 8pm today task, and tomorrow task are upcoming (sorted chronologically)
            assertEquals(
                listOf("Reminder only at 3pm", "Evening task 8pm", "Tomorrow task"),
                viewModel.upcomingTasks.value.map { it.title }
            )
            val eveningTask = viewModel.upcomingTasks.value.first { it.title == "Evening task 8pm" }
            val reminderTask = viewModel.upcomingTasks.value.first { it.title == "Reminder only at 3pm" }
            assertEquals(todayEpoch, viewModel.upcomingEpochDayFor(eveningTask))
            assertEquals(todayEpoch, viewModel.upcomingEpochDayFor(reminderTask))

            // Advance clock to 8:01 PM -> both today's 3pm reminder and 8pm task have passed
            clock.currentMillis = LocalDateTime.of(2026, 12, 26, 20, 1, 0)
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli()
            viewModel.refreshCurrentTime()
            runCurrent()

            assertEquals(
                listOf("Tomorrow task"),
                viewModel.upcomingTasks.value.map { it.title }
            )
        } finally {
            collectors.forEach { it.cancel() }
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun overdueReviewRescheduleHelpers_shiftDurationOrStayStartOnlyCleanly() {
        // At 12:00, next half-hour slot is 12:30; at 11:49 it is 12:00; at 23:45 there is no slot left today
        assertEquals(12 * 60 + 30, nextHalfHourSlotMinutes(12 * 60))
        assertEquals(12 * 60, nextHalfHourSlotMinutes(11 * 60 + 49))
        assertNull(nextHalfHourSlotMinutes(23 * 60 + 45))

        // Task 11:45 - 13:00 (75m) moved to 12:30 -> preserves 75m duration (12:30 - 13:45)
        val ranged = com.suhaas.taskmaster.domain.model.Task(
            id = 1L,
            title = "Deep focus",
            scheduledTimeMinutes = 11 * 60 + 45,
            endTimeMinutes = 13 * 60
        )
        assertEquals(13 * 60 + 45, computeRescheduledEndMinutes(ranged, 12 * 60 + 30))

        // Start-only task 08:00 moved to 12:30 -> stays start-only (end = null)
        val startOnly = com.suhaas.taskmaster.domain.model.Task(
            id = 2L,
            title = "Morning walk",
            scheduledTimeMinutes = 8 * 60,
            endTimeMinutes = null
        )
        assertNull(computeRescheduledEndMinutes(startOnly, 12 * 60 + 30))
    }

    private fun createViewModel(
        taskDao: FakeTaskDao = FakeTaskDao(),
        reminderDao: FakeReminderDao = FakeReminderDao(),
        timeSessionDao: FakeTimeSessionDao = FakeTimeSessionDao(),
        scheduler: ReminderScheduler = RecordingReminderScheduler(),
        focusTimerController: FocusTimerController = RecordingFocusTimerController(),
        clock: ClockProvider = FakeClockProvider()
    ): TaskViewModel {
        val repository = createTestRepository(
            taskDao = taskDao,
            reminderDao = reminderDao,
            timeSessionDao = timeSessionDao
        )
        return TaskViewModel(
            repository = repository,
            reminderScheduler = scheduler,
            focusTimerController = focusTimerController,
            clockProvider = clock
        )
    }

    private fun TestScope.collectBuckets(viewModel: TaskViewModel) = listOf(
        backgroundScope.launch { viewModel.tasks.collect {} },
        backgroundScope.launch { viewModel.todayTasks.collect {} },
        backgroundScope.launch { viewModel.upcomingTasks.collect {} },
        backgroundScope.launch { viewModel.overdueTasks.collect {} }
    )
}

private class FakeClockProvider(
    var currentMillis: Long = 1_700_000_000_000L,
    private val zone: ZoneId = ZoneOffset.UTC
) : ClockProvider {
    override fun nowMillis(): Long = currentMillis
    override fun today(): LocalDate = Instant.ofEpochMilli(currentMillis).atZone(zone).toLocalDate()
    override fun zoneId(): ZoneId = zone
}

private data class ScheduledAlarm(
    val id: Long,
    val title: String,
    val notes: String,
    val triggerAtMillis: Long
)

private class RecordingReminderScheduler : ReminderScheduler {
    val scheduled = mutableListOf<ScheduledAlarm>()
    val canceled = mutableListOf<Long>()

    override fun scheduleReminder(
        reminderId: Long,
        taskTitle: String,
        taskNotes: String,
        triggerAtMillis: Long
    ) {
        scheduled.add(ScheduledAlarm(reminderId, taskTitle, taskNotes, triggerAtMillis))
    }

    override fun cancelReminder(reminderId: Long) {
        canceled.add(reminderId)
    }
}

private class RecordingFocusTimerController : FocusTimerController {
    val syncedSessions = mutableListOf<TimeSession?>()

    override fun syncSession(session: TimeSession?, taskTitle: String?) {
        syncedSessions.add(session)
    }
}
