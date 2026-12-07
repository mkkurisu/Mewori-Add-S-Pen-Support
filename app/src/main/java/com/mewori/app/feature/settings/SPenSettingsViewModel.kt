package com.mewori.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.data.local.datastore.UserPreferences
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.SPenHoldAction
import com.mewori.app.domain.model.SPenPressAction
import com.mewori.app.domain.model.SPenWritingMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SPenSettingsViewModel @Inject constructor(
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = userPreferencesDataStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    fun onEnabledChange(enabled: Boolean) {
        viewModelScope.launch { userPreferencesDataStore.setSPenEnabled(enabled) }
    }

    fun onDefaultWritingModeChange(mode: SPenWritingMode) {
        viewModelScope.launch { userPreferencesDataStore.setSPenDefaultWritingMode(mode) }
    }

    fun onPalmRejectionChange(enabled: Boolean) {
        viewModelScope.launch { userPreferencesDataStore.setSPenPalmRejectionEnabled(enabled) }
    }

    fun onPressureSensitivityEnabledChange(enabled: Boolean) {
        viewModelScope.launch { userPreferencesDataStore.setSPenPressureSensitivityEnabled(enabled) }
    }

    fun onPressureSensitivityChange(value: Float) {
        viewModelScope.launch { userPreferencesDataStore.setSPenPressureSensitivity(value) }
    }

    fun onHoverPreviewChange(enabled: Boolean) {
        viewModelScope.launch { userPreferencesDataStore.setSPenHoverPreviewEnabled(enabled) }
    }

    fun onHoldActionChange(action: SPenHoldAction) {
        viewModelScope.launch { userPreferencesDataStore.setSPenHoldAction(action) }
    }

    fun onSinglePressActionChange(action: SPenPressAction) {
        viewModelScope.launch { userPreferencesDataStore.setSPenSinglePressAction(action) }
    }

    fun onDoublePressActionChange(action: SPenPressAction) {
        viewModelScope.launch { userPreferencesDataStore.setSPenDoublePressAction(action) }
    }

    fun onCustomizePenColor(index: Int, colorArgb: Long) {
        viewModelScope.launch { userPreferencesDataStore.setCustomPenColor(index, colorArgb) }
    }

    fun onResetPenColors() {
        viewModelScope.launch { userPreferencesDataStore.resetCustomPenColors() }
    }
}
