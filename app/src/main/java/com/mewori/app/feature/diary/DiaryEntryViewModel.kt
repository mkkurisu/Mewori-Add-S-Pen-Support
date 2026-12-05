package com.mewori.app.feature.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mewori.app.core.navigation.DiaryEntryRoute
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DiaryEntryUiState(
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val date: LocalDate = LocalDate.now(),
    val entry: DiaryEntry = DiaryEntry(epochDay = LocalDate.now().toEpochDay()),
    val hasPersistedEntry: Boolean = false,
    val defaultFontAssetName: String? = null,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DiaryEntryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    private val initialEpochDay = savedStateHandle.toRoute<DiaryEntryRoute>().epochDay
    private val epochDayFlow = MutableStateFlow(initialEpochDay)

    val uiState: StateFlow<DiaryEntryUiState> = epochDayFlow
        .flatMapLatest { epochDay ->
            combine(
                diaryRepository.observeEntry(epochDay),
                userPreferencesDataStore.preferencesFlow,
            ) { persisted, prefs ->
                DiaryEntryUiState(
                    epochDay = epochDay,
                    date = LocalDate.ofEpochDay(epochDay),
                    entry = persisted ?: DiaryEntry(epochDay = epochDay),
                    hasPersistedEntry = persisted != null,
                    defaultFontAssetName = prefs.defaultFontAssetName,
                    isLoading = false,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DiaryEntryUiState(
                epochDay = initialEpochDay,
                date = LocalDate.ofEpochDay(initialEpochDay),
                entry = DiaryEntry(epochDay = initialEpochDay),
                isLoading = true,
            ),
        )

    fun onPreviousDay() {
        epochDayFlow.value = epochDayFlow.value - 1L
    }

    fun onNextDay() {
        epochDayFlow.value = epochDayFlow.value + 1L
    }

    fun onSaveEntry(title: String, content: String, mood: DailyMood?) {
        val epochDay = epochDayFlow.value
        viewModelScope.launch {
            diaryRepository.saveEntry(
                DiaryEntry(
                    epochDay = epochDay,
                    title = title,
                    content = content,
                    mood = mood,
                ),
            )
        }
    }

    fun onDeleteEntry() {
        val epochDay = epochDayFlow.value
        viewModelScope.launch {
            diaryRepository.deleteEntry(epochDay)
        }
    }
}
