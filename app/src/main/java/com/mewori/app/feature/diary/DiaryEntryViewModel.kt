package com.mewori.app.feature.diary

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.mewori.app.feature.widget.MeworiWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mewori.app.core.navigation.DiaryEntryRoute
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.MediaType
import com.mewori.app.domain.model.VoiceNoteItem
import com.mewori.app.domain.repository.DiaryRepository
import com.mewori.app.domain.repository.MediaAttachmentRepository
import com.mewori.app.domain.repository.VoiceNoteRepository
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
    val mediaAttachments: List<MediaAttachment> = emptyList(),
    val voiceNotes: List<VoiceNoteItem> = emptyList(),
    val hasPersistedEntry: Boolean = false,
    val defaultFontAssetName: String? = null,
    val showCornerCat: Boolean = true,
    val pageTurnSoundEnabled: Boolean = true,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DiaryEntryViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository,
    private val mediaAttachmentRepository: MediaAttachmentRepository,
    private val voiceNoteRepository: VoiceNoteRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    private val initialEpochDay = savedStateHandle.toRoute<DiaryEntryRoute>().epochDay
    private val epochDayFlow = MutableStateFlow(initialEpochDay)

    val uiState: StateFlow<DiaryEntryUiState> = epochDayFlow
        .flatMapLatest { epochDay ->
            combine(
                diaryRepository.observeEntry(epochDay),
                mediaAttachmentRepository.observeAttachments(epochDay),
                voiceNoteRepository.observeVoiceNotes(epochDay),
                userPreferencesDataStore.preferencesFlow,
            ) { persisted, allMedia, voiceNotes, prefs ->
                DiaryEntryUiState(
                    epochDay = epochDay,
                    date = LocalDate.ofEpochDay(epochDay),
                    entry = persisted ?: DiaryEntry(epochDay = epochDay),
                    mediaAttachments = allMedia.filter { it.pageIndex == DIARY_MEDIA_PAGE_INDEX },
                    voiceNotes = voiceNotes,
                    hasPersistedEntry = persisted != null,
                    defaultFontAssetName = prefs.defaultFontAssetName,
                    showCornerCat = prefs.showCornerCat,
                    pageTurnSoundEnabled = prefs.pageTurnSoundEnabled,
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
                )
            MeworiWidgetProvider.requestUpdate(appContext),
            )
        }
    }

    fun onDeleteEntry() {
        val epochDay = epochDayFlow.value
        viewModelScope.launch {
            diaryRepository.deleteEntry(epochDay)
            MeworiWidgetProvider.requestUpdate(appContext)
        }
    }

    fun onAddMedia(type: MediaType, filePath: String, thumbnailPath: String? = null) {
        val epochDay = epochDayFlow.value
        viewModelScope.launch {
            mediaAttachmentRepository.addAttachment(
                MediaAttachment(
                    epochDay = epochDay,
                    pageIndex = DIARY_MEDIA_PAGE_INDEX,
                    type = type,
                    filePath = filePath,
                    thumbnailPath = thumbnailPath,
                ),
            )
        }
    }

    fun onUpdateMediaCaption(id: Long, caption: String) {
        viewModelScope.launch {
            mediaAttachmentRepository.updateCaption(id, caption)
        }
    }

    fun onDeleteMedia(item: MediaAttachment) {
        viewModelScope.launch {
            mediaAttachmentRepository.deleteAttachment(item)
        }
    }

    fun onAddVoiceNote(title: String, filePath: String, durationMillis: Long) {
        val epochDay = epochDayFlow.value
        viewModelScope.launch {
            voiceNoteRepository.addVoiceNote(
                VoiceNoteItem(
                    epochDay = epochDay,
                    title = title,
                    filePath = filePath,
                    durationMillis = durationMillis,
                ),
            )
        }
    }

    fun onDeleteVoiceNote(item: VoiceNoteItem) {
        viewModelScope.launch {
            voiceNoteRepository.deleteVoiceNote(item)
        }
    }

    companion object {
        const val DIARY_MEDIA_PAGE_INDEX = -1
    }
}
