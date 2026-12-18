package com.suhaas.taskmaster

import com.suhaas.taskmaster.data.local.DatabaseTransactionRunner
import com.suhaas.taskmaster.data.local.dao.AreaDao
import com.suhaas.taskmaster.data.local.dao.AttachmentDao
import com.suhaas.taskmaster.data.local.dao.ProjectDao
import com.suhaas.taskmaster.data.local.dao.ReminderDao
import com.suhaas.taskmaster.data.local.dao.SubtaskDao
import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.dao.TimeSessionDao
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.AttachmentEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.data.local.entity.ProjectHeadingEntity
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.SubtaskEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.entity.TimeSessionEntity
import com.suhaas.taskmaster.data.local.relation.AreaWithDetails
import com.suhaas.taskmaster.data.local.relation.ProjectWithDetails
import com.suhaas.taskmaster.data.local.relation.TaskDetails
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskPriorityTest {

    @Test
    fun priorityFromLevel_mapsAllKnownValuesAndFallsBackToNone() {
        assertEquals(Priority.NONE, Priority.fromLevel(0))
        assertEquals(Priority.LOW, Priority.fromLevel(1))
        assertEquals(Priority.MEDIUM, Priority.fromLevel(2))
        assertEquals(Priority.HIGH, Priority.fromLevel(3))
        assertEquals(Priority.NONE, Priority.fromLevel(-1))
        assertEquals(Priority.NONE, Priority.fromLevel(99))
    }

    @Test
    fun getTasks_sortsByCompletionThenPriorityDescendingThenCreatedAtDescending() = runBlocking {
        val dao = FakeTaskDao(
            listOf(
                TaskEntity(id = 1, title = "Done high", status = TaskStatus.COMPLETED, priority = Priority.HIGH.level, createdAt = 500),
                TaskEntity(id = 2, title = "None older", status = TaskStatus.OPEN, priority = Priority.NONE.level, createdAt = 100),
                TaskEntity(id = 3, title = "Low", status = TaskStatus.OPEN, priority = Priority.LOW.level, createdAt = 200),
                TaskEntity(id = 4, title = "High newer", status = TaskStatus.OPEN, priority = Priority.HIGH.level, createdAt = 400),
                TaskEntity(id = 5, title = "High older", status = TaskStatus.OPEN, priority = Priority.HIGH.level, createdAt = 300),
                TaskEntity(id = 6, title = "Medium", status = TaskStatus.OPEN, priority = Priority.MEDIUM.level, createdAt = 250)
            )
        )
        val repository = createTestRepository(taskDao = dao)

        val result = repository.getTasks().first()

        assertEquals(
            listOf("High newer", "High older", "Medium", "Low", "None older", "Done high"),
            result.map { it.title }
        )
    }

    @Test
    fun addAndUpdateTask_persistsPriority() = runBlocking {
        val dao = FakeTaskDao()
        val repository = createTestRepository(taskDao = dao)

        repository.addTask(title = "Ship feature", priority = Priority.HIGH)
        val inserted = repository.getTasks().first().single()
        assertEquals(Priority.HIGH, inserted.priority)

        repository.updateTask(inserted.copy(priority = Priority.LOW))
        val updated = repository.getTasks().first().single()
        assertEquals(Priority.LOW, updated.priority)
    }
}

internal fun createTestRepository(
    taskDao: FakeTaskDao = FakeTaskDao(),
    areaDao: FakeAreaDao = FakeAreaDao(),
    projectDao: FakeProjectDao = FakeProjectDao(),
    subtaskDao: FakeSubtaskDao = FakeSubtaskDao(),
    reminderDao: FakeReminderDao = FakeReminderDao(),
    attachmentDao: FakeAttachmentDao = FakeAttachmentDao(),
    timeSessionDao: FakeTimeSessionDao = FakeTimeSessionDao(),
    transactionRunner: DatabaseTransactionRunner = DatabaseTransactionRunner.NoOp
) = TaskRepository(
    taskDao = taskDao,
    areaDao = areaDao,
    projectDao = projectDao,
    subtaskDao = subtaskDao,
    reminderDao = reminderDao,
    attachmentDao = attachmentDao,
    timeSessionDao = timeSessionDao,
    transactionRunner = transactionRunner
)

