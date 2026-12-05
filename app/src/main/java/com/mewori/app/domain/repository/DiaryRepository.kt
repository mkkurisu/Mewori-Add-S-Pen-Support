package com.mewori.app.domain.repository

import com.mewori.app.domain.model.DiaryEntry
import kotlinx.coroutines.flow.Flow

interface DiaryRepository {
    fun observeAllEntries(): Flow<List<DiaryEntry>>
    fun observeEntry(epochDay: Long): Flow<DiaryEntry?>
    suspend fun saveEntry(entry: DiaryEntry)
    suspend fun deleteEntry(epochDay: Long)
}
