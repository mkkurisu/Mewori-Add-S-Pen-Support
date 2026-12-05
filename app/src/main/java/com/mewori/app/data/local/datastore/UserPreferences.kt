package com.mewori.app.data.local.datastore

import com.mewori.app.data.local.db.entity.DailyPageEntity

enum class PageTurnStyle {
    HORIZONTAL_FLIP,
    VERTICAL_SCROLL,
}

data class UserPreferences(
    val defaultTemplateId: String = DailyPageEntity.DEFAULT_TEMPLATE_ID,
    val defaultFontAssetName: String? = null,
    val weekStartsOnMonday: Boolean = true,
    val batteryGuideDismissed: Boolean = false,
    val pageTurnStyle: PageTurnStyle = PageTurnStyle.HORIZONTAL_FLIP,
    val pageTurnSoundEnabled: Boolean = true,
)
