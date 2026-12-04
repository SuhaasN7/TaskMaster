package com.suhaas.taskmaster.di

import android.content.Context
import androidx.room.Room
import com.suhaas.taskmaster.data.local.TaskMasterDatabase
import com.suhaas.taskmaster.data.local.dao.TaskDao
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
            .addMigrations(TaskMasterDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides
    @Singleton
    fun provideTaskDao(database: TaskMasterDatabase): TaskDao {
        return database.taskDao()
    }
}
