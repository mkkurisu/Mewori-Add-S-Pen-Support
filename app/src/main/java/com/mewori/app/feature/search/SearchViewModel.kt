package com.mewori.app.feature.search

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.R
import com.mewori.app.data.local.db.dao.DailyPageDao
import com.mewori.app.data.local.db.dao.DiaryEntryDao
import com.mewori.app.data.local.db.dao.ExtraPageDao
import com.mewori.app.data.local.db.dao.MediaAttachmentDao
import com.mewori.app.data.local.db.dao.SpecialDayDao
import com.mewori.app.data.local.db.dao.TaskDao
import com.mewori.app.data.local.db.dao.VoiceNoteDao
import com.mewori.app.domain.model.MediaType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class SearchResultType {
    DIARY,
    NOTE,
    TASK,
    EVENT,
    MEDIA,
    VOICE,
}

enum class SearchCategoryFilter(@StringRes val labelRes: Int) {
    ALL(R.string.search_filter_all),
    DIARY(R.string.search_filter_diary),
    NOTES(R.string.search_filter_notes),
    TASKS(R.string.search_filter_tasks),
    EVENTS(R.string.search_filter_events),
    MEDIA(R.string.search_filter_media),
}

data class SearchResultItem(
    val key: String,
    val epochDay: Long,
    val type: SearchResultType,
    val title: String,
    val snippet: String,
    val thumbnailPath: String? = null,
    val openInDiary: Boolean = false,
    val isVideo: Boolean = false,
)

data class SearchUiState(
    val query: String = "",
    val selectedTag: String? = null,
    val selectedCategory: SearchCategoryFilter = SearchCategoryFilter.ALL,
    val availableTags: List<String> = emptyList(),
    val results: List<SearchResultItem> = emptyList(),
)

