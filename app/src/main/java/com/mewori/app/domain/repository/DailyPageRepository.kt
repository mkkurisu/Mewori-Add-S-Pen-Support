package com.mewori.app.domain.repository

import com.mewori.app.domain.model.DailyPage
import kotlinx.coroutines.flow.Flow

interface DailyPageRepository {
    fun observePage(epochDay: Long): Flow<DailyPage>
    suspend fun updateNoteText(epochDay: Long, noteText: String)
    suspend fun updateTemplate(epochDay: Long, templateId: String)
    suspend fun updateBackgroundImage(epochDay: Long, imagePath: String?)
    suspend fun updateFontAsset(epochDay: Long, fontAssetName: String?)
}
