package com.mewori.app.domain.repository

import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.model.DiaryReference
import com.mewori.app.domain.model.DrawingStroke
import kotlinx.coroutines.flow.Flow

interface DiaryRepository {
    fun observeAllEntries(): Flow<List<DiaryEntry>>
    fun observeEntry(epochDay: Long): Flow<DiaryEntry?>
    fun observeOutgoingReferences(epochDay: Long): Flow<List<DiaryReference>>
    fun observeIncomingReferences(epochDay: Long): Flow<List<DiaryReference>>
    suspend fun addReference(sourceEpochDay: Long, targetEpochDay: Long, note: String): Long
    suspend fun deleteReference(id: Long)
    suspend fun saveEntry(entry: DiaryEntry)
    suspend fun saveStrokes(epochDay: Long, strokes: List<DrawingStroke>)
    suspend fun deleteEntry(epochDay: Long)
}
