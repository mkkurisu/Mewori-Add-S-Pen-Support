package com.mewori.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.data.local.datastore.PageTurnStyle
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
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
