package com.mewori.app.data.local.datastore

import com.mewori.app.data.local.db.entity.DailyPageEntity

enum class PageTurnStyle {
    HORIZONTAL_FLIP,
    VERTICAL_SCROLL,
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    TURKISH("tr"),
    ENGLISH("en"),
    GERMAN("de");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            return entries.firstOrNull { it.tag == tag } ?: SYSTEM
        }
    }
}

data class UserPreferences(
    val defaultTemplateId: String = DailyPageEntity.DEFAULT_TEMPLATE_ID,
    val defaultFontAssetName: String? = null,
    val weekStartsOnMonday: Boolean = true,
    val batteryGuideDismissed: Boolean = false,
    val pageTurnStyle: PageTurnStyle = PageTurnStyle.HORIZONTAL_FLIP,
    val pageTurnSoundEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val showCornerCat: Boolean = true,
    val linkPreviewsEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val cycleTrackingEnabled: Boolean = false,
    val lastPeriodStartEpochDay: Long? = null,
    val cycleLengthDays: Int = 28,
    val periodDurationDays: Int = 5,
    val cycleColorArgb: Long = DEFAULT_CYCLE_COLOR_ARGB,
    val fertileColorArgb: Long = DEFAULT_FERTILE_COLOR_ARGB,
) {
    companion object {
        const val DEFAULT_CYCLE_COLOR_ARGB: Long = 0xFFD63864L
        const val DEFAULT_FERTILE_COLOR_ARGB: Long = 0xFF7E57C2L
    }
}
