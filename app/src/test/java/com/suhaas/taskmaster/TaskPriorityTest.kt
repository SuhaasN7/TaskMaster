package com.suhaas.taskmaster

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
    subtaskDao: FakeSubtaskDao = FakeSubtaskDao()
) = TaskRepository(
    taskDao = taskDao,
    areaDao = FakeAreaDao(),
    projectDao = FakeProjectDao(),
    subtaskDao = subtaskDao,
    reminderDao = FakeReminderDao(),
    attachmentDao = FakeAttachmentDao(),
    timeSessionDao = FakeTimeSessionDao()
)

internal class FakeTaskDao(initial: List<TaskEntity> = emptyList()) : TaskDao {
    private val tasks = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun getAllTasks(): Flow<List<TaskEntity>> = tasks

    override fun getAllTaskDetails(): Flow<List<TaskDetails>> =
        tasks.map { list -> list.map { TaskDetails(task = it) } }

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

private class FakeAreaDao : AreaDao {
    override fun getAllAreas(): Flow<List<AreaEntity>> = flowOf(emptyList())
    override fun getAllAreasWithDetails(): Flow<List<AreaWithDetails>> = flowOf(emptyList())
    override fun getAreaWithDetails(areaId: Long): Flow<AreaWithDetails?> = flowOf(null)
    override suspend fun getAreaById(areaId: Long): AreaEntity? = null
    override suspend fun insertArea(area: AreaEntity): Long = 1L
    override suspend fun updateArea(area: AreaEntity) {}
    override suspend fun deleteArea(area: AreaEntity) {}
}

private class FakeProjectDao : ProjectDao {
    override fun getAllProjects(): Flow<List<ProjectEntity>> = flowOf(emptyList())
    override fun getProjectsByArea(areaId: Long): Flow<List<ProjectEntity>> = flowOf(emptyList())
    override fun getAllProjectsWithDetails(): Flow<List<ProjectWithDetails>> = flowOf(emptyList())
    override fun getProjectWithDetails(projectId: Long): Flow<ProjectWithDetails?> = flowOf(null)
    override suspend fun getProjectById(projectId: Long): ProjectEntity? = null
    override suspend fun insertProject(project: ProjectEntity): Long = 1L
    override suspend fun updateProject(project: ProjectEntity) {}
    override suspend fun deleteProject(project: ProjectEntity) {}
    override fun getHeadingsForProject(projectId: Long): Flow<List<ProjectHeadingEntity>> = flowOf(emptyList())
    override suspend fun insertHeading(heading: ProjectHeadingEntity): Long = 1L
    override suspend fun updateHeading(heading: ProjectHeadingEntity) {}
    override suspend fun deleteHeading(heading: ProjectHeadingEntity) {}
}

private class FakeReminderDao : ReminderDao {
    override fun getRemindersForTask(taskId: Long): Flow<List<ReminderEntity>> = flowOf(emptyList())
    override suspend fun getDueReminders(nowMillis: Long): List<ReminderEntity> = emptyList()
    override fun getUpcomingReminders(): Flow<List<ReminderEntity>> = flowOf(emptyList())
    override suspend fun insertReminder(reminder: ReminderEntity): Long = 1L
    override suspend fun updateReminder(reminder: ReminderEntity) {}
    override suspend fun markTriggered(reminderId: Long) {}
    override suspend fun deleteReminder(reminder: ReminderEntity) {}
}

private class FakeAttachmentDao : AttachmentDao {
    override fun getAttachmentsForTask(taskId: Long): Flow<List<AttachmentEntity>> = flowOf(emptyList())
    override suspend fun insertAttachment(attachment: AttachmentEntity): Long = 1L
    override suspend fun updateAttachment(attachment: AttachmentEntity) {}
    override suspend fun deleteAttachment(attachment: AttachmentEntity) {}
}

private class FakeTimeSessionDao : TimeSessionDao {
    override fun getSessionsForTask(taskId: Long): Flow<List<TimeSessionEntity>> = flowOf(emptyList())
    override fun getActiveSession(): Flow<TimeSessionEntity?> = flowOf(null)
    override fun getTotalTrackedSecondsForTask(taskId: Long): Flow<Int> = flowOf(0)
    override fun getSessionsInRange(startMillis: Long, endMillis: Long): Flow<List<TimeSessionEntity>> = flowOf(emptyList())
    override suspend fun insertSession(session: TimeSessionEntity): Long = 1L
    override suspend fun updateSession(session: TimeSessionEntity) {}
    override suspend fun deleteSession(session: TimeSessionEntity) {}
}
