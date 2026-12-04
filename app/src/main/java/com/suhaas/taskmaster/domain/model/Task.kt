package com.suhaas.taskmaster.domain.model

data class Task(
    val id: Long = 0,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val dueDate: Long? = null,
    val priority: Priority = Priority.NONE,
    val createdAt: Long = System.currentTimeMillis()
)