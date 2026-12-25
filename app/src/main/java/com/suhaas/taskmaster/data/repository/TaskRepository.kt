package com.suhaas.taskmaster.data.repository

import com.suhaas.taskmaster.data.local.DatabaseTransactionRunner
import com.suhaas.taskmaster.data.local.dao.AreaDao
import com.suhaas.taskmaster.data.local.dao.AttachmentDao
import com.suhaas.taskmaster.data.local.dao.NoOpTagDao
import com.suhaas.taskmaster.data.local.dao.ProjectDao
import com.suhaas.taskmaster.data.local.dao.ReminderDao
import com.suhaas.taskmaster.data.local.dao.SubtaskDao
import com.suhaas.taskmaster.data.local.dao.TagDao
import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.dao.TimeSessionDao
import com.suhaas.taskmaster.data.local.entity.SubtaskEntity
import com.suhaas.taskmaster.data.local.entity.TagEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.entity.TaskTagCrossRef
import com.suhaas.taskmaster.data.mapper.toDomain
import com.suhaas.taskmaster.data.mapper.toEntity
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Attachment
import com.suhaas.taskmaster.domain.model.CreatedTaskResult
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
import com.suhaas.taskmaster.domain.recurrence.RecurrenceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val areaDao: AreaDao,
    private val projectDao: ProjectDao,
    private val subtaskDao: SubtaskDao,
    private val reminderDao: ReminderDao,
    private val attachmentDao: AttachmentDao,
    private val timeSessionDao: TimeSessionDao,
    private val transactionRunner: DatabaseTransactionRunner = DatabaseTransactionRunner.NoOp,
    private val tagDao: TagDao = NoOpTagDao
) {
    fun getTasks(): Flow<List<Task>> =
        taskDao.getAllTaskDetails().map { list ->
            list.map { it.toDomain() }.sortedWith(TASK_COMPARATOR)
        }

    fun getInboxTasks(): Flow<List<Task>> =
        taskDao.getInboxTaskDetails().map { list ->
            list.map { it.toDomain() }.sortedWith(TASK_COMPARATOR)
        }

    fun getTodayTasks(todayEpochDay: Long = LocalDate.now().toEpochDay()): Flow<List<Task>> =
        taskDao.getTodayTaskDetails(todayEpochDay).map { list ->
            list.map { it.toDomain() }.sortedWith(TASK_COMPARATOR)
        }

    fun getUpcomingTasks(todayEpochDay: Long = LocalDate.now().toEpochDay()): Flow<List<Task>> =
        taskDao.getUpcomingTaskDetails(todayEpochDay).map { list ->
            list.map { it.toDomain() }
        }

    fun getAnytimeTasks(): Flow<List<Task>> =
        taskDao.getAnytimeTaskDetails().map { list ->
            list.map { it.toDomain() }.sortedWith(TASK_COMPARATOR)
        }

    fun getSomedayTasks(): Flow<List<Task>> =
        taskDao.getSomedayTaskDetails().map { list ->
            list.map { it.toDomain() }.sortedWith(TASK_COMPARATOR)
        }

    fun getLogbookTasks(): Flow<List<Task>> =
        taskDao.getLogbookTaskDetails().map { list ->
            list.map { it.toDomain() }
        }

    fun getDeletedTasks(): Flow<List<Task>> =
        taskDao.getDeletedTaskDetails().map { list ->
            list.map { it.toDomain() }
        }

    fun getTasksByProject(projectId: Long): Flow<List<Task>> =
        taskDao.getTaskDetailsByProject(projectId).map { list ->
            list.map { it.toDomain() }.sortedWith(TASK_COMPARATOR)
        }

    fun getDirectAreaTasks(areaId: Long): Flow<List<Task>> =
        taskDao.getDirectAreaTaskDetails(areaId).map { list ->
            list.map { it.toDomain() }.sortedWith(TASK_COMPARATOR)
        }

    fun getTaskById(taskId: Long): Flow<Task?> =
        taskDao.getTaskDetailsById(taskId).map { it?.toDomain() }

    suspend fun getTaskSnapshot(taskId: Long): Task? =
        taskDao.getTaskById(taskId)?.toDomain()

    suspend fun addTask(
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
    ): Long {
        val scheduledEpochDay = scheduledDateEpochDay ?: dueDate?.let { Task.millisToEpochDay(it) }
        val resolvedBucket = scheduleBucket ?: resolveScheduleBucket(
            scheduledEpochDay = scheduledEpochDay,
            areaId = areaId,
            projectId = projectId
        )
        val now = System.currentTimeMillis()
        return taskDao.insertTask(
            TaskEntity(
                title = title,
                notes = notes,
                priority = priority.level,
                scheduleBucket = resolvedBucket,
                scheduledDateEpochDay = scheduledEpochDay,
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
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun createTaskWithExtras(draft: NewTaskDraft): CreatedTaskResult =
        transactionRunner.runInTransaction {
            val cleanTitle = draft.title.trim()
            val cleanNotes = draft.notes.trim()
            val resolvedBucket = draft.scheduleBucket ?: resolveScheduleBucket(
                scheduledEpochDay = draft.scheduledDateEpochDay,
                areaId = draft.areaId,
                projectId = draft.projectId
            )
            val now = System.currentTimeMillis()
            val taskId = taskDao.insertTask(
                TaskEntity(
                    title = cleanTitle,
                    notes = cleanNotes,
                    priority = draft.priority.level,
                    scheduleBucket = resolvedBucket,
                    scheduledDateEpochDay = draft.scheduledDateEpochDay,
                    scheduledTimeMinutes = draft.scheduledTimeMinutes,
                    endDateEpochDay = draft.endDateEpochDay,
                    endTimeMinutes = draft.endTimeMinutes,
                    deadlineEpochDay = draft.deadlineEpochDay,
                    deadlineTimeMinutes = draft.deadlineTimeMinutes,
                    areaId = draft.areaId,
                    projectId = draft.projectId,
                    headingId = draft.headingId,
                    recurrenceMode = draft.recurrenceRule.mode,
                    recurrenceFrequency = draft.recurrenceRule.frequency,
                    recurrenceInterval = draft.recurrenceRule.interval,
                    recurrenceDaysOfWeekBitmask = draft.recurrenceRule.toDaysBitmask(),
                    recurrenceDayOfMonth = draft.recurrenceRule.dayOfMonth,
                    recurrenceEndEpochDay = draft.recurrenceRule.endDateEpochDay,
                    createdAt = now,
                    updatedAt = now
                )
            )

            val cleanSubtasks = draft.subtasks.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanSubtasks.isNotEmpty()) {
                subtaskDao.insertSubtasks(
                    cleanSubtasks.mapIndexed { index, subTitle ->
                        SubtaskEntity(
                            taskId = taskId,
                            title = subTitle,
                            isCompleted = false,
                            sortOrder = index,
                            createdAt = now
                        )
                    }
                )
            }

            val insertedReminders = draft.reminders.map { rem ->
                val reminder = Reminder(
                    taskId = taskId,
                    triggerAtMillis = rem.triggerAtMillis,
                    offsetMinutesBefore = rem.offsetMinutesBefore,
                    createdAt = now
                )
                val remId = reminderDao.insertReminder(reminder.toEntity())
                reminder.copy(id = remId)
            }

            if (draft.attachments.isNotEmpty()) {
                attachmentDao.insertAttachments(
                    draft.attachments.map { att ->
                        Attachment(
                            taskId = taskId,
                            type = att.type,
                            uri = att.uri.trim(),
                            displayName = att.displayName.ifBlank { att.uri.trim() },
                            mimeType = att.mimeType,
                            sizeBytes = att.sizeBytes,
                            createdAt = now
                        ).toEntity()
                    }
                )
            }

            if (draft.tagNames.isNotEmpty()) {
                attachTagNamesInternal(taskId = taskId, rawTagNames = draft.tagNames, nowMillis = now)
            }

            CreatedTaskResult(
                taskId = taskId,
                title = cleanTitle,
                notes = cleanNotes,
                createdReminders = insertedReminders
            )
        }

    // --- Tags ---

    fun getTags(): Flow<List<Tag>> =
        tagDao.getAllTags().map { list -> list.map { it.toDomain() } }

    suspend fun getOrCreateTag(rawName: String): Tag? {
        val normalized = Tag.normalizeName(rawName)
        if (normalized.isEmpty()) return null
        val existing = tagDao.findByNameIgnoreCase(normalized)
        if (existing != null) return existing.toDomain()
        val now = System.currentTimeMillis()
        val insertedId = tagDao.insertTag(TagEntity(name = normalized, createdAt = now))
        return if (insertedId > 0L) {
            Tag(id = insertedId, name = normalized, createdAt = now)
        } else {
            tagDao.findByNameIgnoreCase(normalized)?.toDomain()
        }
    }

    suspend fun addTagToTask(taskId: Long, rawName: String) {
        val tag = getOrCreateTag(rawName) ?: return
        tagDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId = taskId, tagId = tag.id))
    }

    suspend fun removeTagFromTask(taskId: Long, tagId: Long) {
        tagDao.deleteTaskTagCrossRef(taskId = taskId, tagId = tagId)
    }

    suspend fun deleteTag(tag: Tag) {
        tagDao.deleteTag(tag.toEntity())
    }

    private suspend fun attachTagNamesInternal(taskId: Long, rawTagNames: List<String>, nowMillis: Long) {
        val uniqueNormalized = rawTagNames.mapNotNull { Tag.normalizeName(it).takeIf(String::isNotEmpty) }.distinct()
        uniqueNormalized.forEach { name ->
            val existing = tagDao.findByNameIgnoreCase(name)
            val tagId = if (existing != null) {
                existing.id
            } else {
                val id = tagDao.insertTag(TagEntity(name = name, createdAt = nowMillis))
                if (id > 0L) id else tagDao.findByNameIgnoreCase(name)?.id ?: -1L
            }
            if (tagId > 0L) {
                tagDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId = taskId, tagId = tagId))
            }
        }
    }

    suspend fun toggleComplete(task: Task, completionDate: LocalDate = LocalDate.now()) {
        transactionRunner.runInTransaction {
            val now = System.currentTimeMillis()
            val completing = !task.isCompleted
            val nextStatus = if (completing) TaskStatus.COMPLETED else TaskStatus.OPEN
            val completedAt = if (completing) now else null

            taskDao.updateTask(
                task.toEntity(
                    status = nextStatus,
                    completedAt = completedAt,
                    updatedAt = now
                )
            )

            if (completing && task.recurrenceRule.isRecurring) {
                scheduleNextRecurrence(task = task, completionDate = completionDate, nowMillis = now)
            }
        }
    }

    private suspend fun scheduleNextRecurrence(
        task: Task,
        completionDate: LocalDate,
        nowMillis: Long
    ) {
        val currentScheduled = task.scheduledDateEpochDay?.let { LocalDate.ofEpochDay(it) }
        val nextDate = RecurrenceCalculator.nextOccurrenceDate(
            rule = task.recurrenceRule,
            scheduledDate = currentScheduled,
            completionDate = completionDate
        ) ?: return

        val nextEpochDay = nextDate.toEpochDay()
        val templateId = task.parentTemplateId ?: task.id
        if (taskDao.hasExistingRecurrenceSuccessor(
                templateId = templateId,
                nextEpochDay = nextEpochDay,
                excludeTaskId = task.id
            )
        ) {
            return
        }

        val todayEpochDay = completionDate.toEpochDay()
        val nextBucket = if (nextEpochDay <= todayEpochDay) {
            ScheduleBucket.TODAY
        } else {
            ScheduleBucket.SCHEDULED
        }
        val nextEndDateEpochDay = if (task.endDateEpochDay != null && task.scheduledDateEpochDay != null) {
            val spanDays = task.endDateEpochDay - task.scheduledDateEpochDay
            nextEpochDay + spanDays
        } else {
            null
        }
        val nextDeadlineEpochDay = if (task.deadlineEpochDay != null && task.scheduledDateEpochDay != null) {
            val deltaDays = task.deadlineEpochDay - task.scheduledDateEpochDay
            nextEpochDay + deltaDays
        } else {
            null
        }

        val nextTaskId = taskDao.insertTask(
            task.copy(
                id = 0,
                status = TaskStatus.OPEN,
                scheduleBucket = nextBucket,
                scheduledDateEpochDay = nextEpochDay,
                endDateEpochDay = nextEndDateEpochDay,
                endTimeMinutes = if (nextEndDateEpochDay != null || task.endTimeMinutes != null) task.endTimeMinutes else null,
                deadlineEpochDay = nextDeadlineEpochDay,
                deadlineTimeMinutes = if (nextDeadlineEpochDay != null) task.deadlineTimeMinutes else null,
                parentTemplateId = templateId,
                completedAt = null,
                createdAt = nowMillis,
                updatedAt = nowMillis
            ).toEntity()
        )

        val sourceSubtasks = subtaskDao.getSubtasksForTaskOnce(task.id)
        if (sourceSubtasks.isNotEmpty()) {
            subtaskDao.insertSubtasks(
                sourceSubtasks.map { subtask ->
                    SubtaskEntity(
                        taskId = nextTaskId,
                        title = subtask.title,
                        isCompleted = false,
                        sortOrder = subtask.sortOrder,
                        completedAt = null,
                        createdAt = nowMillis
                    )
                }
            )
        }
    }

    suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task.toEntity())
    }

    suspend fun softDeleteTask(task: Task, deletedAtMillis: Long = System.currentTimeMillis()) {
        taskDao.softDeleteTask(
            taskId = task.id,
            deletedAt = deletedAtMillis,
            updatedAt = deletedAtMillis
        )
    }

    suspend fun softDeleteTasks(taskIds: List<Long>, deletedAtMillis: Long = System.currentTimeMillis()) {
        if (taskIds.isEmpty()) return
        taskDao.softDeleteTasks(
            taskIds = taskIds,
            deletedAt = deletedAtMillis,
            updatedAt = deletedAtMillis
        )
    }

    suspend fun restoreTask(task: Task): Long = transactionRunner.runInTransaction {
        val existing = taskDao.getTaskById(task.id)
        if (existing != null) {
            taskDao.restoreSoftDeletedTask(taskId = task.id, updatedAt = System.currentTimeMillis())
            return@runInTransaction task.id
        }

        val validAreaId = task.areaId?.takeIf { areaDao.getAreaById(it) != null }
        val validProjectId = task.projectId?.takeIf { projectDao.getProjectById(it) != null }
        val validHeadingId = if (validProjectId != null) {
            task.headingId?.takeIf { projectDao.getHeadingById(it) != null }
        } else {
            null
        }
        val validParentTemplateId = task.parentTemplateId?.takeIf { taskDao.getTaskById(it) != null }

        val restoredId = taskDao.insertTask(
            task.copy(
                areaId = validAreaId,
                projectId = validProjectId,
                headingId = validHeadingId,
                parentTemplateId = validParentTemplateId,
                deletedAt = null
            ).toEntity()
        )

        if (task.subtasks.isNotEmpty()) {
            subtaskDao.insertSubtasks(task.subtasks.map { it.copy(taskId = restoredId).toEntity() })
        }
        if (task.reminders.isNotEmpty()) {
            reminderDao.insertReminders(task.reminders.map { it.copy(taskId = restoredId).toEntity() })
        }
        if (task.attachments.isNotEmpty()) {
            attachmentDao.insertAttachments(task.attachments.map { it.copy(taskId = restoredId).toEntity() })
        }
        if (task.timeSessions.isNotEmpty()) {
            timeSessionDao.insertSessions(task.timeSessions.map { it.copy(taskId = restoredId).toEntity() })
        }
        restoredId
    }

    suspend fun restoreTasks(taskIds: List<Long>) {
        if (taskIds.isEmpty()) return
        taskDao.restoreSoftDeletedTasks(taskIds = taskIds, updatedAt = System.currentTimeMillis())
    }

    suspend fun permanentlyDeleteTask(task: Task) {
        taskDao.permanentlyDeleteTaskById(task.id)
    }

    suspend fun emptyTrash() {
        taskDao.emptyTrash()
    }

    suspend fun purgeExpiredTrash(cutoffMillis: Long) {
        taskDao.purgeExpiredTrash(cutoffMillis)
    }

    suspend fun bulkMoveToToday(tasks: List<Task>, todayEpochDay: Long) = transactionRunner.runInTransaction {
        val now = System.currentTimeMillis()
        tasks.forEach { task ->
            taskDao.updateTask(
                task.copy(
                    scheduleBucket = ScheduleBucket.TODAY,
                    scheduledDateEpochDay = todayEpochDay,
                    updatedAt = now
                ).toEntity()
            )
        }
    }

    suspend fun bulkAssignAreaProject(
        tasks: List<Task>,
        areaId: Long?,
        projectId: Long?
    ) = transactionRunner.runInTransaction {
        val now = System.currentTimeMillis()
        val resolvedAreaId = if (projectId != null) {
            areaId ?: projectDao.getProjectById(projectId)?.areaId
        } else {
            areaId
        }
        tasks.forEach { task ->
            val projectChanged = task.projectId != projectId
            val nextBucket = when {
                (resolvedAreaId != null || projectId != null) && task.scheduleBucket == ScheduleBucket.INBOX ->
                    ScheduleBucket.ANYTIME
                resolvedAreaId == null && projectId == null && task.scheduleBucket == ScheduleBucket.ANYTIME ->
                    ScheduleBucket.INBOX
                else -> task.scheduleBucket
            }
            taskDao.updateTask(
                task.copy(
                    areaId = resolvedAreaId,
                    projectId = projectId,
                    headingId = if (projectChanged) null else task.headingId,
                    scheduleBucket = nextBucket,
                    updatedAt = now
                ).toEntity()
            )
        }
    }

    suspend fun bulkSetPriority(tasks: List<Task>, priority: Priority) = transactionRunner.runInTransaction {
        val now = System.currentTimeMillis()
        tasks.forEach { task ->
            if (task.priority != priority) {
                taskDao.updateTask(
                    task.copy(
                        priority = priority,
                        updatedAt = now
                    ).toEntity()
                )
            }
        }
    }

    suspend fun updateTask(task: Task) {
        taskDao.updateTask(task.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    // --- Areas & Projects ---

    fun getAreas(): Flow<List<Area>> =
        areaDao.getAllAreas().map { list -> list.map { it.toDomain() } }

    suspend fun addArea(area: Area): Long = areaDao.insertArea(area.toEntity())

    suspend fun updateArea(area: Area) =
        areaDao.updateArea(area.copy(updatedAt = System.currentTimeMillis()).toEntity())

    suspend fun deleteArea(area: Area) = areaDao.deleteArea(area.toEntity())

    fun getProjects(): Flow<List<Project>> =
        projectDao.getAllProjects().map { list -> list.map { it.toDomain() } }

    fun getProjectsByArea(areaId: Long): Flow<List<Project>> =
        projectDao.getProjectsByArea(areaId).map { list -> list.map { it.toDomain() } }

    suspend fun addProject(project: Project): Long = projectDao.insertProject(project.toEntity())

    suspend fun updateProject(project: Project) =
        projectDao.updateProject(project.copy(updatedAt = System.currentTimeMillis()).toEntity())

    suspend fun deleteProject(project: Project) = projectDao.deleteProject(project.toEntity())

    fun getHeadingsForProject(projectId: Long): Flow<List<ProjectHeading>> =
        projectDao.getHeadingsForProject(projectId).map { list -> list.map { it.toDomain() } }

    suspend fun addHeading(heading: ProjectHeading): Long =
        projectDao.insertHeading(heading.toEntity())

    suspend fun deleteHeading(heading: ProjectHeading) =
        projectDao.deleteHeading(heading.toEntity())

    // --- Subtasks ---

    fun getSubtasksForTask(taskId: Long): Flow<List<Subtask>> =
        subtaskDao.getSubtasksForTask(taskId).map { list -> list.map { it.toDomain() } }

    suspend fun addSubtask(taskId: Long, title: String, sortOrder: Int = 0): Long =
        subtaskDao.insertSubtask(
            SubtaskEntity(taskId = taskId, title = title, sortOrder = sortOrder)
        )

    suspend fun toggleSubtask(subtask: Subtask) {
        val nextCompleted = !subtask.isCompleted
        subtaskDao.setSubtaskCompleted(
            subtaskId = subtask.id,
            isCompleted = nextCompleted,
            completedAt = if (nextCompleted) System.currentTimeMillis() else null
        )
    }

    suspend fun deleteSubtask(subtask: Subtask) = subtaskDao.deleteSubtask(subtask.toEntity())

    suspend fun reorderTasks(orderedTasks: List<Task>) = transactionRunner.runInTransaction {
        val now = System.currentTimeMillis()
        orderedTasks.forEachIndexed { idx, task ->
            val targetOrder = (idx + 1) * 10
            if (task.sortOrder != targetOrder) {
                taskDao.updateTask(task.copy(sortOrder = targetOrder, updatedAt = now).toEntity())
            }
        }
    }

    suspend fun reorderSubtasks(orderedSubtasks: List<Subtask>) = transactionRunner.runInTransaction {
        orderedSubtasks.forEachIndexed { idx, subtask ->
            val targetOrder = (idx + 1) * 10
            if (subtask.sortOrder != targetOrder) {
                subtaskDao.updateSubtask(subtask.copy(sortOrder = targetOrder).toEntity())
            }
        }
    }

    suspend fun reorderProjects(orderedProjects: List<Project>) = transactionRunner.runInTransaction {
        val now = System.currentTimeMillis()
        orderedProjects.forEachIndexed { idx, project ->
            val targetOrder = (idx + 1) * 10
            if (project.sortOrder != targetOrder) {
                projectDao.updateProject(project.copy(sortOrder = targetOrder, updatedAt = now).toEntity())
            }
        }
    }

    suspend fun moveProjectToArea(project: Project, targetAreaId: Long?, targetSortOrder: Int? = null) {
        val now = System.currentTimeMillis()
        projectDao.updateProject(
            project.copy(
                areaId = targetAreaId,
                sortOrder = targetSortOrder ?: project.sortOrder,
                updatedAt = now
            ).toEntity()
        )
    }

    // --- Reminders ---

    fun getRemindersForTask(taskId: Long): Flow<List<Reminder>> =
        reminderDao.getRemindersForTask(taskId).map { list -> list.map { it.toDomain() } }

    suspend fun getReminderById(reminderId: Long): Reminder? =
        reminderDao.getReminderById(reminderId)?.toDomain()

    suspend fun markReminderTriggered(reminderId: Long) =
        reminderDao.markTriggered(reminderId)

    suspend fun snoozeReminder(reminderId: Long, newTriggerAtMillis: Long): Reminder? {
        val existing = reminderDao.getReminderById(reminderId) ?: return null
        val updated = existing.copy(
            triggerAtMillis = newTriggerAtMillis,
            isEnabled = true,
            isTriggered = false
        )
        reminderDao.updateReminder(updated)
        return updated.toDomain()
    }

    suspend fun getActiveFutureRemindersWithTasks(nowMillis: Long): List<Pair<Reminder, Task>> {
        val activeReminders = reminderDao.getActiveFutureReminders(nowMillis)
        return activeReminders.mapNotNull { entity ->
            val task = taskDao.getTaskById(entity.taskId)?.toDomain() ?: return@mapNotNull null
            if (task.status != TaskStatus.OPEN || task.isDeleted) return@mapNotNull null
            entity.toDomain() to task
        }
    }

    suspend fun addReminder(reminder: Reminder): Long =
        reminderDao.insertReminder(reminder.toEntity())

    suspend fun deleteReminder(reminder: Reminder) = reminderDao.deleteReminder(reminder.toEntity())

    // --- Attachments ---

    fun getAttachmentsForTask(taskId: Long): Flow<List<Attachment>> =
        attachmentDao.getAttachmentsForTask(taskId).map { list -> list.map { it.toDomain() } }

    suspend fun addAttachment(attachment: Attachment): Long =
        attachmentDao.insertAttachment(attachment.toEntity())

    suspend fun deleteAttachment(attachment: Attachment) =
        attachmentDao.deleteAttachment(attachment.toEntity())

    // --- Time Tracking (Pomodoro & Stopwatch) ---

    fun getSessionsForTask(taskId: Long): Flow<List<TimeSession>> =
        timeSessionDao.getSessionsForTask(taskId).map { list -> list.map { it.toDomain() } }

    fun getActiveTimeSession(): Flow<TimeSession?> =
        timeSessionDao.getActiveSession().map { it?.toDomain() }

    suspend fun getActiveTimeSessionOnce(): TimeSession? =
        timeSessionDao.getActiveSessionOnce()?.toDomain()

    fun getTotalTrackedSecondsForTask(taskId: Long): Flow<Int> =
        timeSessionDao.getTotalTrackedSecondsForTask(taskId)

    suspend fun startTimeSession(
        taskId: Long?,
        mode: TimeTrackingMode,
        phase: PomodoroPhase = if (mode == TimeTrackingMode.POMODORO) PomodoroPhase.FOCUS else PomodoroPhase.FREE_TRACK,
        targetDurationSeconds: Int? = if (mode == TimeTrackingMode.POMODORO) 25 * 60 else null,
        startedAtMillis: Long = System.currentTimeMillis()
    ): Long = timeSessionDao.insertSession(
        TimeSession(
            taskId = taskId,
            mode = mode,
            phase = phase,
            status = TimeSessionStatus.RUNNING,
            startedAtMillis = startedAtMillis,
            targetDurationSeconds = targetDurationSeconds,
            elapsedSeconds = 0,
            createdAt = startedAtMillis
        ).toEntity()
    )

    fun getSessionsInRange(startMillis: Long, endMillis: Long): Flow<List<TimeSession>> =
        timeSessionDao.getSessionsInRange(startMillis, endMillis).map { list -> list.map { it.toDomain() } }

    suspend fun updateTimeSession(session: TimeSession) =
        timeSessionDao.updateSession(session.toEntity())

    private fun resolveScheduleBucket(
        scheduledEpochDay: Long?,
        areaId: Long?,
        projectId: Long?
    ): ScheduleBucket {
        if (scheduledEpochDay != null) {
            val today = LocalDate.now().toEpochDay()
            return if (scheduledEpochDay <= today) ScheduleBucket.TODAY else ScheduleBucket.SCHEDULED
        }
        return if (areaId != null || projectId != null) {
            ScheduleBucket.ANYTIME
        } else {
            ScheduleBucket.INBOX
        }
    }

    companion object {
        val TASK_COMPARATOR: Comparator<Task> = compareBy<Task> { it.isCompleted }
            .thenBy { if (it.sortOrder > 0) 0 else 1 }
            .thenBy { if (it.sortOrder > 0) it.sortOrder else 0 }
            .thenByDescending { it.priority.level }
            .thenByDescending { it.createdAt }
    }
}
