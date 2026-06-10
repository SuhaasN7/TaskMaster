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
            list.map { Task(it.id, it.title, it.notes, it.isCompleted) }
        }

    suspend fun addTask(title: String) {
        dao.insertTask(TaskEntity(title = title))
    }   // ← addTask closes HERE, on its own

    suspend fun toggleComplete(task: Task) {
        val entity = TaskEntity(
            id = task.id,
            title = task.title,
            notes = task.notes,
            isCompleted = !task.isCompleted,
            dueDate = null,
            createdAt = System.currentTimeMillis()
        )
        dao.updateTask(entity)
    }   // ← toggleComplete closes here
}