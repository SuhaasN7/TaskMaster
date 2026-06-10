package com.suhaas.taskmaster.data.repository

import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.domain.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val dao: TaskDao
) {
    fun getTasks(): Flow<List<Task>> =
        dao.getAllTasks().map { list ->
            list.map {
                Task(
                    id = it.id,
                    title = it.title,
                    notes = it.notes,
                    isCompleted = it.isCompleted,
                    dueDate = it.dueDate
                )
            }
        }

    suspend fun addTask(title: String, dueDate: Long? = null) {
        dao.insertTask(TaskEntity(title = title, dueDate = dueDate))
    }

    suspend fun toggleComplete(task: Task) {
        val entity = TaskEntity(
            id = task.id,
            title = task.title,
            notes = task.notes,
            isCompleted = !task.isCompleted,
            dueDate = task.dueDate,
            createdAt = System.currentTimeMillis()
        )
        dao.updateTask(entity)
    }

    suspend fun deleteTask(task: Task) {
        val entity = TaskEntity(
            id = task.id,
            title = task.title,
            notes = task.notes,
            isCompleted = task.isCompleted,
            dueDate = task.dueDate,
            createdAt = System.currentTimeMillis()
        )
        dao.deleteTask(entity)
    }
    suspend fun updateTask(task: Task) {
        val entity = TaskEntity(
            id = task.id,
            title = task.title,
            notes = task.notes,
            isCompleted = task.isCompleted,
            dueDate = task.dueDate,
            createdAt = System.currentTimeMillis()
        )
        dao.updateTask(entity)
    }
}