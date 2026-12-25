package com.suhaas.taskmaster.di

import android.content.Context
import androidx.room.Room
import com.suhaas.taskmaster.data.local.DatabaseTransactionRunner
import com.suhaas.taskmaster.data.local.RoomTransactionRunner
import com.suhaas.taskmaster.data.local.TaskMasterDatabase
import com.suhaas.taskmaster.data.local.dao.AreaDao
import com.suhaas.taskmaster.data.local.dao.AttachmentDao
import com.suhaas.taskmaster.data.local.dao.BackupDao
import com.suhaas.taskmaster.data.local.dao.ProjectDao
import com.suhaas.taskmaster.data.local.dao.ReminderDao
import com.suhaas.taskmaster.data.local.dao.SubtaskDao
import com.suhaas.taskmaster.data.local.dao.TagDao
import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.dao.TimeSessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): TaskMasterDatabase {
        return Room.databaseBuilder(
            context,
            TaskMasterDatabase::class.java,
            "taskmaster_db"
        )
            // Only allow destructive resets from pre-release v1/v2 schemas.
            // From v3 onward, schema changes require explicit Migration objects so user data is preserved.
            .fallbackToDestructiveMigrationFrom(1, 2)
            .addMigrations(
                TaskMasterDatabase.MIGRATION_3_4,
                TaskMasterDatabase.MIGRATION_4_5,
                TaskMasterDatabase.MIGRATION_5_6,
                TaskMasterDatabase.MIGRATION_6_7,
                TaskMasterDatabase.MIGRATION_7_8
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideTransactionRunner(database: TaskMasterDatabase): DatabaseTransactionRunner =
        RoomTransactionRunner(database)

    @Provides
    @Singleton
    fun provideAreaDao(database: TaskMasterDatabase): AreaDao = database.areaDao()

    @Provides
    @Singleton
    fun provideProjectDao(database: TaskMasterDatabase): ProjectDao = database.projectDao()

    @Provides
    @Singleton
    fun provideTaskDao(database: TaskMasterDatabase): TaskDao = database.taskDao()

    @Provides
    @Singleton
    fun provideSubtaskDao(database: TaskMasterDatabase): SubtaskDao = database.subtaskDao()

    @Provides
    @Singleton
    fun provideReminderDao(database: TaskMasterDatabase): ReminderDao = database.reminderDao()

    @Provides
    @Singleton
    fun provideAttachmentDao(database: TaskMasterDatabase): AttachmentDao = database.attachmentDao()

    @Provides
    @Singleton
    fun provideTimeSessionDao(database: TaskMasterDatabase): TimeSessionDao = database.timeSessionDao()

    @Provides
    @Singleton
    fun provideTagDao(database: TaskMasterDatabase): TagDao = database.tagDao()

    @Provides
    @Singleton
    fun provideBackupDao(database: TaskMasterDatabase): BackupDao = database.backupDao()
}
