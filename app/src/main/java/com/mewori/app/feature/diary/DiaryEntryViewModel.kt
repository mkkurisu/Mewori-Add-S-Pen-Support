package com.mewori.app.feature.diary

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.mewori.app.feature.widget.MeworiWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mewori.app.core.navigation.DiaryEntryRoute
import com.mewori.app.core.spen.DrawingSessionReducer
import com.mewori.app.core.spen.DrawingUiState
import com.mewori.app.data.local.datastore.DiaryPaperStyle
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DailyPageInputMode
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.MediaType
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.SPenPressAction
import com.mewori.app.domain.model.SPenSettings
import com.mewori.app.domain.model.SPenWritingMode
import com.mewori.app.domain.model.StickerAsset
import com.mewori.app.domain.model.StickerSurfaceType
import com.mewori.app.domain.model.VoiceNoteItem
import com.mewori.app.domain.repository.DailyPageRepository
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
import kotlinx.coroutines.flow.update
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

data class LinkableDayItem(
    val epochDay: Long,
    val title: String,
    val snippet: String,
    val mood: DailyMood?,
    val hasDiaryEntry: Boolean,
    val hasPlannerNote: Boolean,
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
    val linkableDays: List<LinkableDayItem> = emptyList(),
    val hasPersistedEntry: Boolean = false,
    val defaultFontAssetName: String? = null,
    val diaryPaperStyle: DiaryPaperStyle = DiaryPaperStyle.LINED,
    val showCornerCat: Boolean = true,
    val pageTurnSoundEnabled: Boolean = true,
    val linkPreviewsEnabled: Boolean = true,
    val sPenSettings: SPenSettings = SPenSettings(),
    val drawingState: DrawingUiState = DrawingUiState(),
    val isLoading: Boolean = true,
) {
    val effectiveSPenWritingMode: SPenWritingMode
        get() = drawingState.effectiveWritingMode(sPenSettings)

    val effectivePalmRejection: Boolean
        get() = drawingState.effectivePalmRejection(sPenSettings)

    val effectivePressureEnabled: Boolean
        get() = drawingState.effectivePressureEnabled(sPenSettings)
}

private data class DiaryCoreBundle(
    val persisted: DiaryEntry?,
    val allMedia: List<MediaAttachment>,
    val allVoices: List<VoiceNoteItem>,
    val stickers: List<PlacedSticker>,
    val defaultFontAssetName: String?,
    val diaryPaperStyle: DiaryPaperStyle,
    val showCornerCat: Boolean,
    val pageTurnSoundEnabled: Boolean,
    val linkPreviewsEnabled: Boolean,
    val sPenSettings: SPenSettings,
)

