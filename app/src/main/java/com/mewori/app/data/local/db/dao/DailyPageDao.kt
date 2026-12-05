package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.DailyPageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyPageDao {

    @Query("SELECT * FROM daily_pages WHERE epoch_day = :epochDay LIMIT 1")
    fun observeByEpochDay(epochDay: Long): Flow<DailyPageEntity?>

    @Query("SELECT * FROM daily_pages WHERE epoch_day = :epochDay LIMIT 1")
    suspend fun getByEpochDay(epochDay: Long): DailyPageEntity?

    @Query(
        """
        SELECT epoch_day FROM daily_pages
        WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay
          AND (TRIM(note_text) != '' OR background_image_uri IS NOT NULL)
        """
    )
    fun observeEpochDaysWithNotes(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<Long>>

    @Upsert
    suspend fun upsert(page: DailyPageEntity)

    @Query("DELETE FROM daily_pages WHERE epoch_day = :epochDay")
    suspend fun deleteByEpochDay(epochDay: Long)
}
