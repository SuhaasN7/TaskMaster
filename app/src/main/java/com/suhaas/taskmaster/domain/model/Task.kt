package com.suhaas.taskmaster.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class Task(
    val id: Long = 0,
    val title: String,
    val notes: String = "",
    val status: TaskStatus = TaskStatus.OPEN,
    val priority: Priority = Priority.NONE,
    val scheduleBucket: ScheduleBucket = ScheduleBucket.INBOX,
    val scheduledDateEpochDay: Long? = null,
    val scheduledTimeMinutes: Int? = null,
    val endDateEpochDay: Long? = null,
    val endTimeMinutes: Int? = null,
    val deadlineEpochDay: Long? = null,
    val deadlineTimeMinutes: Int? = null,
    val areaId: Long? = null,
    val projectId: Long? = null,
    val headingId: Long? = null,
    val recurrenceRule: RecurrenceRule = RecurrenceRule(),
    val isRecurringTemplate: Boolean = false,
    val parentTemplateId: Long? = null,
    val sortOrder: Int = 0,
    val completedAt: Long? = null,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val area: Area? = null,
    val project: Project? = null,
    val heading: ProjectHeading? = null,
    val subtasks: List<Subtask> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val attachments: List<Attachment> = emptyList(),
    val timeSessions: List<TimeSession> = emptyList(),
    val tags: List<Tag> = emptyList()
) {
    val isCompleted: Boolean
        get() = status == TaskStatus.COMPLETED

    val isDeleted: Boolean
        get() = deletedAt != null

    /**
     * Compatibility accessor in epoch millis (start of scheduled day in system default zone).
     */
    val dueDate: Long?
        get() = scheduledDateEpochDay?.let { epochDay ->
            LocalDate.ofEpochDay(epochDay)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }

    val totalTrackedSeconds: Int
        get() = timeSessions
            .filter { it.phase == PomodoroPhase.FOCUS || it.phase == PomodoroPhase.FREE_TRACK }
            .sumOf { it.elapsedSeconds }

    companion object {
        fun millisToEpochDay(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long =
            Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate().toEpochDay()

        /**
         * Converts a calendar [epochDay] to UTC midnight milliseconds as expected by Material 3 DatePicker.
         */
        fun epochDayToUtcMillis(epochDay: Long): Long =
            LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        /**
         * Converts UTC midnight milliseconds emitted by Material 3 DatePicker back to a calendar epoch day.
         */
        fun utcMillisToEpochDay(utcMillis: Long): Long =
            Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
    }
}
