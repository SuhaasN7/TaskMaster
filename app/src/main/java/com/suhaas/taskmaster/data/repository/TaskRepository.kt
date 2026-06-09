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
    }
}