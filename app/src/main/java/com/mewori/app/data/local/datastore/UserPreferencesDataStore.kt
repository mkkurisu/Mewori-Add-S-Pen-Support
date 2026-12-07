package com.mewori.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mewori.app.core.util.ThemePrefsCache
import com.mewori.app.data.local.db.entity.DailyPageEntity
import com.mewori.app.domain.model.MeworiPenPalette
import com.mewori.app.domain.model.SPenHoldAction
import com.mewori.app.domain.model.SPenPressAction
import com.mewori.app.domain.model.SPenSettings
import com.mewori.app.domain.model.SPenWritingMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val DEFAULT_TEMPLATE_ID = stringPreferencesKey("default_template_id")
        val DEFAULT_FONT_ASSET_NAME = stringPreferencesKey("default_font_asset_name")
        val WEEK_STARTS_ON_MONDAY = booleanPreferencesKey("week_starts_on_monday")
        val BATTERY_GUIDE_DISMISSED = booleanPreferencesKey("battery_guide_dismissed")
        val PAGE_TURN_STYLE = stringPreferencesKey("page_turn_style")
        val PAGE_TURN_SOUND_ENABLED = booleanPreferencesKey("page_turn_sound_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_COLOR_THEME = stringPreferencesKey("app_color_theme")
        val PAPER_TONE_MODE = stringPreferencesKey("paper_tone_mode")
        val DIARY_PAPER_STYLE = stringPreferencesKey("diary_paper_style")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SHOW_CORNER_CAT = booleanPreferencesKey("show_corner_cat")
        val LINK_PREVIEWS_ENABLED = booleanPreferencesKey("link_previews_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CYCLE_TRACKING_ENABLED = booleanPreferencesKey("cycle_tracking_enabled")
        val LAST_PERIOD_START_EPOCH_DAY = longPreferencesKey("last_period_start_epoch_day")
        val CYCLE_LENGTH_DAYS = intPreferencesKey("cycle_length_days")
        val PERIOD_DURATION_DAYS = intPreferencesKey("period_duration_days")
        val CYCLE_COLOR_ARGB = longPreferencesKey("cycle_color_argb")
        val FERTILE_COLOR_ARGB = longPreferencesKey("fertile_color_argb")
        val SPEN_ENABLED = booleanPreferencesKey("spen_enabled")
        val SPEN_DEFAULT_WRITING_MODE = stringPreferencesKey("spen_default_writing_mode")
        val SPEN_PALM_REJECTION_ENABLED = booleanPreferencesKey("spen_palm_rejection_enabled")
        val SPEN_PRESSURE_SENSITIVITY_ENABLED = booleanPreferencesKey("spen_pressure_sensitivity_enabled")
        val SPEN_PRESSURE_SENSITIVITY = floatPreferencesKey("spen_pressure_sensitivity")
        val SPEN_HOVER_PREVIEW_ENABLED = booleanPreferencesKey("spen_hover_preview_enabled")
        val SPEN_HOLD_ACTION = stringPreferencesKey("spen_hold_action")
        val SPEN_SINGLE_PRESS_ACTION = stringPreferencesKey("spen_single_press_action")
        val SPEN_DOUBLE_PRESS_ACTION = stringPreferencesKey("spen_double_press_action")
        val SPEN_CUSTOM_PEN_COLORS = stringPreferencesKey("spen_custom_pen_colors")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val style = prefs[Keys.PAGE_TURN_STYLE]?.let { raw ->
                runCatching { PageTurnStyle.valueOf(raw) }.getOrNull()
            } ?: PageTurnStyle.HORIZONTAL_FLIP

            val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                runCatching { ThemeMode.valueOf(raw) }.getOrNull()
            } ?: ThemeMode.SYSTEM

            val legacyDynamic = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false
            val colorTheme = AppColorTheme.fromName(prefs[Keys.APP_COLOR_THEME])
                ?: if (legacyDynamic) AppColorTheme.WALLPAPER else AppColorTheme.SAKURA
            val paperToneMode = PaperToneMode.fromName(prefs[Keys.PAPER_TONE_MODE])
            val diaryPaperStyle = DiaryPaperStyle.fromName(prefs[Keys.DIARY_PAPER_STYLE])

            ThemePrefsCache.save(appContext, themeMode, colorTheme, paperToneMode)

            val appLanguage = AppLanguage.fromTag(prefs[Keys.APP_LANGUAGE])

            UserPreferences(
                defaultTemplateId = prefs[Keys.DEFAULT_TEMPLATE_ID]
                    ?: DailyPageEntity.DEFAULT_TEMPLATE_ID,
                defaultFontAssetName = prefs[Keys.DEFAULT_FONT_ASSET_NAME],
                weekStartsOnMonday = prefs[Keys.WEEK_STARTS_ON_MONDAY] ?: true,
                batteryGuideDismissed = prefs[Keys.BATTERY_GUIDE_DISMISSED] ?: false,
                pageTurnStyle = style,
                pageTurnSoundEnabled = prefs[Keys.PAGE_TURN_SOUND_ENABLED] ?: true,
                themeMode = themeMode,
                colorTheme = colorTheme,
                paperToneMode = paperToneMode,
                diaryPaperStyle = diaryPaperStyle,
                dynamicColorEnabled = colorTheme == AppColorTheme.WALLPAPER,
                appLanguage = appLanguage,
                showCornerCat = prefs[Keys.SHOW_CORNER_CAT] ?: true,
                linkPreviewsEnabled = prefs[Keys.LINK_PREVIEWS_ENABLED] ?: true,
                appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                cycleTrackingEnabled = prefs[Keys.CYCLE_TRACKING_ENABLED] ?: false,
                lastPeriodStartEpochDay = prefs[Keys.LAST_PERIOD_START_EPOCH_DAY],
                cycleLengthDays = (prefs[Keys.CYCLE_LENGTH_DAYS] ?: 28).coerceIn(21, 45),
                periodDurationDays = (prefs[Keys.PERIOD_DURATION_DAYS] ?: 5).coerceIn(2, 10),
                cycleColorArgb = prefs[Keys.CYCLE_COLOR_ARGB] ?: UserPreferences.DEFAULT_CYCLE_COLOR_ARGB,
                fertileColorArgb = prefs[Keys.FERTILE_COLOR_ARGB] ?: UserPreferences.DEFAULT_FERTILE_COLOR_ARGB,
                sPenSettings = SPenSettings(
                    enabled = prefs[Keys.SPEN_ENABLED] ?: true,
                    defaultWritingMode = SPenWritingMode.fromName(prefs[Keys.SPEN_DEFAULT_WRITING_MODE]),
                    palmRejectionEnabled = prefs[Keys.SPEN_PALM_REJECTION_ENABLED] ?: true,
                    pressureSensitivityEnabled = prefs[Keys.SPEN_PRESSURE_SENSITIVITY_ENABLED] ?: true,
                    pressureSensitivity = (prefs[Keys.SPEN_PRESSURE_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 1.5f),
                    hoverPreviewEnabled = prefs[Keys.SPEN_HOVER_PREVIEW_ENABLED] ?: true,
                    holdAction = SPenHoldAction.fromName(prefs[Keys.SPEN_HOLD_ACTION]),
                    singlePressAction = SPenPressAction.fromName(
                        prefs[Keys.SPEN_SINGLE_PRESS_ACTION],
                        fallback = SPenPressAction.TOGGLE_DRAWING_TOOLBAR,
                    ),
                    doublePressAction = SPenPressAction.fromName(
                        prefs[Keys.SPEN_DOUBLE_PRESS_ACTION],
                        fallback = SPenPressAction.UNDO,
                    ),
                    customPenColors = MeworiPenPalette.parsePenPaletteCsv(prefs[Keys.SPEN_CUSTOM_PEN_COLORS]),
                ),
            )
        }

    suspend fun setDefaultTemplateId(templateId: String) {
        dataStore.edit { prefs -> prefs[Keys.DEFAULT_TEMPLATE_ID] = templateId }
    }

    suspend fun setDefaultFontAssetName(fontAssetName: String?) {
        dataStore.edit { prefs ->
            if (fontAssetName.isNullOrBlank()) {
                prefs.remove(Keys.DEFAULT_FONT_ASSET_NAME)
            } else {
                prefs[Keys.DEFAULT_FONT_ASSET_NAME] = fontAssetName
            }
        }
    }

    suspend fun setWeekStartsOnMonday(startsOnMonday: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.WEEK_STARTS_ON_MONDAY] = startsOnMonday }
    }

    suspend fun setBatteryGuideDismissed(dismissed: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.BATTERY_GUIDE_DISMISSED] = dismissed }
    }

    suspend fun setPageTurnStyle(style: PageTurnStyle) {
        dataStore.edit { prefs -> prefs[Keys.PAGE_TURN_STYLE] = style.name }
    }

    suspend fun setPageTurnSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.PAGE_TURN_SOUND_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        ThemePrefsCache.saveThemeMode(appContext, mode)
        dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setColorTheme(colorTheme: AppColorTheme) {
        ThemePrefsCache.saveColorTheme(appContext, colorTheme)
        dataStore.edit { prefs ->
            prefs[Keys.APP_COLOR_THEME] = colorTheme.name
            prefs[Keys.DYNAMIC_COLOR_ENABLED] = (colorTheme == AppColorTheme.WALLPAPER)
        }
    }

    suspend fun setPaperToneMode(paperToneMode: PaperToneMode) {
        ThemePrefsCache.savePaperToneMode(appContext, paperToneMode)
        dataStore.edit { prefs -> prefs[Keys.PAPER_TONE_MODE] = paperToneMode.name }
    }

    suspend fun setDiaryPaperStyle(style: DiaryPaperStyle) {
        dataStore.edit { prefs -> prefs[Keys.DIARY_PAPER_STYLE] = style.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        setColorTheme(if (enabled) AppColorTheme.WALLPAPER else AppColorTheme.SAKURA)
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            val tag = language.tag
            if (tag.isNullOrBlank()) {
                prefs.remove(Keys.APP_LANGUAGE)
            } else {
                prefs[Keys.APP_LANGUAGE] = tag
            }
        }
    }

    suspend fun setShowCornerCat(show: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SHOW_CORNER_CAT] = show }
    }

    suspend fun setLinkPreviewsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.LINK_PREVIEWS_ENABLED] = enabled }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun completeOnboarding(enableCycleTracking: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.CYCLE_TRACKING_ENABLED] = enableCycleTracking
        }
    }

    suspend fun setCycleTrackingEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.CYCLE_TRACKING_ENABLED] = enabled }
    }

    suspend fun setLastPeriodStartEpochDay(epochDay: Long?) {
        dataStore.edit { prefs ->
            if (epochDay == null) {
                prefs.remove(Keys.LAST_PERIOD_START_EPOCH_DAY)
            } else {
                prefs[Keys.LAST_PERIOD_START_EPOCH_DAY] = epochDay
            }
        }
    }

    suspend fun setCycleLengthDays(days: Int) {
        dataStore.edit { prefs -> prefs[Keys.CYCLE_LENGTH_DAYS] = days.coerceIn(21, 45) }
    }

    suspend fun setPeriodDurationDays(days: Int) {
        dataStore.edit { prefs -> prefs[Keys.PERIOD_DURATION_DAYS] = days.coerceIn(2, 10) }
    }

    suspend fun setCycleColorArgb(colorArgb: Long) {
        dataStore.edit { prefs -> prefs[Keys.CYCLE_COLOR_ARGB] = colorArgb }
    }

    suspend fun setFertileColorArgb(colorArgb: Long) {
        dataStore.edit { prefs -> prefs[Keys.FERTILE_COLOR_ARGB] = colorArgb }
    }

    suspend fun setSPenEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_ENABLED] = enabled }
    }

    suspend fun setSPenDefaultWritingMode(mode: SPenWritingMode) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_DEFAULT_WRITING_MODE] = mode.name }
    }

    suspend fun setSPenPalmRejectionEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_PALM_REJECTION_ENABLED] = enabled }
    }

    suspend fun setSPenPressureSensitivityEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_PRESSURE_SENSITIVITY_ENABLED] = enabled }
    }

    suspend fun setSPenPressureSensitivity(sensitivity: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.SPEN_PRESSURE_SENSITIVITY] = sensitivity.coerceIn(0.5f, 1.5f)
        }
    }

    suspend fun setSPenHoverPreviewEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_HOVER_PREVIEW_ENABLED] = enabled }
    }

    suspend fun setSPenHoldAction(action: SPenHoldAction) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_HOLD_ACTION] = action.name }
    }

    suspend fun setSPenSinglePressAction(action: SPenPressAction) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_SINGLE_PRESS_ACTION] = action.name }
    }

    suspend fun setSPenDoublePressAction(action: SPenPressAction) {
        dataStore.edit { prefs -> prefs[Keys.SPEN_DOUBLE_PRESS_ACTION] = action.name }
    }

    suspend fun setCustomPenColor(index: Int, colorArgb: Long) {
        if (index !in MeworiPenPalette.penColors.indices) return
        dataStore.edit { prefs ->
            val current = MeworiPenPalette.parsePenPaletteCsv(prefs[Keys.SPEN_CUSTOM_PEN_COLORS]).toMutableList()
            current[index] = colorArgb and 0xFFFFFFFFL
            prefs[Keys.SPEN_CUSTOM_PEN_COLORS] = MeworiPenPalette.encodePenPaletteCsv(current)
        }
    }

    suspend fun resetCustomPenColors() {
        dataStore.edit { prefs -> prefs.remove(Keys.SPEN_CUSTOM_PEN_COLORS) }
    }
}
