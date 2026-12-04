package com.suhaas.taskmaster

import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.Priority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
                TaskEntity(id = 1, title = "Done high", isCompleted = true, priority = Priority.HIGH.level, createdAt = 500),
                TaskEntity(id = 2, title = "None older", isCompleted = false, priority = Priority.NONE.level, createdAt = 100),
                TaskEntity(id = 3, title = "Low", isCompleted = false, priority = Priority.LOW.level, createdAt = 200),
                TaskEntity(id = 4, title = "High newer", isCompleted = false, priority = Priority.HIGH.level, createdAt = 400),
                TaskEntity(id = 5, title = "High older", isCompleted = false, priority = Priority.HIGH.level, createdAt = 300),
                TaskEntity(id = 6, title = "Medium", isCompleted = false, priority = Priority.MEDIUM.level, createdAt = 250)
            )
        )
        val repository = TaskRepository(dao)

        val result = repository.getTasks().first()

        assertEquals(
            listOf("High newer", "High older", "Medium", "Low", "None older", "Done high"),
            result.map { it.title }
        )
    }

    @Test
    fun addAndUpdateTask_persistsPriority() = runBlocking {
        val dao = FakeTaskDao()
        val repository = TaskRepository(dao)

        repository.addTask(title = "Ship feature", priority = Priority.HIGH)
        val inserted = repository.getTasks().first().single()
        assertEquals(Priority.HIGH, inserted.priority)

        repository.updateTask(inserted.copy(priority = Priority.LOW))
        val updated = repository.getTasks().first().single()
        assertEquals(Priority.LOW, updated.priority)
    }

    private class FakeTaskDao(initial: List<TaskEntity> = emptyList()) : TaskDao {
        private val tasks = MutableStateFlow(initial)
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun getAllTasks(): Flow<List<TaskEntity>> = tasks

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
}
