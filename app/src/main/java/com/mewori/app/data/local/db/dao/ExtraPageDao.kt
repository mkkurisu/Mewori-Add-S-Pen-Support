package com.mewori.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mewori.app.data.local.db.entity.ExtraPageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtraPageDao {

    @Query("SELECT * FROM extra_pages WHERE epoch_day = :epochDay ORDER BY page_index ASC")
    fun observeByEpochDay(epochDay: Long): Flow<List<ExtraPageEntity>>

    @Query("SELECT * FROM extra_pages ORDER BY epoch_day DESC, page_index ASC")
    fun observeAll(): Flow<List<ExtraPageEntity>>

    @Query("SELECT * FROM extra_pages WHERE epoch_day = :epochDay AND page_index = :pageIndex LIMIT 1")
    suspend fun getPage(epochDay: Long, pageIndex: Int): ExtraPageEntity?

    @Query("SELECT COALESCE(MAX(page_index), 0) FROM extra_pages WHERE epoch_day = :epochDay")
    suspend fun getMaxPageIndex(epochDay: Long): Int

    @Upsert
    suspend fun upsert(entity: ExtraPageEntity): Long

    @Query("DELETE FROM extra_pages WHERE epoch_day = :epochDay AND page_index = :pageIndex")
    suspend fun deletePage(epochDay: Long, pageIndex: Int)
}