internal class FakeTaskDao(
    initial: List<TaskEntity> = emptyList(),
    private val reminderDao: FakeReminderDao? = null
) : TaskDao {
    private val tasks = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun getAllTasks(): Flow<List<TaskEntity>> =
        tasks.map { list -> list.filter { !it.isRecurringTemplate && it.deletedAt == null } }

    override fun getAllTaskDetails(): Flow<List<TaskDetails>> =
        if (reminderDao == null) {
            tasks.map { list ->
                list.filter { !it.isRecurringTemplate && it.deletedAt == null }
                    .map { TaskDetails(task = it) }
            }
        } else {
            combine(tasks, reminderDao.items) { taskList, reminderList ->
                taskList
                    .filter { !it.isRecurringTemplate && it.deletedAt == null }
                    .map { task ->
                        TaskDetails(
                            task = task,
                            reminders = reminderList.filter { it.taskId == task.id }
                        )
                    }
            }
        }

    override fun getDeletedTaskDetails(): Flow<List<TaskDetails>> =
        if (reminderDao == null) {
            tasks.map { list ->
                list.filter { !it.isRecurringTemplate && it.deletedAt != null }
                    .sortedByDescending { it.deletedAt }
                    .map { TaskDetails(task = it) }
            }
        } else {
            combine(tasks, reminderDao.items) { taskList, reminderList ->
                taskList
                    .filter { !it.isRecurringTemplate && it.deletedAt != null }
                    .sortedByDescending { it.deletedAt }
                    .map { task ->
                        TaskDetails(
                            task = task,
                            reminders = reminderList.filter { it.taskId == task.id }
                        )
                    }
            }
        }

    override fun getTaskDetailsById(taskId: Long): Flow<TaskDetails?> =
        tasks.map { list -> list.find { it.id == taskId }?.let { TaskDetails(task = it) } }

    override fun getInboxTaskDetails(): Flow<List<TaskDetails>> = getAllTaskDetails()
    override fun getTodayTaskDetails(todayEpochDay: Long): Flow<List<TaskDetails>> = getAllTaskDetails()
    override fun getUpcomingTaskDetails(todayEpochDay: Long): Flow<List<TaskDetails>> = getAllTaskDetails()
    override fun getAnytimeTaskDetails(): Flow<List<TaskDetails>> = getAllTaskDetails()
    override fun getSomedayTaskDetails(): Flow<List<TaskDetails>> = getAllTaskDetails()
    override fun getLogbookTaskDetails(): Flow<List<TaskDetails>> = getAllTaskDetails()
    override fun getTaskDetailsByProject(projectId: Long): Flow<List<TaskDetails>> = getAllTaskDetails()
    override fun getDirectAreaTaskDetails(areaId: Long): Flow<List<TaskDetails>> = getAllTaskDetails()

    override suspend fun getTaskById(taskId: Long): TaskEntity? =
        tasks.value.find { it.id == taskId }

    override suspend fun hasExistingRecurrenceSuccessor(
        templateId: Long,
        nextEpochDay: Long,
        excludeTaskId: Long
    ): Boolean = tasks.value.any { candidate ->
        !candidate.isRecurringTemplate &&
            candidate.deletedAt == null &&
            candidate.id != excludeTaskId &&
            (candidate.parentTemplateId == templateId || candidate.id == templateId) &&
            (candidate.status == TaskStatus.OPEN || candidate.scheduledDateEpochDay == nextEpochDay)
    }

    override suspend fun insertTask(task: TaskEntity): Long {
        val assigned = if (task.id == 0L) task.copy(id = nextId++) else task
        tasks.value = tasks.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }

    override suspend fun updateTask(task: TaskEntity) {
        tasks.value = tasks.value.map { if (it.id == task.id) task else it }
    }

    override suspend fun deleteTask(task: TaskEntity) {
        tasks.value = tasks.value.filterNot { it.id == task.id }
    }

    override suspend fun softDeleteTask(taskId: Long, deletedAt: Long, updatedAt: Long) {
        tasks.value = tasks.value.map {
            if (it.id == taskId) it.copy(deletedAt = deletedAt, updatedAt = updatedAt) else it
        }
    }

    override suspend fun softDeleteTasks(taskIds: List<Long>, deletedAt: Long, updatedAt: Long) {
        val idSet = taskIds.toSet()
        tasks.value = tasks.value.map {
            if (it.id in idSet) it.copy(deletedAt = deletedAt, updatedAt = updatedAt) else it
        }
    }

    override suspend fun restoreSoftDeletedTask(taskId: Long, updatedAt: Long) {
        tasks.value = tasks.value.map {
            if (it.id == taskId) it.copy(deletedAt = null, updatedAt = updatedAt) else it
        }
    }

    override suspend fun restoreSoftDeletedTasks(taskIds: List<Long>, updatedAt: Long) {
        val idSet = taskIds.toSet()
        tasks.value = tasks.value.map {
            if (it.id in idSet) it.copy(deletedAt = null, updatedAt = updatedAt) else it
        }
    }

    override suspend fun permanentlyDeleteTaskById(taskId: Long) {
        tasks.value = tasks.value.filterNot { it.id == taskId }
    }

    override suspend fun emptyTrash() {
        tasks.value = tasks.value.filter { it.deletedAt == null }
    }

    override suspend fun purgeExpiredTrash(cutoffMillis: Long) {
        tasks.value = tasks.value.filter { it.deletedAt == null || it.deletedAt > cutoffMillis }
    }
}

