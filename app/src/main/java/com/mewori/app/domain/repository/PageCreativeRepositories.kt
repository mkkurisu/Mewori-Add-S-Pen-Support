package com.mewori.app.domain.repository

import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.VoiceNoteItem
import kotlinx.coroutines.flow.Flow

interface PageDrawingRepository {
    fun observeStrokes(epochDay: Long): Flow<List<DrawingStroke>>
    suspend fun saveStrokes(epochDay: Long, strokes: List<DrawingStroke>)
}

interface StickerRepository {
    fun observeStickers(epochDay: Long): Flow<List<PlacedSticker>>
    suspend fun saveSticker(sticker: PlacedSticker): Long
    suspend fun deleteSticker(id: Long)
}

interface VoiceNoteRepository {
    fun observeVoiceNotes(epochDay: Long): Flow<List<VoiceNoteItem>>
    suspend fun addVoiceNote(item: VoiceNoteItem): Long
    suspend fun deleteVoiceNote(item: VoiceNoteItem)
}
