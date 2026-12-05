package com.mewori.app.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class DiaryFeedUiState(
    val todayEpochDay: Long = LocalDate.now().toEpochDay(),
    val selectedMoodFilter: DailyMood? = null,
    val entries: List<DiaryEntry> = emptyList(),
    val moodCounts: Map<DailyMood, Int> = emptyMap(),
)

@HiltViewModel
class DiaryViewModel @Inject constructor(
    diaryRepository: DiaryRepository,
) : ViewModel() {

    private val moodFilterFlow = MutableStateFlow<DailyMood?>(null)

    val uiState: StateFlow<DiaryFeedUiState> = combine(
        diaryRepository.observeAllEntries(),
        moodFilterFlow,
    ) { allEntries, selectedMood ->
        val filtered = if (selectedMood == null) {
            allEntries
        } else {
            allEntries.filter { it.mood == selectedMood }
        }
        val counts = allEntries
            .mapNotNull { it.mood }
            .groupingBy { it }
            .eachCount()

        DiaryFeedUiState(
            todayEpochDay = LocalDate.now().toEpochDay(),
            selectedMoodFilter = selectedMood,
            entries = filtered,
            moodCounts = counts,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiaryFeedUiState(),
    )

    fun onToggleMoodFilter(mood: DailyMood?) {
        moodFilterFlow.value = if (moodFilterFlow.value == mood) null else mood
    }
}
