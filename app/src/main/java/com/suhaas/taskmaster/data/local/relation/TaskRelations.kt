package com.suhaas.taskmaster.data.local.relation

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.AttachmentEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.data.local.entity.ProjectHeadingEntity
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.SubtaskEntity
import com.suhaas.taskmaster.data.local.entity.TagEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.entity.TaskTagCrossRef
import com.suhaas.taskmaster.data.local.entity.TimeSessionEntity

data class TaskDetails(
    @Embedded
    val task: TaskEntity,

    @Relation(
        parentColumn = "areaId",
        entityColumn = "id"
    )
    val area: AreaEntity? = null,

    @Relation(
        parentColumn = "projectId",
        entityColumn = "id"
    )
    val project: ProjectEntity? = null,

    @Relation(
        parentColumn = "headingId",
        entityColumn = "id"
    )
    val heading: ProjectHeadingEntity? = null,

    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subtasks: List<SubtaskEntity> = emptyList(),

    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val reminders: List<ReminderEntity> = emptyList(),

    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val attachments: List<AttachmentEntity> = emptyList(),

    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val timeSessions: List<TimeSessionEntity> = emptyList(),

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TaskTagCrossRef::class,
            parentColumn = "taskId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity> = emptyList()
)

data class ProjectWithDetails(
    @Embedded
    val project: ProjectEntity,

    @Relation(
        parentColumn = "areaId",
        entityColumn = "id"
    )
    val area: AreaEntity? = null,

    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val headings: List<ProjectHeadingEntity> = emptyList(),

    @Relation(
        parentColumn = "id",
        entityColumn = "projectId"
    )
    val tasks: List<TaskEntity> = emptyList()
)

data class AreaWithDetails(
    @Embedded
    val area: AreaEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "areaId"
    )
    val projects: List<ProjectEntity> = emptyList(),

    @Relation(
        parentColumn = "id",
        entityColumn = "areaId"
    )
    val tasks: List<TaskEntity> = emptyList()
)
