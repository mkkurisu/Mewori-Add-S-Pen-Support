package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.SpecialDayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpecialDayDao {

    @Query("SELECT * FROM special_days ORDER BY epoch_day ASC, created_at_millis ASC")
    fun observeAll(): Flow<List<SpecialDayEntity>>

    @Query("SELECT * FROM special_days ORDER BY epoch_day ASC, created_at_millis ASC")
    suspend fun getAll(): List<SpecialDayEntity>

    @Query("SELECT * FROM special_days WHERE remind_me = 1")
    suspend fun getAllActiveReminders(): List<SpecialDayEntity>

    @Query("SELECT * FROM special_days WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SpecialDayEntity?

    @Upsert
    suspend fun upsert(entity: SpecialDayEntity): Long

    @Query("DELETE FROM special_days WHERE id = :id")
    suspend fun deleteById(id: Long)
}
