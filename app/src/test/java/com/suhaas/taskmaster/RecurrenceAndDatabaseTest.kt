package com.suhaas.taskmaster

import com.suhaas.taskmaster.data.local.converter.TaskMasterConverters
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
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
