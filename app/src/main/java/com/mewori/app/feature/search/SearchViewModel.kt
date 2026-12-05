package com.mewori.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mewori.app.data.local.db.dao.DailyPageDao
import com.mewori.app.data.local.db.dao.DiaryEntryDao
import com.mewori.app.data.local.db.dao.ExtraPageDao
import com.mewori.app.data.local.db.dao.SpecialDayDao
import com.mewori.app.data.local.db.dao.TaskDao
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
}

data class SearchResultItem(
    val key: String,
    val epochDay: Long,
    val type: SearchResultType,
    val title: String,
    val snippet: String,
)

data class SearchUiState(
    val query: String = "",
    val selectedTag: String? = null,
    val availableTags: List<String> = emptyList(),
    val results: List<SearchResultItem> = emptyList(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    dailyPageDao: DailyPageDao,
    diaryEntryDao: DiaryEntryDao,
    extraPageDao: ExtraPageDao,
    taskDao: TaskDao,
    specialDayDao: SpecialDayDao,
) : ViewModel() {

    private val tagRegex = Regex("""#[\p{L}\p{N}_]+""")
    private val queryFlow = MutableStateFlow("")
    private val selectedTagFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SearchUiState> = combine(
        combine(queryFlow, selectedTagFlow, ::Pair),
        combine(dailyPageDao.observeAll(), diaryEntryDao.observeAll(), ::Pair),
        extraPageDao.observeAll(),
        taskDao.observeAll(),
        specialDayDao.observeAll(),
    ) { (rawQuery, selectedTag), (pages, diaryEntries), extraPages, tasks, specialDays ->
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

        val needle = rawQuery.trim()
        val activeTag = selectedTag?.takeIf { it in allTags }

        val results = mutableListOf<SearchResultItem>()
        if (needle.isNotEmpty() || activeTag != null) {
            fun matches(text: String): Boolean {
                val queryMatch = needle.isEmpty() || text.contains(needle, ignoreCase = true)
                val tagMatch = activeTag == null || text.contains(activeTag, ignoreCase = true)
                return queryMatch && tagMatch
            }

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
                    )
                }
            }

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

        SearchUiState(
            query = rawQuery,
            selectedTag = activeTag,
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
}
