package com.suhaas.taskmaster.domain.model

data class DraftReminder(
    val triggerAtMillis: Long,
    val offsetMinutesBefore: Int? = null
)

data class DraftAttachment(
    val type: AttachmentType,
    val uri: String,
    val displayName: String,
    val mimeType: String? = null,
    val sizeBytes: Long? = null
)

data class NewTaskDraft(
    val title: String,
    val notes: String = "",
    val priority: Priority = Priority.NONE,
    val scheduleBucket: ScheduleBucket? = null,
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
    val subtasks: List<String> = emptyList(),
    val reminders: List<DraftReminder> = emptyList(),
    val attachments: List<DraftAttachment> = emptyList(),
    val tagNames: List<String> = emptyList()
)

data class CreatedTaskResult(
    val taskId: Long,
    val title: String,
    val notes: String,
    val createdReminders: List<Reminder>
)
