package com.mewori.app.domain.model

import com.mewori.app.data.local.db.entity.DailyPageEntity

data class DailyPage(
    val epochDay: Long,
    val templateId: String = DailyPageEntity.DEFAULT_TEMPLATE_ID,
    val fontAssetName: String? = null,
    val backgroundImageUri: String? = null,
    val noteText: String = "",
    val mood: String? = null,
    val updatedAtMillis: Long = 0L,
)
