package com.suhaas.taskmaster.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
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

    val todayTasks: StateFlow<List<Task>> = repository.getTasks()
        .map { list -> list.filter { it.dueDate != null && isToday(it.dueDate) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val upcomingTasks: StateFlow<List<Task>> = repository.getTasks()
        .map { list -> list.filter { it.dueDate != null && isFuture(it.dueDate) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addTask(title: String, dueDate: Long? = null, priority: Priority = Priority.NONE) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title, dueDate, priority)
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

    fun setPriority(task: Task, priority: Priority) {
        viewModelScope.launch {
            repository.updateTask(task.copy(priority = priority))
        }
    }

    // --- Date helpers ---

    private fun isToday(millis: Long): Boolean {
        val now = Calendar.getInstance()
        val date = Calendar.getInstance().apply { timeInMillis = millis }
        return now.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == date.get(Calendar.DAY_OF_YEAR)
    }

    private fun isFuture(millis: Long): Boolean {
        val now = Calendar.getInstance()
        val date = Calendar.getInstance().apply { timeInMillis = millis }
        // Strip time so "tomorrow at 1am" counts, and "today" doesn't
        val endOfToday = now.apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }
        return date.timeInMillis > endOfToday.timeInMillis
    }
}