package com.suhaas.taskmaster.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,

    val notes: String = "",

    val isCompleted: Boolean = false,

    val dueDate: Long? = null,

    val priority: Int = 0,

    val createdAt: Long = System.currentTimeMillis()
)
