package com.suhaas.taskmaster

import androidx.lifecycle.viewModelScope
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.domain.time.ClockProvider
import com.suhaas.taskmaster.notification.FocusTimerController
import com.suhaas.taskmaster.notification.ReminderScheduler
import com.suhaas.taskmaster.ui.components.mergeVoiceTranscript
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import com.suhaas.taskmaster.widget.WidgetDataLoader
import com.suhaas.taskmaster.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class Phase2FeaturesTest {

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
    fun todayWidgetSnapshot_includesTodayOverdueAndEveningAndExcludesDeletedOrUpcoming() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 18)
        val todayDay = today.toEpochDay()
        val todayNoon = LocalDateTime.of(2026, 12, 18, 12, 0).toInstant(zone).toEpochMilli()

        val tasks = listOf(
            Task(
                id = 1L,
                title = "Standup meeting",
                scheduleBucket = ScheduleBucket.TODAY,
                scheduledDateEpochDay = todayDay,
                scheduledTimeMinutes = 9 * 60 + 30,
                priority = Priority.HIGH,
                project = Project(id = 10L, title = "Work")
            ),
            Task(
                id = 2L,
                title = "Overdue bill",
                scheduleBucket = ScheduleBucket.SCHEDULED,
                scheduledDateEpochDay = todayDay - 2,
                priority = Priority.MEDIUM
            ),
            Task(
                id = 3L,
                title = "Read book",
                scheduleBucket = ScheduleBucket.EVENING
            ),
            Task(
                id = 4L,
                title = "Already finished today",
                status = TaskStatus.COMPLETED,
                scheduleBucket = ScheduleBucket.TODAY,
                completedAt = todayNoon
            ),
            Task(
                id = 5L,
                title = "Tomorrow task",
                scheduleBucket = ScheduleBucket.SCHEDULED,
                scheduledDateEpochDay = todayDay + 1
            ),
            Task(
                id = 6L,
                title = "Trashed today task",
                scheduleBucket = ScheduleBucket.TODAY,
                deletedAt = todayNoon
            )
        )

        val snapshot = WidgetDataLoader.buildTodayWidgetSnapshot(
            allTasks = tasks,
            todayEpochDay = todayDay,
            zoneId = zone,
            use24Hour = true
        )

        assertEquals(3, snapshot.totalOpenCount)
        assertEquals(1, snapshot.completedTodayCount)
        assertEquals(listOf("Standup meeting", "Overdue bill", "Read book"), snapshot.openTasks.map { it.title })

        val standup = snapshot.openTasks[0]
        assertEquals("09:30 · Work", standup.subtitle)
        assertFalse(standup.isOverdue)

        val overdue = snapshot.openTasks[1]
        assertTrue(overdue.isOverdue)
        assertEquals("Overdue", overdue.subtitle)

        val evening = snapshot.openTasks[2]
        assertTrue(evening.isEvening)
        assertEquals("This Evening", evening.subtitle)
    }

    @Test
    fun dailyStatsWidgetSnapshot_computesDoneStreakFocusAndFormatsDuration() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 18)
        val todayDay = today.toEpochDay()
        val todayNoon = LocalDateTime.of(2026, 12, 18, 12, 0).toInstant(zone).toEpochMilli()
        val yesterdayNoon = LocalDateTime.of(2026, 12, 17, 12, 0).toInstant(zone).toEpochMilli()

        val tasks = listOf(
            Task(id = 1L, title = "Done 1", status = TaskStatus.COMPLETED, completedAt = todayNoon),
            Task(id = 2L, title = "Done 2", status = TaskStatus.COMPLETED, completedAt = yesterdayNoon),
            Task(id = 3L, title = "Open Today", status = TaskStatus.OPEN, scheduleBucket = ScheduleBucket.TODAY)
        )
        val sessions = listOf(
            TimeSession(
                id = 1L,
                mode = TimeTrackingMode.POMODORO,
                phase = PomodoroPhase.FOCUS,
                status = TimeSessionStatus.COMPLETED,
                startedAtMillis = todayNoon - 3600_000L,
                elapsedSeconds = 4500 // 1h 15m
            ),
            TimeSession(
                id = 2L,
                mode = TimeTrackingMode.POMODORO,
                phase = PomodoroPhase.SHORT_BREAK,
                status = TimeSessionStatus.COMPLETED,
                startedAtMillis = todayNoon - 600_000L,
                elapsedSeconds = 300
            )
        )

        val snapshot = WidgetDataLoader.buildDailyStatsWidgetSnapshot(
            allTasks = tasks,
            allSessions = sessions,
            todayEpochDay = todayDay,
            zoneId = zone
        )

        assertEquals(1, snapshot.completedToday)
        assertEquals(2, snapshot.currentStreakDays)
        assertEquals(4500, snapshot.focusedSecondsToday)
        assertEquals(1, snapshot.openTodayCount)

        assertEquals("0m", WidgetDataLoader.formatFocusSummary(0))
        assertEquals("<1m", WidgetDataLoader.formatFocusSummary(30))
        assertEquals("25m", WidgetDataLoader.formatFocusSummary(1500))
        assertEquals("1h", WidgetDataLoader.formatFocusSummary(3600))
        assertEquals("1h 15m", WidgetDataLoader.formatFocusSummary(4500))
    }

    @Test
    fun voiceTranscriptMerge_feedsDirectlyIntoNaturalLanguageParser() {
        assertEquals("Buy groceries tomorrow at 6pm", mergeVoiceTranscript("", "  buy groceries   tomorrow at 6pm "))
        assertEquals("Call Mom tomorrow at 5pm", mergeVoiceTranscript("Call Mom", "tomorrow at 5pm"))
        assertEquals("Existing title", mergeVoiceTranscript("Existing title", "   "))

        val today = LocalDate.of(2026, 12, 18)
        val spoken = mergeVoiceTranscript("", "pay electricity bill tomorrow at 6pm high priority")
        val parsed = TaskNaturalLanguageParser.parse(spoken, today = today)

        assertEquals("Pay electricity bill", parsed.cleanTitle)
        assertEquals(today.plusDays(1).toEpochDay(), parsed.scheduledDateEpochDay)
        assertEquals(18 * 60, parsed.scheduledTimeMinutes)
        assertEquals(Priority.HIGH, parsed.priority)
    }

    @Test
    fun taskViewModelMutations_triggerWidgetRefresh() = runTest(testDispatcher) {
        val now = 1_750_000_000_000L
        val clock = object : ClockProvider {
            override fun nowMillis(): Long = now
            override fun today(): LocalDate = Instant.ofEpochMilli(now).atZone(ZoneOffset.UTC).toLocalDate()
            override fun zoneId(): ZoneId = ZoneOffset.UTC
        }
        var refreshCount = 0
        val recordingUpdater = object : WidgetUpdater {
            override fun refreshAllWidgets() {
                refreshCount++
            }
        }

        val viewModel = TaskViewModel(
            repository = createTestRepository(),
            reminderScheduler = object : ReminderScheduler {
                override fun scheduleReminder(reminderId: Long, taskTitle: String, taskNotes: String, triggerAtMillis: Long) = Unit
                override fun cancelReminder(reminderId: Long) = Unit
            },
            focusTimerController = object : FocusTimerController {
                override fun syncSession(session: TimeSession?, taskTitle: String?) = Unit
            },
            clockProvider = clock,
            widgetUpdater = recordingUpdater
        )
        val collector = backgroundScope.launch { viewModel.tasks.collect {} }
        try {
            viewModel.addTask("Widget sync test", scheduleBucket = ScheduleBucket.TODAY)
            runCurrent()
            assertEquals(1, refreshCount)

            val task = viewModel.tasks.value.single()
            viewModel.toggleComplete(task)
            runCurrent()
            assertEquals(2, refreshCount)

            viewModel.deleteTask(task)
            runCurrent()
            assertEquals(3, refreshCount)
        } finally {
            collector.cancel()
            viewModel.viewModelScope.cancel()
        }
    }
}
