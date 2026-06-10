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
                    dueDate = it.dueDate,
                    createdAt = it.createdAt
                )
            }.sortedBy { it.isCompleted }
        }

    suspend fun addTask(title: String, dueDate: Long? = null) {
        dao.insertTask(TaskEntity(title = title, dueDate = dueDate))
    }

    suspend fun toggleComplete(task: Task) {
        dao.updateTask(task.toEntity(isCompleted = !task.isCompleted))
    }

    suspend fun deleteTask(task: Task) {
        dao.deleteTask(task.toEntity())
    }

    suspend fun updateTask(task: Task) {
        dao.updateTask(task.toEntity())
    }

    private fun Task.toEntity(isCompleted: Boolean = this.isCompleted) =
        TaskEntity(
            id = id,
            title = title,
            notes = notes,
            isCompleted = isCompleted,
            dueDate = dueDate,
            createdAt = createdAt
        )
}