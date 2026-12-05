package com.mewori.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.data.local.datastore.AppLanguage
import com.mewori.app.data.local.datastore.PageTurnStyle
import com.mewori.app.data.local.datastore.ThemeMode
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.PageTemplate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = userPreferencesDataStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesDataStore.setThemeMode(mode)
        }
    }

    fun onAppLanguageChange(language: AppLanguage) {
        viewModelScope.launch {
            userPreferencesDataStore.setAppLanguage(language)
        }
    }

    fun onDefaultFontChange(fontAssetName: String?) {
        viewModelScope.launch {
            userPreferencesDataStore.setDefaultFontAssetName(fontAssetName)
        }
    }

    fun onDefaultTemplateChange(template: PageTemplate) {
        viewModelScope.launch {
            userPreferencesDataStore.setDefaultTemplateId(template.id)
        }
    }

    fun onShowCornerCatChange(show: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setShowCornerCat(show)
        }
    }

    fun onLinkPreviewsChange(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setLinkPreviewsEnabled(enabled)
        }
    }

    fun onCycleTrackingChange(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setCycleTrackingEnabled(enabled)
        }
    }

    fun onLastPeriodStartChange(epochDay: Long) {
        viewModelScope.launch {
            userPreferencesDataStore.setLastPeriodStartEpochDay(epochDay)
        }
    }

    fun onCycleLengthChange(days: Int) {
        viewModelScope.launch {
            userPreferencesDataStore.setCycleLengthDays(days)
        }
    }

    fun onPeriodDurationChange(days: Int) {
        viewModelScope.launch {
            userPreferencesDataStore.setPeriodDurationDays(days)
        }
    }

    fun onWeekStartsOnMondayChange(startsOnMonday: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setWeekStartsOnMonday(startsOnMonday)
        }
    }

    fun onPageTurnStyleChange(style: PageTurnStyle) {
        viewModelScope.launch {
            userPreferencesDataStore.setPageTurnStyle(style)
        }
    }

    fun onPageTurnSoundChange(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesDataStore.setPageTurnSoundEnabled(enabled)
        }
    }
}
