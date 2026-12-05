package com.suhaas.taskmaster.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.suhaas.taskmaster.data.local.converter.TaskMasterConverters
import com.suhaas.taskmaster.data.local.dao.AreaDao
import com.suhaas.taskmaster.data.local.dao.AttachmentDao
import com.suhaas.taskmaster.data.local.dao.ProjectDao
import com.suhaas.taskmaster.data.local.dao.ReminderDao
import com.suhaas.taskmaster.data.local.dao.SubtaskDao
import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.dao.TimeSessionDao
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.AttachmentEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.data.local.entity.ProjectHeadingEntity
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.SubtaskEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.entity.TimeSessionEntity

@Database(
    entities = [
        AreaEntity::class,
        ProjectEntity::class,
        ProjectHeadingEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        ReminderEntity::class,
        AttachmentEntity::class,
        TimeSessionEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(TaskMasterConverters::class)
abstract class TaskMasterDatabase : RoomDatabase() {
    abstract fun areaDao(): AreaDao
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun reminderDao(): ReminderDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun timeSessionDao(): TimeSessionDao
}
