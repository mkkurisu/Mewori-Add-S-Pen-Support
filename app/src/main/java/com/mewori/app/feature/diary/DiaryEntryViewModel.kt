package com.mewori.app.feature.diary

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.mewori.app.feature.widget.MeworiWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mewori.app.core.navigation.DiaryEntryRoute
import com.mewori.app.data.local.datastore.DiaryPaperStyle
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.MediaType
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.StickerAsset
import com.mewori.app.domain.model.StickerSurfaceType
import com.mewori.app.domain.model.VoiceNoteItem
import com.mewori.app.domain.repository.DiaryRepository
import com.mewori.app.domain.repository.MediaAttachmentRepository
import com.mewori.app.domain.repository.StickerRepository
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

data class ResolvedDiaryReference(
    val id: Long,
    val linkedEpochDay: Long,
    val linkedTitle: String,
    val linkedSnippet: String,
    val linkedMood: DailyMood?,
    val note: String,
)

data class DiaryEntryUiState(
    val epochDay: Long = LocalDate.now().toEpochDay(),
    val date: LocalDate = LocalDate.now(),
    val entry: DiaryEntry = DiaryEntry(epochDay = LocalDate.now().toEpochDay()),
    val mediaAttachments: List<MediaAttachment> = emptyList(),
    val voiceNotes: List<VoiceNoteItem> = emptyList(),
    val stickers: List<PlacedSticker> = emptyList(),
    val outgoingReferences: List<ResolvedDiaryReference> = emptyList(),
    val incomingReferences: List<ResolvedDiaryReference> = emptyList(),
    val linkableEntries: List<DiaryEntry> = emptyList(),
    val hasPersistedEntry: Boolean = false,
    val defaultFontAssetName: String? = null,
    val diaryPaperStyle: DiaryPaperStyle = DiaryPaperStyle.LINED,
    val showCornerCat: Boolean = true,
    val pageTurnSoundEnabled: Boolean = true,
    val isLoading: Boolean = true,
)

