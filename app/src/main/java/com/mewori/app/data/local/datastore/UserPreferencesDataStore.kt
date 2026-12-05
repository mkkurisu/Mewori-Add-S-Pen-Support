package com.mewori.app.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mewori.app.data.local.db.entity.DailyPageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val DEFAULT_TEMPLATE_ID = stringPreferencesKey("default_template_id")
        val DEFAULT_FONT_ASSET_NAME = stringPreferencesKey("default_font_asset_name")
        val WEEK_STARTS_ON_MONDAY = booleanPreferencesKey("week_starts_on_monday")
        val BATTERY_GUIDE_DISMISSED = booleanPreferencesKey("battery_guide_dismissed")
        val PAGE_TURN_STYLE = stringPreferencesKey("page_turn_style")
        val PAGE_TURN_SOUND_ENABLED = booleanPreferencesKey("page_turn_sound_enabled")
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

            UserPreferences(
                defaultTemplateId = prefs[Keys.DEFAULT_TEMPLATE_ID]
                    ?: DailyPageEntity.DEFAULT_TEMPLATE_ID,
                defaultFontAssetName = prefs[Keys.DEFAULT_FONT_ASSET_NAME],
                weekStartsOnMonday = prefs[Keys.WEEK_STARTS_ON_MONDAY] ?: true,
                batteryGuideDismissed = prefs[Keys.BATTERY_GUIDE_DISMISSED] ?: false,
                pageTurnStyle = style,
                pageTurnSoundEnabled = prefs[Keys.PAGE_TURN_SOUND_ENABLED] ?: true,
            )
        }

    suspend fun setDefaultTemplateId(templateId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_TEMPLATE_ID] = templateId
        }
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
        dataStore.edit { prefs ->
            prefs[Keys.WEEK_STARTS_ON_MONDAY] = startsOnMonday
        }
    }

    suspend fun setBatteryGuideDismissed(dismissed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.BATTERY_GUIDE_DISMISSED] = dismissed
        }
    }

    suspend fun setPageTurnStyle(style: PageTurnStyle) {
        dataStore.edit { prefs ->
            prefs[Keys.PAGE_TURN_STYLE] = style.name
        }
    }

    suspend fun setPageTurnSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.PAGE_TURN_SOUND_ENABLED] = enabled
        }
    }
}
