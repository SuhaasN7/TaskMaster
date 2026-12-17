package com.suhaas.taskmaster

import com.suhaas.taskmaster.data.local.DatabaseTransactionRunner
import com.suhaas.taskmaster.data.local.converter.TaskMasterConverters
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.domain.model.Attachment
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.Reminder
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Subtask
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.domain.recurrence.RecurrenceCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.TimeZone

class RecurrenceAndDatabaseTest {

    @Test
    fun fixedSchedule_weeklyDaysOfWeek_advancesAcrossSelectedDaysAndInterval() {
        val rule = RecurrenceRule(
            mode = RecurrenceMode.FIXED_SCHEDULE,
            frequency = RecurrenceFrequency.WEEKLY,
            interval = 2,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )
        val monday = LocalDate.of(2026, 12, 7) // Monday

        val nextSameWeek = RecurrenceCalculator.nextOccurrenceDate(
            rule = rule,
            scheduledDate = monday,
            completionDate = monday
        )
        assertEquals(LocalDate.of(2026, 12, 9), nextSameWeek) // Wednesday same week

        val nextAfterWednesday = RecurrenceCalculator.nextOccurrenceDate(
            rule = rule,
            scheduledDate = LocalDate.of(2026, 12, 9),
            completionDate = LocalDate.of(2026, 12, 9)
        )
        assertEquals(LocalDate.of(2026, 12, 21), nextAfterWednesday) // Monday 2 weeks later
    }

    @Test
    fun fixedSchedule_monthlyClampsEndOfMonth() {
        val rule = RecurrenceRule(
            mode = RecurrenceMode.FIXED_SCHEDULE,
            frequency = RecurrenceFrequency.MONTHLY,
            interval = 1,
            dayOfMonth = 31
        )
        val jan31 = LocalDate.of(2026, 1, 31)

        val next = RecurrenceCalculator.nextOccurrenceDate(
            rule = rule,
            scheduledDate = jan31,
            completionDate = jan31
        )
        assertEquals(LocalDate.of(2026, 2, 28), next)
    }

    @Test
    fun afterCompletion_usesCompletionDateInsteadOfOriginalSchedule() {
        val rule = RecurrenceRule(
            mode = RecurrenceMode.AFTER_COMPLETION,
            frequency = RecurrenceFrequency.DAILY,
            interval = 3
        )
        val scheduled = LocalDate.of(2026, 12, 1)
        val completedLate = LocalDate.of(2026, 12, 5)

        val next = RecurrenceCalculator.nextOccurrenceDate(
            rule = rule,
            scheduledDate = scheduled,
            completionDate = completedLate
        )
        assertEquals(LocalDate.of(2026, 12, 8), next)
    }

    @Test
    fun recurrenceStopsWhenPastEndDate() {
        val rule = RecurrenceRule(
            mode = RecurrenceMode.FIXED_SCHEDULE,
            frequency = RecurrenceFrequency.DAILY,
            interval = 1,
            endDateEpochDay = LocalDate.of(2026, 12, 5).toEpochDay()
        )
        val dec5 = LocalDate.of(2026, 12, 5)

        val next = RecurrenceCalculator.nextOccurrenceDate(
            rule = rule,
            scheduledDate = dec5,
            completionDate = dec5
        )
        assertNull(next)
    }

