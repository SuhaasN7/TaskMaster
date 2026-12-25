package com.suhaas.taskmaster.data.mapper

import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.AttachmentEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.data.local.entity.ProjectHeadingEntity
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.SubtaskEntity
import com.suhaas.taskmaster.data.local.entity.TagEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.entity.TimeSessionEntity
import com.suhaas.taskmaster.data.local.relation.TaskDetails
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Attachment
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ProjectHeading
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.Reminder
import com.suhaas.taskmaster.domain.model.Subtask
import com.suhaas.taskmaster.domain.model.Tag
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TimeSession

fun AreaEntity.toDomain() = Area(
    id = id,
    title = title,
    notes = notes,
    colorHex = colorHex,
    iconName = iconName,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Area.toEntity() = AreaEntity(
    id = id,
    title = title,
    notes = notes,
    colorHex = colorHex,
    iconName = iconName,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ProjectEntity.toDomain() = Project(
    id = id,
    title = title,
    notes = notes,
    areaId = areaId,
    scheduleBucket = scheduleBucket,
    scheduledDateEpochDay = scheduledDateEpochDay,
    deadlineEpochDay = deadlineEpochDay,
    status = status,
    colorHex = colorHex,
    iconName = iconName,
    completedAt = completedAt,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Project.toEntity() = ProjectEntity(
    id = id,
    title = title,
    notes = notes,
    areaId = areaId,
    scheduleBucket = scheduleBucket,
    scheduledDateEpochDay = scheduledDateEpochDay,
    deadlineEpochDay = deadlineEpochDay,
    status = status,
    colorHex = colorHex,
    iconName = iconName,
    completedAt = completedAt,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ProjectHeadingEntity.toDomain() = ProjectHeading(
    id = id,
    projectId = projectId,
    title = title,
    sortOrder = sortOrder,
    createdAt = createdAt
)

fun ProjectHeading.toEntity() = ProjectHeadingEntity(
    id = id,
    projectId = projectId,
    title = title,
    sortOrder = sortOrder,
    createdAt = createdAt
)

fun SubtaskEntity.toDomain() = Subtask(
    id = id,
    taskId = taskId,
    title = title,
    isCompleted = isCompleted,
    sortOrder = sortOrder,
    completedAt = completedAt,
    createdAt = createdAt
)

fun Subtask.toEntity() = SubtaskEntity(
    id = id,
    taskId = taskId,
    title = title,
    isCompleted = isCompleted,
    sortOrder = sortOrder,
    completedAt = completedAt,
    createdAt = createdAt
)

fun ReminderEntity.toDomain() = Reminder(
    id = id,
    taskId = taskId,
    triggerAtMillis = triggerAtMillis,
    offsetMinutesBefore = offsetMinutesBefore,
    isEnabled = isEnabled,
    isTriggered = isTriggered,
    createdAt = createdAt
)

fun Reminder.toEntity() = ReminderEntity(
    id = id,
    taskId = taskId,
    triggerAtMillis = triggerAtMillis,
    offsetMinutesBefore = offsetMinutesBefore,
    isEnabled = isEnabled,
    isTriggered = isTriggered,
    createdAt = createdAt
)

fun AttachmentEntity.toDomain() = Attachment(
    id = id,
    taskId = taskId,
    type = type,
    uri = uri,
    displayName = displayName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    createdAt = createdAt
)

fun Attachment.toEntity() = AttachmentEntity(
    id = id,
    taskId = taskId,
    type = type,
    uri = uri,
    displayName = displayName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    createdAt = createdAt
)

fun TimeSessionEntity.toDomain() = TimeSession(
    id = id,
    taskId = taskId,
    mode = mode,
    phase = phase,
    status = status,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    targetDurationSeconds = targetDurationSeconds,
    elapsedSeconds = elapsedSeconds,
    notes = notes,
    createdAt = createdAt
)

fun TimeSession.toEntity() = TimeSessionEntity(
    id = id,
    taskId = taskId,
    mode = mode,
    phase = phase,
    status = status,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    targetDurationSeconds = targetDurationSeconds,
    elapsedSeconds = elapsedSeconds,
    notes = notes,
    createdAt = createdAt
)

fun TaskEntity.toDomain() = Task(
    id = id,
    title = title,
    notes = notes,
    status = status,
    priority = Priority.fromLevel(priority),
    scheduleBucket = scheduleBucket,
    scheduledDateEpochDay = scheduledDateEpochDay,
    scheduledTimeMinutes = scheduledTimeMinutes,
    endDateEpochDay = endDateEpochDay,
    endTimeMinutes = endTimeMinutes,
    deadlineEpochDay = deadlineEpochDay,
    deadlineTimeMinutes = deadlineTimeMinutes,
    areaId = areaId,
    projectId = projectId,
    headingId = headingId,
    recurrenceRule = RecurrenceRule(
        mode = recurrenceMode,
        frequency = recurrenceFrequency,
        interval = recurrenceInterval,
        daysOfWeek = RecurrenceRule.fromDaysBitmask(recurrenceDaysOfWeekBitmask),
        dayOfMonth = recurrenceDayOfMonth,
        endDateEpochDay = recurrenceEndEpochDay
    ),
    isRecurringTemplate = isRecurringTemplate,
    parentTemplateId = parentTemplateId,
    sortOrder = sortOrder,
    completedAt = completedAt,
    deletedAt = deletedAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun TagEntity.toDomain() = Tag(
    id = id,
    name = name,
    createdAt = createdAt
)

fun Tag.toEntity() = TagEntity(
    id = id,
    name = name,
    createdAt = createdAt
)

fun TaskDetails.toDomain(): Task = task.toDomain().copy(
    area = area?.toDomain(),
    project = project?.toDomain(),
    heading = heading?.toDomain(),
    subtasks = subtasks.sortedBy { it.sortOrder }.map { it.toDomain() },
    reminders = reminders.sortedBy { it.triggerAtMillis }.map { it.toDomain() },
    attachments = attachments.sortedByDescending { it.createdAt }.map { it.toDomain() },
    timeSessions = timeSessions.sortedByDescending { it.startedAtMillis }.map { it.toDomain() },
    tags = tags.sortedBy { it.name.lowercase() }.map { it.toDomain() }
)

fun Task.toEntity(
    status: com.suhaas.taskmaster.domain.model.TaskStatus = this.status,
    completedAt: Long? = this.completedAt,
    deletedAt: Long? = this.deletedAt,
    updatedAt: Long = this.updatedAt
) = TaskEntity(
    id = id,
    title = title,
    notes = notes,
    status = status,
    priority = priority.level,
    scheduleBucket = scheduleBucket,
    scheduledDateEpochDay = scheduledDateEpochDay,
    scheduledTimeMinutes = scheduledTimeMinutes,
    endDateEpochDay = endDateEpochDay,
    endTimeMinutes = endTimeMinutes,
    deadlineEpochDay = deadlineEpochDay,
    deadlineTimeMinutes = deadlineTimeMinutes,
    areaId = areaId,
    projectId = projectId,
    headingId = headingId,
    recurrenceMode = recurrenceRule.mode,
    recurrenceFrequency = recurrenceRule.frequency,
    recurrenceInterval = recurrenceRule.interval,
    recurrenceDaysOfWeekBitmask = recurrenceRule.toDaysBitmask(),
    recurrenceDayOfMonth = recurrenceRule.dayOfMonth,
    recurrenceEndEpochDay = recurrenceRule.endDateEpochDay,
    isRecurringTemplate = isRecurringTemplate,
    parentTemplateId = parentTemplateId,
    sortOrder = sortOrder,
    completedAt = completedAt,
    deletedAt = deletedAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)
