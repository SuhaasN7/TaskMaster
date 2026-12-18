package com.suhaas.taskmaster.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.TaskStatus

@Entity(
    tableName = "projects",
    foreignKeys = [
        ForeignKey(
            entity = AreaEntity::class,
            parentColumns = ["id"],
            childColumns = ["areaId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["areaId"]),
        Index(value = ["status"]),
        Index(value = ["scheduleBucket"])
    ]
)
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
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

@Entity(
    tableName = "project_headings",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["projectId"])
    ]
)
data class ProjectHeadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectId: Long,
    val title: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