    @Test
    fun completingRecurringTask_createsNextOccurrenceWithResetSubtasks() = runBlocking {
        val taskDao = FakeTaskDao()
        val subtaskDao = FakeSubtaskDao()
        val repository = createTestRepository(taskDao = taskDao, subtaskDao = subtaskDao)

        val rule = RecurrenceRule(
            mode = RecurrenceMode.AFTER_COMPLETION,
            frequency = RecurrenceFrequency.DAILY,
            interval = 2
        )
        val today = LocalDate.of(2026, 12, 5)
        val taskId = repository.addTask(
            title = "Water plants",
            priority = Priority.MEDIUM,
            scheduleBucket = ScheduleBucket.TODAY,
            recurrenceRule = rule
        )
        subtaskDao.insertSubtask(
            com.suhaas.taskmaster.data.local.entity.SubtaskEntity(
                taskId = taskId,
                title = "Living room",
                isCompleted = true
            )
        )

        val initialTask = repository.getTasks().first().single()
        repository.toggleComplete(initialTask, completionDate = today)

        val allTasks = repository.getTasks().first()
        assertEquals(2, allTasks.size)

        val completed = allTasks.first { it.isCompleted }
        val next = allTasks.first { !it.isCompleted }

        assertEquals(TaskStatus.COMPLETED, completed.status)
        assertNotNull(completed.completedAt)
        assertEquals(LocalDate.of(2026, 12, 7).toEpochDay(), next.scheduledDateEpochDay)
        assertEquals(ScheduleBucket.SCHEDULED, next.scheduleBucket)
        assertEquals(Priority.MEDIUM, next.priority)
        assertEquals(completed.id, next.parentTemplateId)

        val clonedSubtasks = subtaskDao.getSubtasksForTaskOnce(next.id)
        assertEquals(1, clonedSubtasks.size)
        assertEquals("Living room", clonedSubtasks.single().title)
        assertFalse(clonedSubtasks.single().isCompleted)
    }

    @Test
    fun recompletingRecurringTask_doesNotSpawnDuplicateOccurrence_andRunsInTransaction() = runBlocking {
        var transactionCount = 0
        val countingRunner = object : DatabaseTransactionRunner {
            override suspend fun <R> runInTransaction(block: suspend () -> R): R {
                transactionCount++
                return block()
            }
        }
        val taskDao = FakeTaskDao()
        val repository = createTestRepository(taskDao = taskDao, transactionRunner = countingRunner)

        val rule = RecurrenceRule(
            mode = RecurrenceMode.FIXED_SCHEDULE,
            frequency = RecurrenceFrequency.DAILY,
            interval = 1
        )
        val dec5 = LocalDate.of(2026, 12, 5)
        repository.addTask(
            title = "Daily review",
            scheduledDateEpochDay = dec5.toEpochDay(),
            scheduleBucket = ScheduleBucket.TODAY,
            recurrenceRule = rule
        )

        val original = repository.getTasks().first().single()
        repository.toggleComplete(original, completionDate = dec5)
        assertEquals(2, repository.getTasks().first().size)
        assertEquals(1, transactionCount)

        // Uncheck and re-check the original occurrence: must NOT create a duplicate Dec 6 task.
        val completedOriginal = repository.getTasks().first().first { it.id == original.id }
        repository.toggleComplete(completedOriginal, completionDate = dec5)
        val reopenedOriginal = repository.getTasks().first().first { it.id == original.id }
        repository.toggleComplete(reopenedOriginal, completionDate = dec5)

        val tasksAfterRecomplete = repository.getTasks().first()
        assertEquals(2, tasksAfterRecomplete.size)
        assertEquals(3, transactionCount)

        // Completing the Dec 6 occurrence legitimately creates Dec 7.
        val dec6Occurrence = tasksAfterRecomplete.first { !it.isCompleted }
        repository.toggleComplete(dec6Occurrence, completionDate = LocalDate.of(2026, 12, 6))
        val tasksAfterSecond = repository.getTasks().first()
        assertEquals(3, tasksAfterSecond.size)
        assertEquals(
            LocalDate.of(2026, 12, 7).toEpochDay(),
            tasksAfterSecond.first { !it.isCompleted }.scheduledDateEpochDay
        )
    }

