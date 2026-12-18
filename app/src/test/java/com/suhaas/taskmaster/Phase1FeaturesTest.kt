package com.suhaas.taskmaster

import androidx.lifecycle.viewModelScope
import com.suhaas.taskmaster.audio.FeedbackManager
import com.suhaas.taskmaster.audio.PcmSoundSynthesizer
import com.suhaas.taskmaster.audio.SoundCue
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.domain.model.CompletionSoundStyle
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.time.ClockProvider
import com.suhaas.taskmaster.notification.FocusTimerController
import com.suhaas.taskmaster.notification.ReminderScheduler
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import com.suhaas.taskmaster.ui.screens.computeDaysRemainingInTrash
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class Phase1FeaturesTest {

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
    fun pcmSynthesizer_generatesBubblePopAndAllCuesCleanlyAndRespectsOff() {
        val bubblePop = PcmSoundSynthesizer.synthesizeCompletion(CompletionSoundStyle.BUBBLE_POP)
        // 150ms at 44.1 kHz = 6615 samples
        assertEquals((150L * PcmSoundSynthesizer.SAMPLE_RATE / 1000L).toInt(), bubblePop.size)
        val peak = bubblePop.maxOf { abs(it.toInt()) }
        assertTrue("Bubble Pop should have audible signal", peak > 5_000)
        assertTrue("Bubble Pop should stay below hard clip", peak < Short.MAX_VALUE)

        // All non-OFF completion styles produce audible PCM
        listOf(
            CompletionSoundStyle.BUBBLE_POP,
            CompletionSoundStyle.WARM_POP,
            CompletionSoundStyle.GLASS_CHIME,
            CompletionSoundStyle.MARIMBA
        ).forEach { style ->
            val pcm = PcmSoundSynthesizer.synthesizeCompletion(style)
            assertTrue("Style $style should not be empty", pcm.isNotEmpty())
            assertTrue("Style $style should have audible energy", pcm.maxOf { abs(it.toInt()) } > 2_000)
        }

        // OFF produces empty array for both completion and all supporting cues
        assertTrue(PcmSoundSynthesizer.synthesizeCompletion(CompletionSoundStyle.OFF).isEmpty())
        SoundCue.entries.forEach { cue ->
            assertTrue(
                "Cue $cue should be silent when style is OFF",
                PcmSoundSynthesizer.synthesizeCue(cue, CompletionSoundStyle.OFF).isEmpty()
            )
            assertTrue(
                "Cue $cue should produce audio when enabled",
                PcmSoundSynthesizer.synthesizeCue(cue, CompletionSoundStyle.BUBBLE_POP).isNotEmpty()
            )
        }
    }

    @Test
    fun trashLifecycle_softDeletesRestoresPurgesAfter30DaysAndEmptiesCleanly() = runTest(testDispatcher) {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 1_750_000_000_000L
        val clock = MutableClock(now)
        val reminderDao = FakeReminderDao()
        val taskDao = FakeTaskDao(
            initial = listOf(
                TaskEntity(id = 1L, title = "Active task"),
                TaskEntity(id = 2L, title = "Old deleted task", deletedAt = now - 31 * dayMs),
                TaskEntity(id = 3L, title = "Recent deleted task", deletedAt = now - 5 * dayMs)
            ),
            reminderDao = reminderDao
        )
        reminderDao.insertReminders(
            listOf(
                ReminderEntity(id = 100L, taskId = 1L, triggerAtMillis = now + 3_600_000L),
                ReminderEntity(id = 101L, taskId = 3L, triggerAtMillis = now + 3_600_000L)
            )
        )
        val repository = createTestRepository(taskDao = taskDao, reminderDao = reminderDao)
        val feedback = RecordingFeedbackManager()
        val viewModel = TaskViewModel(
            repository = repository,
            reminderScheduler = NoOpScheduler,
            focusTimerController = NoOpTimerController,
            clockProvider = clock,
            feedbackManager = feedback
        )
        val c1 = backgroundScope.launch { viewModel.tasks.collect {} }
        val c2 = backgroundScope.launch { viewModel.trashedTasks.collect {} }
        try {
            runCurrent()

            // Init auto-purged the 31-day-old deleted task, kept the 5-day-old one
            assertEquals(listOf("Active task"), viewModel.tasks.value.map { it.title })
            assertEquals(listOf("Recent deleted task"), viewModel.trashedTasks.value.map { it.title })
            assertEquals(25, computeDaysRemainingInTrash(now - 5 * dayMs, now))

            // Active future reminders must exclude soft-deleted tasks
            val activeReminders = repository.getActiveFutureRemindersWithTasks(now)
            assertEquals(listOf(100L), activeReminders.map { it.first.id })

            // Soft delete active task -> moves to Trash and triggers SWIPE_DELETE cue
            val active = viewModel.tasks.value.single()
            viewModel.deleteTask(active)
            runCurrent()
            assertTrue(viewModel.tasks.value.isEmpty())
            assertEquals(2, viewModel.trashedTasks.value.size)
            assertEquals(SoundCue.SWIPE_DELETE, feedback.cues.last())

            // Restore one task from Trash
            val deletedActive = viewModel.trashedTasks.value.first { it.id == active.id }
            viewModel.restoreTask(deletedActive)
            runCurrent()
            assertEquals(listOf("Active task"), viewModel.tasks.value.map { it.title })
            assertEquals(listOf("Recent deleted task"), viewModel.trashedTasks.value.map { it.title })

            // Empty Trash removes remaining trashed item permanently, keeps active task
            viewModel.emptyTrash()
            runCurrent()
            assertTrue(viewModel.trashedTasks.value.isEmpty())
            assertEquals(listOf("Active task"), viewModel.tasks.value.map { it.title })
        } finally {
            c1.cancel()
            c2.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun bulkMultiSelect_movesToTodayAssignsProjectSetsPriorityAndBatchDeletesWithUndo() = runTest(testDispatcher) {
        val today = LocalDate.of(2026, 12, 18)
        val now = today.atTime(10, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val clock = MutableClock(now)

        val areaDao = FakeAreaDao(listOf(AreaEntity(id = 10L, title = "Work")))
        val projectDao = FakeProjectDao(
            initialProjects = listOf(ProjectEntity(id = 20L, areaId = 10L, title = "v2 Launch"))
        )
        val taskDao = FakeTaskDao(
            initial = listOf(
                TaskEntity(id = 1L, title = "Task A", scheduleBucket = ScheduleBucket.INBOX, headingId = 99L),
                TaskEntity(id = 2L, title = "Task B", scheduleBucket = ScheduleBucket.SOMEDAY),
                TaskEntity(id = 3L, title = "Task C", scheduleBucket = ScheduleBucket.INBOX)
            )
        )
        val repository = createTestRepository(
            taskDao = taskDao,
            areaDao = areaDao,
            projectDao = projectDao
        )
        val feedback = RecordingFeedbackManager()
        val viewModel = TaskViewModel(
            repository = repository,
            reminderScheduler = NoOpScheduler,
            focusTimerController = NoOpTimerController,
            clockProvider = clock,
            feedbackManager = feedback
        )
        val c1 = backgroundScope.launch { viewModel.tasks.collect {} }
        val c2 = backgroundScope.launch { viewModel.trashedTasks.collect {} }
        val batchDeletedEvents = mutableListOf<Int>()
        val c3 = backgroundScope.launch {
            viewModel.deletedBatchEvents.collect { batchDeletedEvents.add(it.size) }
        }
        try {
            runCurrent()
            val selectedTwo = viewModel.tasks.value.filter { it.id in setOf(1L, 2L) }

            // 1. Bulk Assign Project -> sets areaId=10, projectId=20, clears stale headingId, moves INBOX->ANYTIME
            viewModel.bulkAssignAreaProject(selectedTwo, areaId = null, projectId = 20L)
            runCurrent()
            val afterAssign = viewModel.tasks.value.associateBy { it.id }
            assertEquals(10L, afterAssign[1L]?.areaId)
            assertEquals(20L, afterAssign[1L]?.projectId)
            assertNull(afterAssign[1L]?.headingId)
            assertEquals(ScheduleBucket.ANYTIME, afterAssign[1L]?.scheduleBucket)
            assertEquals(ScheduleBucket.SOMEDAY, afterAssign[2L]?.scheduleBucket) // Preserved Someday!

            // 2. Bulk Move to Today
            viewModel.bulkMoveToToday(listOf(afterAssign[1L]!!, afterAssign[2L]!!))
            runCurrent()
            val afterToday = viewModel.tasks.value.associateBy { it.id }
            assertEquals(ScheduleBucket.TODAY, afterToday[1L]?.scheduleBucket)
            assertEquals(today.toEpochDay(), afterToday[1L]?.scheduledDateEpochDay)
            assertEquals(ScheduleBucket.TODAY, afterToday[2L]?.scheduleBucket)

            // 3. Bulk Set Priority
            viewModel.bulkSetPriority(listOf(afterToday[1L]!!, afterToday[2L]!!), Priority.HIGH)
            runCurrent()
            val afterPrio = viewModel.tasks.value.associateBy { it.id }
            assertEquals(Priority.HIGH, afterPrio[1L]?.priority)
            assertEquals(Priority.HIGH, afterPrio[2L]?.priority)
            assertEquals(Priority.NONE, afterPrio[3L]?.priority)

            // 4. Bulk Delete -> soft deletes both to Trash & emits undo batch event
            val toDelete = listOf(afterPrio[1L]!!, afterPrio[2L]!!)
            viewModel.bulkDeleteTasks(toDelete)
            runCurrent()
            assertEquals(listOf(3L), viewModel.tasks.value.map { it.id })
            assertEquals(setOf(1L, 2L), viewModel.trashedTasks.value.map { it.id }.toSet())
            assertEquals(listOf(2), batchDeletedEvents)
            assertEquals(SoundCue.SWIPE_DELETE, feedback.cues.last())

            // 5. Undo Bulk Delete -> restores both tasks cleanly
            viewModel.bulkRestoreTasks(toDelete)
            runCurrent()
            assertEquals(3, viewModel.tasks.value.size)
            assertTrue(viewModel.trashedTasks.value.isEmpty())
            assertNotNull(viewModel.tasks.value.find { it.id == 1L })
            assertFalse(viewModel.tasks.value.any { it.isDeleted })
        } finally {
            c1.cancel()
            c2.cancel()
            c3.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun completeAndReopenProject_movesBetweenActiveAndCompletedLists() = runTest(testDispatcher) {
        val now = 1_750_000_000_000L
        val clock = MutableClock(now)
        val projectDao = FakeProjectDao(
            initialProjects = listOf(
                ProjectEntity(id = 1L, title = "Birthday Party", status = TaskStatus.OPEN),
                ProjectEntity(id = 2L, title = "Launch v2", status = TaskStatus.OPEN)
            )
        )
        val repository = createTestRepository(projectDao = projectDao)
        val feedback = RecordingFeedbackManager()
        val viewModel = TaskViewModel(
            repository = repository,
            reminderScheduler = NoOpScheduler,
            focusTimerController = NoOpTimerController,
            clockProvider = clock,
            feedbackManager = feedback
        )
        val c1 = backgroundScope.launch { viewModel.activeProjects.collect {} }
        val c2 = backgroundScope.launch { viewModel.completedProjects.collect {} }
        try {
            runCurrent()
            assertEquals(listOf("Birthday Party", "Launch v2"), viewModel.activeProjects.value.map { it.title })
            assertTrue(viewModel.completedProjects.value.isEmpty())

            // Complete project -> moves out of activeProjects into completedProjects & plays completion cue
            val party = viewModel.activeProjects.value.first { it.id == 1L }
            viewModel.toggleProjectComplete(party)
            runCurrent()
            assertEquals(listOf("Launch v2"), viewModel.activeProjects.value.map { it.title })
            assertEquals(listOf("Birthday Party"), viewModel.completedProjects.value.map { it.title })
            assertEquals(SoundCue.TASK_COMPLETE, feedback.cues.last())

            // Reopen project -> returns to activeProjects
            val completedParty = viewModel.completedProjects.value.single()
            viewModel.toggleProjectComplete(completedParty)
            runCurrent()
            assertEquals(2, viewModel.activeProjects.value.size)
            assertTrue(viewModel.completedProjects.value.isEmpty())
            assertTrue(feedback.lightTicks > 0)
        } finally {
            c1.cancel()
            c2.cancel()
            viewModel.viewModelScope.cancel()
        }
    }
}

private class MutableClock(
    var millis: Long,
    private val zone: ZoneId = ZoneOffset.UTC
) : ClockProvider {
    override fun nowMillis(): Long = millis
    override fun today(): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    override fun zoneId(): ZoneId = zone
}

private class RecordingFeedbackManager : FeedbackManager {
    val cues = mutableListOf<SoundCue>()
    val previews = mutableListOf<CompletionSoundStyle>()
    var lightTicks = 0

    override fun playCue(cue: SoundCue) {
        cues.add(cue)
    }

    override fun previewCompletionSound(style: CompletionSoundStyle) {
        previews.add(style)
    }

    override fun performLightTickHaptic() {
        lightTicks++
    }
}

private object NoOpScheduler : ReminderScheduler {
    override fun scheduleReminder(reminderId: Long, taskTitle: String, taskNotes: String, triggerAtMillis: Long) = Unit
    override fun cancelReminder(reminderId: Long) = Unit
}

private object NoOpTimerController : FocusTimerController {
    override fun syncSession(session: TimeSession?, taskTitle: String?) = Unit
}
