package com.suhaas.taskmaster.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

@Dao
interface BackupDao {

    @Query("SELECT * FROM areas ORDER BY id ASC")
    suspend fun getAllAreasOnce(): List<AreaEntity>

    @Query("SELECT * FROM projects ORDER BY id ASC")
    suspend fun getAllProjectsOnce(): List<ProjectEntity>

    @Query("SELECT * FROM project_headings ORDER BY id ASC")
    suspend fun getAllHeadingsOnce(): List<ProjectHeadingEntity>

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM subtasks ORDER BY id ASC")
    suspend fun getAllSubtasksOnce(): List<SubtaskEntity>

    @Query("SELECT * FROM reminders ORDER BY id ASC")
    suspend fun getAllRemindersOnce(): List<ReminderEntity>

    @Query("SELECT * FROM attachments ORDER BY id ASC")
    suspend fun getAllAttachmentsOnce(): List<AttachmentEntity>

    @Query("SELECT * FROM time_sessions ORDER BY id ASC")
    suspend fun getAllTimeSessionsOnce(): List<TimeSessionEntity>

    @Query("SELECT * FROM tags ORDER BY id ASC")
    suspend fun getAllTagsOnce(): List<TagEntity>

    @Query("SELECT * FROM task_tags ORDER BY taskId ASC, tagId ASC")
    suspend fun getAllTaskTagsOnce(): List<TaskTagCrossRef>

    @Query("DELETE FROM task_tags")
    suspend fun clearTaskTags()

    @Query("DELETE FROM tags")
    suspend fun clearTags()

    @Query("DELETE FROM time_sessions")
    suspend fun clearTimeSessions()

    @Query("DELETE FROM attachments")
    suspend fun clearAttachments()

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM subtasks")
    suspend fun clearSubtasks()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM project_headings")
    suspend fun clearHeadings()

    @Query("DELETE FROM projects")
    suspend fun clearProjects()

    @Query("DELETE FROM areas")
    suspend fun clearAreas()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAreas(items: List<AreaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(items: List<ProjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHeadings(items: List<ProjectHeadingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(items: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtasks(items: List<SubtaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(items: List<ReminderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(items: List<AttachmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimeSessions(items: List<TimeSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(items: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskTags(items: List<TaskTagCrossRef>)
}
