package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.DiaryEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryEntryDao {

    @Query("SELECT * FROM diary_entries ORDER BY epoch_day DESC")
    fun observeAll(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries WHERE epoch_day = :epochDay LIMIT 1")
    fun observeByEpochDay(epochDay: Long): Flow<DiaryEntryEntity?>

    @Query("SELECT * FROM diary_entries WHERE epoch_day = :epochDay LIMIT 1")
    suspend fun getByEpochDay(epochDay: Long): DiaryEntryEntity?

    @Upsert
    suspend fun upsert(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE epoch_day = :epochDay")
    suspend fun deleteByEpochDay(epochDay: Long)
}
