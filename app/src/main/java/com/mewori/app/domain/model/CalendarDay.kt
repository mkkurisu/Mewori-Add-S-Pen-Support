package com.mewori.app.domain.model

import java.time.LocalDate
import java.time.YearMonth

data class CalendarDay(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hasContent: Boolean,
    val hasSpecialDay: Boolean = false,
    val isPeriodDay: Boolean = false,
    val isPredictedPeriodDay: Boolean = false,
    val isFertileDay: Boolean = false,
    val mood: DailyMood? = null,
)

data class CalendarMonthData(
    val yearMonth: YearMonth,
    val days: List<CalendarDay>,
    val weekStartsOnMonday: Boolean,
)