private data class DiaryRefsBundle(
    val outgoing: List<com.mewori.app.domain.model.DiaryReference>,
    val incoming: List<com.mewori.app.domain.model.DiaryReference>,
    val allEntries: List<DiaryEntry>,
    val allPages: List<com.mewori.app.domain.model.DailyPage>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DiaryEntryViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository,
    private val dailyPageRepository: DailyPageRepository,
    private val mediaAttachmentRepository: MediaAttachmentRepository,
    private val voiceNoteRepository: VoiceNoteRepository,
    private val stickerRepository: StickerRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    private val initialEpochDay = savedStateHandle.toRoute<DiaryEntryRoute>().epochDay
    private val epochDayFlow = MutableStateFlow(initialEpochDay)
    private val drawingControlsFlow = MutableStateFlow(DrawingUiState())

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
                    linkPreviewsEnabled = prefs.linkPreviewsEnabled,
                    sPenSettings = prefs.sPenSettings,
                )
            }

            val refsFlow = combine(
                diaryRepository.observeOutgoingReferences(epochDay),
                diaryRepository.observeIncomingReferences(epochDay),
                diaryRepository.observeAllEntries(),
                dailyPageRepository.observeAllPages(),
            ) { outgoing, incoming, allEntries, allPages ->
                DiaryRefsBundle(
                    outgoing = outgoing,
                    incoming = incoming,
                    allEntries = allEntries,
                    allPages = allPages,
                )
            }

            combine(coreFlow, refsFlow, drawingControlsFlow) { core, refs, controls ->
                val entriesByDay = refs.allEntries.associateBy { it.epochDay }
                val pagesByDay = refs.allPages.associateBy { it.epochDay }

                val resolvedOutgoing = refs.outgoing.map { ref ->
                    val target = entriesByDay[ref.targetEpochDay]
                    val targetPage = pagesByDay[ref.targetEpochDay]
                    ResolvedDiaryReference(
                        id = ref.id,
                        linkedEpochDay = ref.targetEpochDay,
                        linkedTitle = target?.title.orEmpty(),
                        linkedSnippet = target?.content.orEmpty().trim().ifBlank {
                            targetPage?.noteText.orEmpty().trim()
                        }.take(100),
                        linkedMood = target?.mood ?: DailyMood.fromId(targetPage?.mood),
                        note = ref.note,
                    )
                }
                val resolvedIncoming = refs.incoming.map { ref ->
                    val source = entriesByDay[ref.sourceEpochDay]
                    val sourcePage = pagesByDay[ref.sourceEpochDay]
                    ResolvedDiaryReference(
                        id = ref.id,
                        linkedEpochDay = ref.sourceEpochDay,
                        linkedTitle = source?.title.orEmpty(),
                        linkedSnippet = source?.content.orEmpty().trim().ifBlank {
                            sourcePage?.noteText.orEmpty().trim()
                        }.take(100),
                        linkedMood = source?.mood ?: DailyMood.fromId(sourcePage?.mood),
                        note = ref.note,
                    )
                }

                val candidateDays = buildSet {
                    refs.allEntries.forEach { add(it.epochDay) }
                    refs.allPages.forEach { page ->
                        if (page.noteText.isNotBlank() || page.mood != null) {
                            add(page.epochDay)
                        }
                    }
                }
                val linkable = candidateDays
                    .filter { it != epochDay }
                    .sortedDescending()
                    .map { day ->
                        val diary = entriesByDay[day]
                        val page = pagesByDay[day]
                        LinkableDayItem(
                            epochDay = day,
                            title = diary?.title.orEmpty(),
                            snippet = diary?.content.orEmpty().trim().ifBlank {
                                page?.noteText.orEmpty().trim()
                            },
                            mood = diary?.mood ?: DailyMood.fromId(page?.mood),
                            hasDiaryEntry = diary != null,
                            hasPlannerNote = page != null && (page.noteText.isNotBlank() || page.mood != null),
                        )
                    }

                DiaryEntryUiState(
                    epochDay = epochDay,
                    date = LocalDate.ofEpochDay(epochDay),
                    entry = core.persisted ?: DiaryEntry(epochDay = epochDay),
                    mediaAttachments = core.allMedia.filter { it.pageIndex == DIARY_MEDIA_PAGE_INDEX },
                    voiceNotes = core.allVoices.filter { it.pageIndex == DIARY_MEDIA_PAGE_INDEX },
                    stickers = core.stickers,
                    outgoingReferences = resolvedOutgoing,
                    incomingReferences = resolvedIncoming,
                    linkableDays = linkable,
                    hasPersistedEntry = core.persisted != null,
                    defaultFontAssetName = core.defaultFontAssetName,
                    diaryPaperStyle = core.diaryPaperStyle,
                    showCornerCat = core.showCornerCat,
                    pageTurnSoundEnabled = core.pageTurnSoundEnabled,
                    linkPreviewsEnabled = core.linkPreviewsEnabled,
                    sPenSettings = core.sPenSettings,
                    drawingState = controls.copy(strokes = core.persisted?.strokes.orEmpty()),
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
        drawingControlsFlow.update { it.copy(undoStack = emptyList(), redoStack = emptyList()) }
    }

    fun onNextDay() {
        epochDayFlow.value = epochDayFlow.value + 1L
        drawingControlsFlow.update { it.copy(undoStack = emptyList(), redoStack = emptyList()) }
    }

    fun onNavigateToDay(targetEpochDay: Long) {
        epochDayFlow.value = targetEpochDay
        drawingControlsFlow.update { it.copy(undoStack = emptyList(), redoStack = emptyList()) }
    }

    fun onInputModeChange(mode: DailyPageInputMode) {
        drawingControlsFlow.update { DrawingSessionReducer.setInputMode(it, mode) }
    }

    fun onSelectPenTool(tool: PenToolType) {
        drawingControlsFlow.update { DrawingSessionReducer.selectTool(it, tool) }
    }

    fun onSelectPenColor(colorArgb: Long) {
        drawingControlsFlow.update { DrawingSessionReducer.selectColor(it, colorArgb) }
    }

    fun onCustomizePenColor(index: Int, colorArgb: Long) {
        viewModelScope.launch {
            userPreferencesDataStore.setCustomPenColor(index, colorArgb)
        }
        drawingControlsFlow.update { DrawingSessionReducer.selectColor(it, colorArgb) }
    }

    fun onPenWidthChange(widthDp: Float) {
        drawingControlsFlow.update { DrawingSessionReducer.setActiveWidth(it, widthDp) }
    }

    fun onToggleEraseWholeStroke(enabled: Boolean) {
        drawingControlsFlow.update { it.copy(eraseWholeStroke = enabled) }
    }

    fun onScreenSPenWritingModeChange(mode: SPenWritingMode) {
        drawingControlsFlow.update { it.copy(writingModeOverride = mode) }
    }

    fun onScreenSPenPalmRejectionChange(enabled: Boolean) {
        drawingControlsFlow.update { it.copy(palmRejectionOverride = enabled) }
    }

    fun onScreenSPenPressureChange(enabled: Boolean) {
        drawingControlsFlow.update { it.copy(pressureEnabledOverride = enabled) }
    }

    fun onSPenHoldStart() {
        val action = uiState.value.sPenSettings.holdAction
        drawingControlsFlow.update { DrawingSessionReducer.applyHoldStart(it, action) }
    }

    fun onSPenHoldEnd() {
        drawingControlsFlow.update { DrawingSessionReducer.applyHoldEnd(it) }
    }

    fun onSPenSinglePress() {
        onSPenPressAction(uiState.value.sPenSettings.singlePressAction)
    }

    fun onSPenDoublePress() {
        onSPenPressAction(uiState.value.sPenSettings.doublePressAction)
    }

    private fun onSPenPressAction(action: SPenPressAction) {
        when (action) {
            SPenPressAction.UNDO -> onUndoStroke()
            SPenPressAction.REDO -> onRedoStroke()
            else -> {
                val settings = uiState.value.sPenSettings
                drawingControlsFlow.update {
                    DrawingSessionReducer.applyNonHistoryPressAction(it, action, settings)
                }
            }
        }
    }

    private fun persistStrokes(strokes: List<DrawingStroke>) {
        val epochDay = epochDayFlow.value
        viewModelScope.launch {
            diaryRepository.saveStrokes(epochDay, strokes)
        }
    }

    fun onStrokeCompleted(stroke: DrawingStroke) {
        val previous = uiState.value.drawingState.strokes
        val updated = previous + stroke
        drawingControlsFlow.update {
            it.copy(
                undoStack = (it.undoStack + listOf(previous)).takeLast(50),
                redoStack = emptyList(),
            )
        }
        persistStrokes(updated)
    }

    fun onEraseWholeStrokes(strokeIds: Set<Long>) {
        if (strokeIds.isEmpty()) return
        val previous = uiState.value.drawingState.strokes
        val remaining = previous.filterNot { it.id in strokeIds }
        if (remaining.size == previous.size) return
        drawingControlsFlow.update {
            it.copy(
                undoStack = (it.undoStack + listOf(previous)).takeLast(50),
                redoStack = emptyList(),
            )
        }
        persistStrokes(remaining)
    }

    fun onUndoStroke() {
        val undoStack = drawingControlsFlow.value.undoStack
        if (undoStack.isEmpty()) return
        val currentStrokes = uiState.value.drawingState.strokes
        val restored = undoStack.last()
        drawingControlsFlow.update {
            it.copy(
                undoStack = undoStack.dropLast(1),
                redoStack = (it.redoStack + listOf(currentStrokes)).takeLast(50),
            )
        }
        persistStrokes(restored)
    }

    fun onRedoStroke() {
        val redoStack = drawingControlsFlow.value.redoStack
        if (redoStack.isEmpty()) return
        val currentStrokes = uiState.value.drawingState.strokes
        val restored = redoStack.last()
        drawingControlsFlow.update {
            it.copy(
                undoStack = (it.undoStack + listOf(currentStrokes)).takeLast(50),
                redoStack = redoStack.dropLast(1),
            )
        }
        persistStrokes(restored)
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

    fun onSaveEntry(
        title: String,
        content: String,
        mood: DailyMood?,
        targetEpochDay: Long = epochDayFlow.value,
    ) {
        viewModelScope.launch {
            diaryRepository.saveEntry(
                DiaryEntry(
                    epochDay = targetEpochDay,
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
        val currentState = uiState.value
        viewModelScope.launch {
            diaryRepository.deleteEntry(epochDay)
            mediaAttachmentRepository.deleteAttachmentsForPage(epochDay, DIARY_MEDIA_PAGE_INDEX)
            stickerRepository.deleteStickersForPage(
                epochDay = epochDay,
                pageIndex = DIARY_MEDIA_PAGE_INDEX,
                surfaceType = StickerSurfaceType.DIARY,
            )
            currentState.voiceNotes.forEach { voice ->
                voiceNoteRepository.deleteVoiceNote(voice)
            }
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
                    normalizedX = 0.78f,
                    normalizedY = 0.34f,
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
