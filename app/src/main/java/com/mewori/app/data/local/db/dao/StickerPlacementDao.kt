package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.StickerPlacementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StickerPlacementDao {

    @Query("SELECT * FROM sticker_placements WHERE epoch_day = :epochDay ORDER BY id ASC")
    fun observeByEpochDay(epochDay: Long): Flow<List<StickerPlacementEntity>>

    @Upsert
    suspend fun upsert(entity: StickerPlacementEntity): Long

    @Query("DELETE FROM sticker_placements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sticker_placements WHERE epoch_day = :epochDay AND page_index = :pageIndex")
    suspend fun deleteByPage(epochDay: Long, pageIndex: Int)
}
