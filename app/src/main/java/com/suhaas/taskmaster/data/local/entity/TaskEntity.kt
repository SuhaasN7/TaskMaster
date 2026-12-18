package com.suhaas.taskmaster.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.TaskStatus

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = AreaEntity::class,
            parentColumns = ["id"],
            childColumns = ["areaId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProjectHeadingEntity::class,
            parentColumns = ["id"],
            childColumns = ["headingId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentTemplateId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["areaId"]),
        Index(value = ["projectId"]),
        Index(value = ["headingId"]),
        Index(value = ["parentTemplateId"]),
        Index(value = ["status"]),
        Index(value = ["scheduleBucket"]),
        Index(value = ["scheduledDateEpochDay"]),
        Index(value = ["deadlineEpochDay"]),
        Index(value = ["deletedAt"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val notes: String = "",
    val status: TaskStatus = TaskStatus.OPEN,
    val priority: Int = 0,
    val scheduleBucket: ScheduleBucket = ScheduleBucket.INBOX,
    val scheduledDateEpochDay: Long? = null,
    val scheduledTimeMinutes: Int? = null,
    val endDateEpochDay: Long? = null,
    val endTimeMinutes: Int? = null,
    val deadlineEpochDay: Long? = null,
    val deadlineTimeMinutes: Int? = null,
    val areaId: Long? = null,
    val projectId: Long? = null,
    val headingId: Long? = null,
    val recurrenceMode: RecurrenceMode = RecurrenceMode.NONE,
    val recurrenceFrequency: RecurrenceFrequency? = null,
    val recurrenceInterval: Int = 1,
    val recurrenceDaysOfWeekBitmask: Int = 0,
    val recurrenceDayOfMonth: Int? = null,
    val recurrenceEndEpochDay: Long? = null,
    val isRecurringTemplate: Boolean = false,
    val parentTemplateId: Long? = null,
    val sortOrder: Int = 0,
    val completedAt: Long? = null,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
