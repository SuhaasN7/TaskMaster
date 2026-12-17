package com.suhaas.taskmaster.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.relation.TaskDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 ORDER BY sortOrder ASC, createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 ORDER BY sortOrder ASC, createdAt DESC")
    fun getAllTaskDetails(): Flow<List<TaskDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun getTaskDetailsById(taskId: Long): Flow<TaskDetails?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 AND scheduleBucket = 'INBOX' ORDER BY sortOrder ASC, createdAt DESC")
    fun getInboxTaskDetails(): Flow<List<TaskDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE isRecurringTemplate = 0
          AND (
            scheduleBucket IN ('TODAY', 'EVENING')
            OR (scheduledDateEpochDay IS NOT NULL AND scheduledDateEpochDay <= :todayEpochDay AND status = 'OPEN')
          )
        ORDER BY sortOrder ASC, createdAt DESC
        """
    )
    fun getTodayTaskDetails(todayEpochDay: Long): Flow<List<TaskDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE isRecurringTemplate = 0
          AND scheduledDateEpochDay IS NOT NULL
          AND scheduledDateEpochDay > :todayEpochDay
        ORDER BY scheduledDateEpochDay ASC, scheduledTimeMinutes ASC, sortOrder ASC
        """
    )
    fun getUpcomingTaskDetails(todayEpochDay: Long): Flow<List<TaskDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 AND scheduleBucket = 'ANYTIME' ORDER BY sortOrder ASC, createdAt DESC")
    fun getAnytimeTaskDetails(): Flow<List<TaskDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 AND scheduleBucket = 'SOMEDAY' ORDER BY sortOrder ASC, createdAt DESC")
    fun getSomedayTaskDetails(): Flow<List<TaskDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 AND status IN ('COMPLETED', 'CANCELED') ORDER BY completedAt DESC, updatedAt DESC")
    fun getLogbookTaskDetails(): Flow<List<TaskDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 AND projectId = :projectId ORDER BY sortOrder ASC, createdAt DESC")
    fun getTaskDetailsByProject(projectId: Long): Flow<List<TaskDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE isRecurringTemplate = 0 AND areaId = :areaId AND projectId IS NULL ORDER BY sortOrder ASC, createdAt DESC")
    fun getDirectAreaTaskDetails(areaId: Long): Flow<List<TaskDetails>>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM tasks
            WHERE isRecurringTemplate = 0
              AND id != :excludeTaskId
              AND (parentTemplateId = :templateId OR id = :templateId)
              AND (status = 'OPEN' OR scheduledDateEpochDay = :nextEpochDay)
        )
        """
    )
    suspend fun hasExistingRecurrenceSuccessor(
        templateId: Long,
        nextEpochDay: Long,
        excludeTaskId: Long
    ): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)
}