    @Test
    fun restoreTask_recreatesTaskWithChildrenAndSanitizesMissingForeignKeys() = runBlocking {
        val taskDao = FakeTaskDao()
        val areaDao = FakeAreaDao(listOf(AreaEntity(id = 10L, title = "Work")))
        val projectDao = FakeProjectDao(
            initialProjects = listOf(ProjectEntity(id = 20L, title = "Launch", areaId = 10L))
        )
        val subtaskDao = FakeSubtaskDao()
        val reminderDao = FakeReminderDao()
        val attachmentDao = FakeAttachmentDao()
        val timeSessionDao = FakeTimeSessionDao()
        var transactionCount = 0
        val runner = object : DatabaseTransactionRunner {
            override suspend fun <R> runInTransaction(block: suspend () -> R): R {
                transactionCount++
                return block()
            }
        }
        val repository = createTestRepository(
            taskDao = taskDao,
            areaDao = areaDao,
            projectDao = projectDao,
            subtaskDao = subtaskDao,
            reminderDao = reminderDao,
            attachmentDao = attachmentDao,
            timeSessionDao = timeSessionDao,
            transactionRunner = runner
        )

        val deletedTask = Task(
            id = 42L,
            title = "Prepare release notes",
            notes = "Include changelog",
            priority = Priority.HIGH,
            areaId = 10L,
            projectId = 20L,
            headingId = 999L, // Missing heading should be cleared safely
            subtasks = listOf(Subtask(id = 1L, taskId = 42L, title = "Draft bullet points")),
            reminders = listOf(Reminder(id = 2L, taskId = 42L, triggerAtMillis = 999_999L)),
            attachments = listOf(
                Attachment(id = 3L, taskId = 42L, type = AttachmentType.LINK, uri = "https://example.com", displayName = "Spec")
            ),
            timeSessions = listOf(
                TimeSession(id = 4L, taskId = 42L, status = TimeSessionStatus.COMPLETED, elapsedSeconds = 1500)
            )
        )

        val restoredId = repository.restoreTask(deletedTask)

        assertEquals(1, transactionCount)
        assertEquals(42L, restoredId)
        val restored = repository.getTasks().first().single()
        assertEquals("Prepare release notes", restored.title)
        assertEquals(10L, restored.areaId)
        assertEquals(20L, restored.projectId)
        assertNull(restored.headingId)
        assertEquals(1, subtaskDao.getSubtasksForTaskOnce(42L).size)
        assertEquals(1, reminderDao.items.value.size)
        assertEquals(1, attachmentDao.items.value.size)
        assertEquals(1, timeSessionDao.items.value.size)
    }

    @Test
    fun daysBitmaskAndConverters_roundTripCleanly() {
        val days = setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY)
        val bitmask = RecurrenceRule(daysOfWeek = days).toDaysBitmask()
        assertEquals(days, RecurrenceRule.fromDaysBitmask(bitmask))

        val converters = TaskMasterConverters()
        assertEquals(TaskStatus.CANCELED, converters.toTaskStatus(converters.fromTaskStatus(TaskStatus.CANCELED)))
        assertEquals(ScheduleBucket.EVENING, converters.toScheduleBucket(converters.fromScheduleBucket(ScheduleBucket.EVENING)))
        assertEquals(RecurrenceMode.AFTER_COMPLETION, converters.toRecurrenceMode(converters.fromRecurrenceMode(RecurrenceMode.AFTER_COMPLETION)))
        assertEquals(RecurrenceFrequency.YEARLY, converters.toRecurrenceFrequency(converters.fromRecurrenceFrequency(RecurrenceFrequency.YEARLY)))
        assertEquals(AttachmentType.AUDIO, converters.toAttachmentType(converters.fromAttachmentType(AttachmentType.AUDIO)))
        assertEquals(TimeTrackingMode.STOPWATCH, converters.toTimeTrackingMode(converters.fromTimeTrackingMode(TimeTrackingMode.STOPWATCH)))
        assertEquals(PomodoroPhase.SHORT_BREAK, converters.toPomodoroPhase(converters.fromPomodoroPhase(PomodoroPhase.SHORT_BREAK)))
        assertEquals(TimeSessionStatus.PAUSED, converters.toTimeSessionStatus(converters.fromTimeSessionStatus(TimeSessionStatus.PAUSED)))
        assertTrue(converters.toRecurrenceFrequency(null) == null)
    }

    @Test
    fun datePickerUtcHelpers_roundTripAcrossNegativeAndPositiveTimezones() {
        val originalZone = TimeZone.getDefault()
        val targetDate = LocalDate.of(2026, 12, 17)
        val epochDay = targetDate.toEpochDay()
        try {
            listOf("UTC", "Asia/Kolkata", "America/Los_Angeles", "Pacific/Kiritimati").forEach { zoneId ->
                TimeZone.setDefault(TimeZone.getTimeZone(zoneId))
                val utcMillis = Task.epochDayToUtcMillis(epochDay)
                assertEquals(
                    "Round-trip failed in timezone $zoneId",
                    epochDay,
                    Task.utcMillisToEpochDay(utcMillis)
                )
            }
        } finally {
            TimeZone.setDefault(originalZone)
        }
    }
}
