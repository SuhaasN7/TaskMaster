package com.suhaas.taskmaster.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.suhaas.taskmaster.data.local.entity.TagEntity
import com.suhaas.taskmaster.data.local.entity.TaskTagCrossRef
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY id ASC")
    suspend fun getAllTagsOnce(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTaskTagCrossRef(crossRef: TaskTagCrossRef)

    @Query("DELETE FROM task_tags WHERE taskId = :taskId AND tagId = :tagId")
    suspend fun deleteTaskTagCrossRef(taskId: Long, tagId: Long)

    @Query("DELETE FROM task_tags WHERE taskId = :taskId")
    suspend fun clearTagsForTask(taskId: Long)
}

object NoOpTagDao : TagDao {
    override fun getAllTags(): Flow<List<TagEntity>> = flowOf(emptyList())
    override suspend fun getAllTagsOnce(): List<TagEntity> = emptyList()
    override suspend fun findByNameIgnoreCase(name: String): TagEntity? = null
    override suspend fun insertTag(tag: TagEntity): Long = -1L
    override suspend fun deleteTag(tag: TagEntity) = Unit
    override suspend fun insertTaskTagCrossRef(crossRef: TaskTagCrossRef) = Unit
    override suspend fun deleteTaskTagCrossRef(taskId: Long, tagId: Long) = Unit
    override suspend fun clearTagsForTask(taskId: Long) = Unit
}
