package com.mewori.app.feature.gallery

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.R
import com.mewori.app.domain.model.MediaAttachment
import com.mewori.app.domain.model.MediaType
import com.mewori.app.domain.model.VoiceNoteItem
import com.mewori.app.domain.repository.MediaAttachmentRepository
import com.mewori.app.domain.repository.VoiceNoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MediaGalleryFilter(@StringRes val labelRes: Int) {
    ALL(R.string.gallery_filter_all),
    PHOTOS(R.string.gallery_filter_photos),
    VIDEOS(R.string.gallery_filter_videos),
    AUDIO(R.string.gallery_filter_audio),
}

data class MediaGalleryUiState(
    val selectedFilter: MediaGalleryFilter = MediaGalleryFilter.ALL,
    val mediaItems: List<MediaAttachment> = emptyList(),
    val voiceNotes: List<VoiceNoteItem> = emptyList(),
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val audioCount: Int = 0,
) {
    val isEmpty: Boolean
        get() = mediaItems.isEmpty() && voiceNotes.isEmpty()
}

@HiltViewModel
class MediaGalleryViewModel @Inject constructor(
    private val mediaAttachmentRepository: MediaAttachmentRepository,
    private val voiceNoteRepository: VoiceNoteRepository,
) : ViewModel() {

    private val filterFlow = MutableStateFlow(MediaGalleryFilter.ALL)

    val uiState: StateFlow<MediaGalleryUiState> = combine(
        mediaAttachmentRepository.observeAllAttachments(),
        voiceNoteRepository.observeAllVoiceNotes(),
        filterFlow,
    ) { allMedia, allVoices, filter ->
        val photos = allMedia.filter { it.type == MediaType.PHOTO }
        val videos = allMedia.filter { it.type == MediaType.VIDEO }

        val visibleMedia = when (filter) {
            MediaGalleryFilter.ALL -> allMedia
            MediaGalleryFilter.PHOTOS -> photos
            MediaGalleryFilter.VIDEOS -> videos
            MediaGalleryFilter.AUDIO -> emptyList()
        }
        val visibleVoices = when (filter) {
            MediaGalleryFilter.ALL,
            MediaGalleryFilter.AUDIO,
            -> allVoices
            MediaGalleryFilter.PHOTOS,
            MediaGalleryFilter.VIDEOS,
            -> emptyList()
        }

        MediaGalleryUiState(
            selectedFilter = filter,
            mediaItems = visibleMedia,
            voiceNotes = visibleVoices,
            photoCount = photos.size,
            videoCount = videos.size,
            audioCount = allVoices.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MediaGalleryUiState(),
    )

    fun onSelectFilter(filter: MediaGalleryFilter) {
        filterFlow.value = filter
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

    fun onDeleteVoiceNote(item: VoiceNoteItem) {
        viewModelScope.launch {
            voiceNoteRepository.deleteVoiceNote(item)
        }
    }
}
