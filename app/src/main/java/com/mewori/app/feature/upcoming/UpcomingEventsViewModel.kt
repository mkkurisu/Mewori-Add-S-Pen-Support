package com.mewori.app.feature.upcoming

import android.content.Context
import androidx.lifecycle.ViewModel
import com.mewori.app.R
import com.mewori.app.feature.widget.MeworiWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.viewModelScope
import com.mewori.app.core.alarm.AlarmScheduler
import com.mewori.app.core.util.CycleCalculator
import com.mewori.app.core.util.CyclePeriodWindow
import com.mewori.app.core.util.CycleStatus
import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.repository.SpecialDayRepository
import com.mewori.app.feature.dailypage.SpecialDayEditorState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface UpcomingTimelineItem {
    val sortEpochDay: Long

    data class PlannedEvent(
        val specialDay: SpecialDay,
        override val sortEpochDay: Long,
    ) : UpcomingTimelineItem

    data class PredictedCycle(
        val window: CyclePeriodWindow,
        override val sortEpochDay: Long = window.startEpochDay,
    ) : UpcomingTimelineItem
}

data class UpcomingEventsUiState(
    val today: LocalDate = LocalDate.now(),
    val timelineItems: List<UpcomingTimelineItem> = emptyList(),
    val cycleTrackingEnabled: Boolean = false,
    val lastPeriodStartEpochDay: Long? = null,
    val cycleLengthDays: Int = 28,
    val periodDurationDays: Int = 5,
    val cycleStatus: CycleStatus? = null,
    val editorEpochDay: Long = LocalDate.now().toEpochDay(),
    val editorState: SpecialDayEditorState = SpecialDayEditorState(),
    val pageTurnSoundEnabled: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class UpcomingEventsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val specialDayRepository: SpecialDayRepository,
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val alarmScheduler: AlarmScheduler,
) : ViewModel() {

    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val editorEpochDayFlow = MutableStateFlow(LocalDate.now().toEpochDay())
    private val editorStateFlow = MutableStateFlow(SpecialDayEditorState())

    val uiState: StateFlow<UpcomingEventsUiState> = todayFlow.flatMapLatest { today ->
        combine(
            specialDayRepository.observeUpcoming(fromEpochDay = today.toEpochDay(), limit = 200),
            userPreferencesDataStore.preferencesFlow,
            editorEpochDayFlow,
            editorStateFlow,
        ) { upcomingEvents, prefs, editorEpochDay, editorState ->
        val eventItems = upcomingEvents.map { event ->
            val nextDate = event.nextOccurrenceOnOrAfter(today) ?: LocalDate.ofEpochDay(event.epochDay)
            UpcomingTimelineItem.PlannedEvent(
                specialDay = event,
                sortEpochDay = nextDate.toEpochDay(),
            )
        }

        val cycleItems = if (prefs.cycleTrackingEnabled) {
            CycleCalculator.upcomingPredictedWindows(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                cycleLengthDays = prefs.cycleLengthDays,
                periodDurationDays = prefs.periodDurationDays,
                fromDate = today,
                count = 3,
            ).map { window -> UpcomingTimelineItem.PredictedCycle(window = window) }
        } else {
            emptyList()
        }

        val cycleStatus = if (prefs.cycleTrackingEnabled) {
            CycleCalculator.currentStatus(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                cycleLengthDays = prefs.cycleLengthDays,
                periodDurationDays = prefs.periodDurationDays,
                today = today,
            )
        } else {
            null
        }

        UpcomingEventsUiState(
            today = today,
            timelineItems = (eventItems + cycleItems).sortedBy { it.sortEpochDay },
            cycleTrackingEnabled = prefs.cycleTrackingEnabled,
            lastPeriodStartEpochDay = prefs.lastPeriodStartEpochDay,
            cycleLengthDays = prefs.cycleLengthDays,
            periodDurationDays = prefs.periodDurationDays,
            cycleStatus = cycleStatus,
            editorEpochDay = editorEpochDay,
            editorState = editorState,
            pageTurnSoundEnabled = prefs.pageTurnSoundEnabled,
        )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UpcomingEventsUiState(),
    )

    fun onRefreshToday() {
        todayFlow.value = LocalDate.now()
    }

    fun onOpenNewEventEditor() {
        editorEpochDayFlow.value = LocalDate.now().toEpochDay()
        editorStateFlow.value = SpecialDayEditorState(isVisible = true)
    }

    fun onOpenEditEventEditor(specialDay: SpecialDay) {
        editorEpochDayFlow.value = specialDay.epochDay
        editorStateFlow.value = SpecialDayEditorState(
            isVisible = true,
            editingId = specialDay.id,
            title = specialDay.title,
            categoryLabel = specialDay.categoryLabel,
            repeatRule = specialDay.repeatRule,
            repeatDaysMask = specialDay.repeatDaysMask,
            remindMe = specialDay.remindMe,
            remindDaysBefore = specialDay.remindDaysBefore,
            remindHour = specialDay.remindHour,
            remindMinute = specialDay.remindMinute,
            colorArgb = specialDay.colorArgb,
            titleError = false,
        )
    }

    fun onDismissEditor() {
        editorStateFlow.value = SpecialDayEditorState()
    }

    fun onEditorEpochDayChange(epochDay: Long) {
        editorEpochDayFlow.value = epochDay
    }

    fun onEditorTitleChange(title: String) {
        editorStateFlow.update { it.copy(title = title, titleError = false) }
    }

    fun onEditorCategoryChange(label: String) {
        editorStateFlow.update { it.copy(categoryLabel = label) }
    }

    fun onEditorRepeatChange(repeat: SpecialDayRepeat) {
        val defaultBit = SpecialDay.bitFor(LocalDate.ofEpochDay(editorEpochDayFlow.value).dayOfWeek)
        editorStateFlow.update { current ->
            val nextMask = when (repeat) {
                SpecialDayRepeat.WEEKLY -> if (current.repeatDaysMask != 0) current.repeatDaysMask else defaultBit
                SpecialDayRepeat.WEEKDAYS -> SpecialDay.MASK_WEEKDAYS
                SpecialDayRepeat.WEEKENDS -> SpecialDay.MASK_WEEKENDS
                else -> 0
            }
            current.copy(repeatRule = repeat, repeatDaysMask = nextMask)
        }
    }

    fun onEditorToggleRepeatDay(dayBit: Int) {
        editorStateFlow.update { current ->
            val toggled = current.repeatDaysMask xor dayBit
            if (toggled == 0) current else current.copy(repeatDaysMask = toggled)
        }
    }

    fun onEditorRemindMeChange(remindMe: Boolean) {
        editorStateFlow.update { it.copy(remindMe = remindMe) }
    }

    fun onEditorDaysBeforeChange(days: Int) {
        editorStateFlow.update { it.copy(remindDaysBefore = days) }
    }

    fun onEditorRemindTimeChange(hour: Int, minute: Int) {
        editorStateFlow.update { it.copy(remindHour = hour, remindMinute = minute) }
    }

    fun onEditorColorChange(colorArgb: Long?) {
        editorStateFlow.update { it.copy(colorArgb = colorArgb) }
    }

    fun onSaveEvent() {
        val current = editorStateFlow.value
        val trimmedTitle = current.title.trim()
        if (trimmedTitle.isEmpty()) {
            editorStateFlow.update { it.copy(titleError = true) }
            return
        }
        val cleanCategory = current.categoryLabel.trim().ifEmpty { appContext.getString(R.string.special_day_default_category) }
        val epochDay = editorEpochDayFlow.value

        viewModelScope.launch {
            val existing = current.editingId?.let { specialDayRepository.getById(it) }
            val toSave = if (existing != null) {
                existing.copy(
                    epochDay = epochDay,
                    title = trimmedTitle,
                    categoryLabel = cleanCategory,
                    repeatRule = current.repeatRule,
                    repeatDaysMask = if (current.repeatRule == SpecialDayRepeat.WEEKLY) current.repeatDaysMask else 0,
                    remindMe = current.remindMe,
                    remindDaysBefore = current.remindDaysBefore,
                    remindHour = current.remindHour,
                    remindMinute = current.remindMinute,
                    colorArgb = current.colorArgb,
                )
            } else {
                SpecialDay(
                    epochDay = epochDay,
                    title = trimmedTitle,
                    categoryLabel = cleanCategory,
                    repeatRule = current.repeatRule,
                    repeatDaysMask = if (current.repeatRule == SpecialDayRepeat.WEEKLY) current.repeatDaysMask else 0,
                    remindMe = current.remindMe,
                    remindDaysBefore = current.remindDaysBefore,
                    remindHour = current.remindHour,
                    remindMinute = current.remindMinute,
                    colorArgb = current.colorArgb,
                )
            }
            val savedId = specialDayRepository.save(toSave)
            val effectiveId = if (toSave.id != 0L) toSave.id else savedId
            alarmScheduler.scheduleSpecialDayReminders(toSave.copy(id = effectiveId))
            editorStateFlow.value = SpecialDayEditorState()
            MeworiWidgetProvider.requestUpdate(appContext)
        }
    }

    fun onDeleteEvent(id: Long) {
        viewModelScope.launch {
            alarmScheduler.cancelSpecialDayReminders(id)
            specialDayRepository.delete(id)
            MeworiWidgetProvider.requestUpdate(appContext)
        }
    }

    fun onSetLastPeriodStart(epochDay: Long) {
        viewModelScope.launch {
            userPreferencesDataStore.setLastPeriodStartEpochDay(epochDay)
            MeworiWidgetProvider.requestUpdate(appContext)
        }
    }

    fun onSetCycleLength(days: Int) {
        viewModelScope.launch {
            userPreferencesDataStore.setCycleLengthDays(days)
            MeworiWidgetProvider.requestUpdate(appContext)
        }
    }

    fun onSetPeriodDuration(days: Int) {
        viewModelScope.launch {
            userPreferencesDataStore.setPeriodDurationDays(days)
            MeworiWidgetProvider.requestUpdate(appContext)
        }
    }
}