internal class FakeSubtaskDao : SubtaskDao {
    private val items = MutableStateFlow<List<SubtaskEntity>>(emptyList())
    private var nextId = 1L

    override fun getSubtasksForTask(taskId: Long): Flow<List<SubtaskEntity>> =
        items.map { list -> list.filter { it.taskId == taskId } }

    override suspend fun getSubtasksForTaskOnce(taskId: Long): List<SubtaskEntity> =
        items.value.filter { it.taskId == taskId }

    override suspend fun insertSubtask(subtask: SubtaskEntity): Long {
        val assigned = if (subtask.id == 0L) subtask.copy(id = nextId++) else subtask
        items.value = items.value + assigned
        return assigned.id
    }

    override suspend fun insertSubtasks(subtasks: List<SubtaskEntity>) {
        subtasks.forEach { insertSubtask(it) }
    }

    override suspend fun updateSubtask(subtask: SubtaskEntity) {
        items.value = items.value.map { if (it.id == subtask.id) subtask else it }
    }

    override suspend fun setSubtaskCompleted(subtaskId: Long, isCompleted: Boolean, completedAt: Long?) {
        items.value = items.value.map {
            if (it.id == subtaskId) it.copy(isCompleted = isCompleted, completedAt = completedAt) else it
        }
    }

    override suspend fun deleteSubtask(subtask: SubtaskEntity) {
        items.value = items.value.filterNot { it.id == subtask.id }
    }
}

internal class FakeAreaDao(initial: List<AreaEntity> = emptyList()) : AreaDao {
    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun getAllAreas(): Flow<List<AreaEntity>> = items
    override fun getAllAreasWithDetails(): Flow<List<AreaWithDetails>> = flowOf(emptyList())
    override fun getAreaWithDetails(areaId: Long): Flow<AreaWithDetails?> = flowOf(null)
    override suspend fun getAreaById(areaId: Long): AreaEntity? = items.value.find { it.id == areaId }
    override suspend fun insertArea(area: AreaEntity): Long {
        val assigned = if (area.id == 0L) area.copy(id = nextId++) else area
        items.value = items.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }
    override suspend fun updateArea(area: AreaEntity) {
        items.value = items.value.map { if (it.id == area.id) area else it }
    }
    override suspend fun deleteArea(area: AreaEntity) {
        items.value = items.value.filterNot { it.id == area.id }
    }
}

