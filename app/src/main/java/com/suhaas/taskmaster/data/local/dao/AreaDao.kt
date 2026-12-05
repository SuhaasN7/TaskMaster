package com.suhaas.taskmaster.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.relation.AreaWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface AreaDao {

    @Query("SELECT * FROM areas ORDER BY sortOrder ASC, createdAt ASC")
    fun getAllAreas(): Flow<List<AreaEntity>>

    @Transaction
    @Query("SELECT * FROM areas ORDER BY sortOrder ASC, createdAt ASC")
    fun getAllAreasWithDetails(): Flow<List<AreaWithDetails>>

    @Transaction
    @Query("SELECT * FROM areas WHERE id = :areaId")
    fun getAreaWithDetails(areaId: Long): Flow<AreaWithDetails?>

    @Query("SELECT * FROM areas WHERE id = :areaId")
    suspend fun getAreaById(areaId: Long): AreaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArea(area: AreaEntity): Long

    @Update
    suspend fun updateArea(area: AreaEntity)

    @Delete
    suspend fun deleteArea(area: AreaEntity)
}
