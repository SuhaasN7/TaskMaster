package com.suhaas.taskmaster.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repository: TaskRepository
) : ViewModel() {

    val tasks: StateFlow<List<Task>> = repository.getTasks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addTask(title: String, dueDate: Long? = null) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title, dueDate)
        }
    }
    fun toggleComplete(task: Task) {
        viewModelScope.launch {
            repository.toggleComplete(task)
        }
    }
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }
    fun setDueDate(task: Task, dueDate: Long?) {
        viewModelScope.launch {
            repository.updateTask(task.copy(dueDate = dueDate))
        }
    }
}