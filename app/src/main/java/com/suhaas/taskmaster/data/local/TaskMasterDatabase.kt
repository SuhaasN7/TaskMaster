package com.suhaas.taskmaster.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.entity.TaskEntity

@Database(
    entities = [TaskEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TaskMasterDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}