private data class SearchQueryState(
    val query: String,
    val selectedTag: String?,
    val category: SearchCategoryFilter,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    dailyPageDao: DailyPageDao,
    diaryEntryDao: DiaryEntryDao,
    extraPageDao: ExtraPageDao,
    taskDao: TaskDao,
    specialDayDao: SpecialDayDao,
    mediaAttachmentDao: MediaAttachmentDao,
    voiceNoteDao: VoiceNoteDao,
) : ViewModel() {

    private val tagRegex = Regex("""#[\p{L}\p{N}_]+""")
    private val queryFlow = MutableStateFlow("")
    private val selectedTagFlow = MutableStateFlow<String?>(null)
    private val selectedCategoryFlow = MutableStateFlow(SearchCategoryFilter.ALL)

    val uiState: StateFlow<SearchUiState> = combine(
        combine(queryFlow, selectedTagFlow, selectedCategoryFlow, ::SearchQueryState),
        combine(dailyPageDao.observeAll(), diaryEntryDao.observeAll(), extraPageDao.observeAll(), ::Triple),
        combine(taskDao.observeAll(), specialDayDao.observeAll(), ::Pair),
        combine(mediaAttachmentDao.observeAll(), voiceNoteDao.observeAll(), ::Pair),
    ) { queryState, (pages, diaryEntries, extraPages), (tasks, specialDays), (mediaItems, voiceNotes) ->
        val allTags = linkedSetOf<String>()
        pages.forEach { p ->
            tagRegex.findAll(p.noteText).forEach { allTags += it.value }
        }
        diaryEntries.forEach { d ->
            tagRegex.findAll(d.title).forEach { allTags += it.value }
            tagRegex.findAll(d.content).forEach { allTags += it.value }
        }
        extraPages.forEach { ep ->
            tagRegex.findAll(ep.noteText).forEach { allTags += it.value }
        }
        tasks.forEach { t ->
            tagRegex.findAll(t.title).forEach { allTags += it.value }
            tagRegex.findAll(t.notes).forEach { allTags += it.value }
        }
        mediaItems.forEach { m ->
            tagRegex.findAll(m.caption).forEach { allTags += it.value }
        }
        voiceNotes.forEach { v ->
            tagRegex.findAll(v.title).forEach { allTags += it.value }
        }

        val needle = queryState.query.trim()
        val activeTag = queryState.selectedTag?.takeIf { it in allTags }
        val category = queryState.category
        val hasCriteria = needle.isNotEmpty() || activeTag != null || category != SearchCategoryFilter.ALL

        val results = mutableListOf<SearchResultItem>()
        if (hasCriteria) {
            fun matches(text: String): Boolean {
                val queryMatch = needle.isEmpty() || text.contains(needle, ignoreCase = true)
                val tagMatch = activeTag == null || text.contains(activeTag, ignoreCase = true)
                return queryMatch && tagMatch
            }

            if (category == SearchCategoryFilter.ALL || category == SearchCategoryFilter.DIARY) {
                diaryEntries.forEach { d ->
                    val combined = "${d.title} ${d.content}"
                    if (combined.isNotBlank() && matches(combined)) {
                        results += SearchResultItem(
                            key = "diary_${d.epochDay}",
                            epochDay = d.epochDay,
                            type = SearchResultType.DIARY,
                            title = d.title.ifBlank {
                                d.content.lineSequence().firstOrNull { it.isNotBlank() }?.take(60) ?: ""
                            },
                            snippet = d.content.trim().take(120),
                            openInDiary = true,
                        )
                    }
                }
            }

            if (category == SearchCategoryFilter.ALL || category == SearchCategoryFilter.NOTES) {
                pages.forEach { p ->
                    if (p.noteText.isNotBlank() && matches(p.noteText)) {
                        results += SearchResultItem(
                            key = "page_${p.epochDay}",
                            epochDay = p.epochDay,
                            type = SearchResultType.NOTE,
                            title = p.noteText.lineSequence().firstOrNull { it.isNotBlank() }?.take(60) ?: "",
                            snippet = p.noteText.trim().take(120),
                        )
                    }
                }

                extraPages.forEach { ep ->
                    if (ep.noteText.isNotBlank() && matches(ep.noteText)) {
                        results += SearchResultItem(
                            key = "extra_${ep.id}",
                            epochDay = ep.epochDay,
                            type = SearchResultType.NOTE,
                            title = ep.noteText.lineSequence().firstOrNull { it.isNotBlank() }?.take(60) ?: "",
                            snippet = ep.noteText.trim().take(120),
                        )
                    }
                }
            }

            if (category == SearchCategoryFilter.ALL || category == SearchCategoryFilter.TASKS) {
                tasks.forEach { t ->
                    val combined = "${t.title} ${t.notes}"
                    if (matches(combined)) {
                        results += SearchResultItem(
                            key = "task_${t.id}",
                            epochDay = t.epochDay,
                            type = SearchResultType.TASK,
                            title = t.title,
                            snippet = t.notes.ifBlank { t.title },
                        )
                    }
                }
            }

            if (category == SearchCategoryFilter.ALL || category == SearchCategoryFilter.EVENTS) {
                specialDays.forEach { s ->
                    val combined = "${s.title} ${s.category}"
                    if (matches(combined)) {
                        results += SearchResultItem(
                            key = "event_${s.id}",
                            epochDay = s.epochDay,
                            type = SearchResultType.EVENT,
                            title = s.title,
                            snippet = s.category,
                        )
                    }
                }
            }

            if (category == SearchCategoryFilter.ALL || category == SearchCategoryFilter.MEDIA) {
                mediaItems.forEach { m ->
                    val hasTextFilter = needle.isNotEmpty() || activeTag != null
                    val shouldInclude = if (hasTextFilter) {
                        m.caption.isNotBlank() && matches(m.caption)
                    } else {
                        true
                    }
                    if (shouldInclude) {
                        val isVideo = MediaType.fromRaw(m.mediaType) == MediaType.VIDEO
                        results += SearchResultItem(
                            key = "media_${m.id}",
                            epochDay = m.epochDay,
                            type = SearchResultType.MEDIA,
                            title = m.caption,
                            snippet = "",
                            thumbnailPath = if (isVideo) m.thumbnailPath else m.filePath,
                            openInDiary = m.pageIndex < 0,
                            isVideo = isVideo,
                        )
                    }
                }

                voiceNotes.forEach { v ->
                    if (matches(v.title)) {
                        results += SearchResultItem(
                            key = "voice_${v.id}",
                            epochDay = v.epochDay,
                            type = SearchResultType.VOICE,
                            title = v.title,
                            snippet = "",
                            openInDiary = v.pageIndex < 0,
                        )
                    }
                }
            }
        }

        SearchUiState(
            query = queryState.query,
            selectedTag = activeTag,
            selectedCategory = category,
            availableTags = allTags.toList().sorted(),
            results = results.sortedByDescending { it.epochDay },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    fun onQueryChange(newQuery: String) {
        queryFlow.value = newQuery
    }

    fun onToggleTag(tag: String) {
        selectedTagFlow.value = if (selectedTagFlow.value == tag) null else tag
    }

    fun onSelectCategory(category: SearchCategoryFilter) {
        selectedCategoryFlow.value = category
    }
}
