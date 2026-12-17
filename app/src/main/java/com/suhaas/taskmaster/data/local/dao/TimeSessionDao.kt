package com.suhaas.taskmaster.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.suhaas.taskmaster.data.local.entity.TimeSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeSessionDao {

    @Query("SELECT * FROM time_sessions WHERE taskId = :taskId ORDER BY startedAtMillis DESC")
    fun getSessionsForTask(taskId: Long): Flow<List<TimeSessionEntity>>

    @Query("SELECT * FROM time_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY startedAtMillis DESC LIMIT 1")
    fun getActiveSession(): Flow<TimeSessionEntity?>

    @Query("SELECT * FROM time_sessions WHERE status IN ('RUNNING', 'PAUSED') ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getActiveSessionOnce(): TimeSessionEntity?

    @Query("SELECT COALESCE(SUM(elapsedSeconds), 0) FROM time_sessions WHERE taskId = :taskId AND phase IN ('FOCUS', 'FREE_TRACK')")
    fun getTotalTrackedSecondsForTask(taskId: Long): Flow<Int>

    @Query("SELECT * FROM time_sessions WHERE startedAtMillis BETWEEN :startMillis AND :endMillis ORDER BY startedAtMillis DESC")
    fun getSessionsInRange(startMillis: Long, endMillis: Long): Flow<List<TimeSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TimeSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<TimeSessionEntity>)

    @Update
    suspend fun updateSession(session: TimeSessionEntity)

    @Delete
    suspend fun deleteSession(session: TimeSessionEntity)
}
