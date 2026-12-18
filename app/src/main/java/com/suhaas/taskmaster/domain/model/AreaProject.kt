package com.suhaas.taskmaster.domain.model

data class Area(
    val id: Long = 0,
    val title: String,
    val notes: String = "",
    val colorHex: Long? = null,
    val iconName: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Project(
    val id: Long = 0,
    val title: String,
    val notes: String = "",
    val areaId: Long? = null,
    val scheduleBucket: ScheduleBucket = ScheduleBucket.ANYTIME,
    val scheduledDateEpochDay: Long? = null,
    val deadlineEpochDay: Long? = null,
    val status: TaskStatus = TaskStatus.OPEN,
    val colorHex: Long? = null,
    val iconName: String? = null,
    val completedAt: Long? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ProjectHeading(
    val id: Long = 0,
    val projectId: Long,
    val title: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