private data class DiaryCoreBundle(
    val persisted: DiaryEntry?,
    val allMedia: List<MediaAttachment>,
    val allVoices: List<VoiceNoteItem>,
    val stickers: List<PlacedSticker>,
    val defaultFontAssetName: String?,
    val diaryPaperStyle: DiaryPaperStyle,
    val showCornerCat: Boolean,
    val pageTurnSoundEnabled: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DiaryEntryViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository,
    private val mediaAttachmentRepository: MediaAttachmentRepository,
    private val voiceNoteRepository: VoiceNoteRepository,
    private val stickerRepository: StickerRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    private val initialEpochDay = savedStateHandle.toRoute<DiaryEntryRoute>().epochDay
    private val epochDayFlow = MutableStateFlow(initialEpochDay)

    val uiState: StateFlow<DiaryEntryUiState> = epochDayFlow
        .flatMapLatest { epochDay ->
            val coreFlow = combine(
                diaryRepository.observeEntry(epochDay),
                mediaAttachmentRepository.observeAttachments(epochDay),
                voiceNoteRepository.observeVoiceNotes(epochDay),
                stickerRepository.observeStickers(epochDay, StickerSurfaceType.DIARY),
                userPreferencesDataStore.preferencesFlow,
            ) { persisted, allMedia, allVoices, diaryStickers, prefs ->
                DiaryCoreBundle(
                    persisted = persisted,
                    allMedia = allMedia,
                    allVoices = allVoices,
                    stickers = diaryStickers,
                    defaultFontAssetName = prefs.defaultFontAssetName,
                    diaryPaperStyle = prefs.diaryPaperStyle,
                    showCornerCat = prefs.showCornerCat,
                    pageTurnSoundEnabled = prefs.pageTurnSoundEnabled,
                )
            }

            val refsFlow = combine(
                diaryRepository.observeOutgoingReferences(epochDay),
                diaryRepository.observeIncomingReferences(epochDay),
                diaryRepository.observeAllEntries(),
            ) { outgoing, incoming, allEntries ->
                Triple(outgoing, incoming, allEntries)
            }

            combine(coreFlow, refsFlow) { core, (outgoing, incoming, allEntries) ->
                val entriesByDay = allEntries.associateBy { it.epochDay }
                val resolvedOutgoing = outgoing.map { ref ->
                    val target = entriesByDay[ref.targetEpochDay]
                    ResolvedDiaryReference(
                        id = ref.id,
                        linkedEpochDay = ref.targetEpochDay,
                        linkedTitle = target?.title.orEmpty(),
                        linkedSnippet = target?.content.orEmpty().trim().take(100),
                        linkedMood = target?.mood,
                        note = ref.note,
                    )
                }
                val resolvedIncoming = incoming.map { ref ->
                    val source = entriesByDay[ref.sourceEpochDay]
                    ResolvedDiaryReference(
                        id = ref.id,
                        linkedEpochDay = ref.sourceEpochDay,
                        linkedTitle = source?.title.orEmpty(),
                        linkedSnippet = source?.content.orEmpty().trim().take(100),
                        linkedMood = source?.mood,
                        note = ref.note,
                    )
                }
                val linkable = allEntries
                    .filter { it.epochDay != epochDay }
                    .sortedByDescending { it.epochDay }

                DiaryEntryUiState(
                    epochDay = epochDay,
                    date = LocalDate.ofEpochDay(epochDay),
                    entry = core.persisted ?: DiaryEntry(epochDay = epochDay),
                    mediaAttachments = core.allMedia.filter { it.pageIndex == DIARY_MEDIA_PAGE_INDEX },
                    voiceNotes = core.allVoices.filter { it.pageIndex == DIARY_MEDIA_PAGE_INDEX },
                    stickers = core.stickers,
                    outgoingReferences = resolvedOutgoing,
                    incomingReferences = resolvedIncoming,
                    linkableEntries = linkable,
                    hasPersistedEntry = core.persisted != null,
                    defaultFontAssetName = core.defaultFontAssetName,
                    diaryPaperStyle = core.diaryPaperStyle,
                    showCornerCat = core.showCornerCat,
                    pageTurnSoundEnabled = core.pageTurnSoundEnabled,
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

    fun onNavigateToDay(targetEpochDay: Long) {
        epochDayFlow.value = targetEpochDay
    }

    fun onAddReference(targetEpochDay: Long, note: String) {
        val sourceEpochDay = epochDayFlow.value
        if (targetEpochDay == sourceEpochDay) return
        viewModelScope.launch {
            diaryRepository.addReference(
                sourceEpochDay = sourceEpochDay,
                targetEpochDay = targetEpochDay,
                note = note.trim(),
            )
        }
    }

    fun onDeleteReference(id: Long) {
        viewModelScope.launch {
            diaryRepository.deleteReference(id)
        }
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
            MeworiWidgetProvider.requestUpdate(appContext)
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
                    pageIndex = DIARY_MEDIA_PAGE_INDEX,
                    title = title,
                    filePath = filePath,
                    durationMillis = durationMillis,
                ),
            )
        }
    }

    fun onDiaryPaperStyleChange(style: DiaryPaperStyle) {
        viewModelScope.launch {
            userPreferencesDataStore.setDiaryPaperStyle(style)
        }
    }

    fun onAddSticker(asset: StickerAsset) {
        val epochDay = epochDayFlow.value
        viewModelScope.launch {
            stickerRepository.saveSticker(
                PlacedSticker(
                    epochDay = epochDay,
                    pageIndex = DIARY_MEDIA_PAGE_INDEX,
                    surfaceType = StickerSurfaceType.DIARY,
                    stickerId = asset.id,
                    normalizedX = 0.72f,
                    normalizedY = 0.55f,
                    scale = 1.0f,
                    rotationDegrees = 0f,
                    flipX = false,
                ),
            )
        }
    }

    fun onUpdateStickerTransform(sticker: PlacedSticker) {
        viewModelScope.launch {
            stickerRepository.saveSticker(sticker.copy(surfaceType = StickerSurfaceType.DIARY))
        }
    }

    fun onDeleteSticker(id: Long) {
        viewModelScope.launch {
            stickerRepository.deleteSticker(id)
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