internal class FakeProjectDao(
    initialProjects: List<ProjectEntity> = emptyList(),
    initialHeadings: List<ProjectHeadingEntity> = emptyList()
) : ProjectDao {
    private val projects = MutableStateFlow(initialProjects)
    private val headings = MutableStateFlow(initialHeadings)
    private var nextProjectId = (initialProjects.maxOfOrNull { it.id } ?: 0L) + 1L
    private var nextHeadingId = (initialHeadings.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun getAllProjects(): Flow<List<ProjectEntity>> = projects
    override fun getProjectsByArea(areaId: Long): Flow<List<ProjectEntity>> =
        projects.map { list -> list.filter { it.areaId == areaId } }
    override fun getAllProjectsWithDetails(): Flow<List<ProjectWithDetails>> = flowOf(emptyList())
    override fun getProjectWithDetails(projectId: Long): Flow<ProjectWithDetails?> = flowOf(null)
    override suspend fun getProjectById(projectId: Long): ProjectEntity? =
        projects.value.find { it.id == projectId }
    override suspend fun insertProject(project: ProjectEntity): Long {
        val assigned = if (project.id == 0L) project.copy(id = nextProjectId++) else project
        projects.value = projects.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }
    override suspend fun updateProject(project: ProjectEntity) {
        projects.value = projects.value.map { if (it.id == project.id) project else it }
    }
    override suspend fun deleteProject(project: ProjectEntity) {
        projects.value = projects.value.filterNot { it.id == project.id }
    }
    override fun getHeadingsForProject(projectId: Long): Flow<List<ProjectHeadingEntity>> =
        headings.map { list -> list.filter { it.projectId == projectId } }
    override suspend fun getHeadingById(headingId: Long): ProjectHeadingEntity? =
        headings.value.find { it.id == headingId }
    override suspend fun insertHeading(heading: ProjectHeadingEntity): Long {
        val assigned = if (heading.id == 0L) heading.copy(id = nextHeadingId++) else heading
        headings.value = headings.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }
    override suspend fun updateHeading(heading: ProjectHeadingEntity) {
        headings.value = headings.value.map { if (it.id == heading.id) heading else it }
    }
    override suspend fun deleteHeading(heading: ProjectHeadingEntity) {
        headings.value = headings.value.filterNot { it.id == heading.id }
    }
}

internal class FakeReminderDao : ReminderDao {
    val items = MutableStateFlow<List<ReminderEntity>>(emptyList())
    private var nextId = 1L

    override fun getRemindersForTask(taskId: Long): Flow<List<ReminderEntity>> =
        items.map { list -> list.filter { it.taskId == taskId } }
    override suspend fun getReminderById(reminderId: Long): ReminderEntity? =
        items.value.find { it.id == reminderId }
    override suspend fun getActiveFutureReminders(nowMillis: Long): List<ReminderEntity> =
        items.value
            .filter { it.isEnabled && !it.isTriggered && it.triggerAtMillis > nowMillis }
            .sortedBy { it.triggerAtMillis }
    override suspend fun getDueReminders(nowMillis: Long): List<ReminderEntity> =
        items.value.filter { it.isEnabled && !it.isTriggered && it.triggerAtMillis <= nowMillis }
    override fun getUpcomingReminders(): Flow<List<ReminderEntity>> = items
    override suspend fun insertReminder(reminder: ReminderEntity): Long {
        val assigned = if (reminder.id == 0L) reminder.copy(id = nextId++) else reminder
        items.value = items.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }
    override suspend fun insertReminders(reminders: List<ReminderEntity>) {
        reminders.forEach { insertReminder(it) }
    }
    override suspend fun updateReminder(reminder: ReminderEntity) {
        items.value = items.value.map { if (it.id == reminder.id) reminder else it }
    }
    override suspend fun markTriggered(reminderId: Long) {
        items.value = items.value.map { if (it.id == reminderId) it.copy(isTriggered = true) else it }
    }
    override suspend fun deleteReminder(reminder: ReminderEntity) {
        items.value = items.value.filterNot { it.id == reminder.id }
    }
}

internal class FakeAttachmentDao : AttachmentDao {
    val items = MutableStateFlow<List<AttachmentEntity>>(emptyList())
    private var nextId = 1L

    override fun getAttachmentsForTask(taskId: Long): Flow<List<AttachmentEntity>> =
        items.map { list -> list.filter { it.taskId == taskId } }
    override suspend fun insertAttachment(attachment: AttachmentEntity): Long {
        val assigned = if (attachment.id == 0L) attachment.copy(id = nextId++) else attachment
        items.value = items.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }
    override suspend fun insertAttachments(attachments: List<AttachmentEntity>) {
        attachments.forEach { insertAttachment(it) }
    }
    override suspend fun updateAttachment(attachment: AttachmentEntity) {
        items.value = items.value.map { if (it.id == attachment.id) attachment else it }
    }
    override suspend fun deleteAttachment(attachment: AttachmentEntity) {
        items.value = items.value.filterNot { it.id == attachment.id }
    }
}

internal class FakeTimeSessionDao : TimeSessionDao {
    val items = MutableStateFlow<List<TimeSessionEntity>>(emptyList())
    private var nextId = 1L

    override fun getSessionsForTask(taskId: Long): Flow<List<TimeSessionEntity>> =
        items.map { list -> list.filter { it.taskId == taskId } }
    override fun getActiveSession(): Flow<TimeSessionEntity?> =
        items.map { list ->
            list.filter { it.status == TimeSessionStatus.RUNNING || it.status == TimeSessionStatus.PAUSED }
                .maxByOrNull { it.startedAtMillis }
        }
    override suspend fun getActiveSessionOnce(): TimeSessionEntity? =
        items.value
            .filter { it.status == TimeSessionStatus.RUNNING || it.status == TimeSessionStatus.PAUSED }
            .maxByOrNull { it.startedAtMillis }
    override fun getTotalTrackedSecondsForTask(taskId: Long): Flow<Int> = flowOf(0)
    override fun getSessionsInRange(startMillis: Long, endMillis: Long): Flow<List<TimeSessionEntity>> =
        items.map { list -> list.filter { it.startedAtMillis in startMillis..endMillis } }
    override suspend fun insertSession(session: TimeSessionEntity): Long {
        val assigned = if (session.id == 0L) session.copy(id = nextId++) else session
        items.value = items.value.filterNot { it.id == assigned.id } + assigned
        return assigned.id
    }
    override suspend fun insertSessions(sessions: List<TimeSessionEntity>) {
        sessions.forEach { insertSession(it) }
    }
    override suspend fun updateSession(session: TimeSessionEntity) {
        items.value = items.value.map { if (it.id == session.id) session else it }
    }
    override suspend fun deleteSession(session: TimeSessionEntity) {
        items.value = items.value.filterNot { it.id == session.id }
    }
}
