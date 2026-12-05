package com.mewori.app.domain.model

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class SpecialDayRepeat(@androidx.annotation.StringRes val labelRes: Int) {
    NONE(com.mewori.app.R.string.repeat_none),
    DAILY(com.mewori.app.R.string.repeat_daily),
    WEEKLY(com.mewori.app.R.string.repeat_weekly),
    MONTHLY(com.mewori.app.R.string.repeat_monthly),
    YEARLY(com.mewori.app.R.string.repeat_yearly),
}

data class SpecialDay(
    val id: Long = 0L,
    val epochDay: Long,
    val title: String,
    val categoryLabel: String = "Özel Gün",
    val repeatRule: SpecialDayRepeat = SpecialDayRepeat.NONE,
    val remindMe: Boolean = true,
    val remindDaysBefore: Int = 3,
    val remindHour: Int = 9,
    val remindMinute: Int = 0,
    val colorArgb: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val baseDate: LocalDate
        get() = LocalDate.ofEpochDay(epochDay)

    fun occursOn(date: LocalDate): Boolean {
        val start = baseDate
        if (date.isBefore(start)) return false
        return when (repeatRule) {
            SpecialDayRepeat.NONE -> date == start
            SpecialDayRepeat.DAILY -> true
            SpecialDayRepeat.WEEKLY -> date.dayOfWeek == start.dayOfWeek
            SpecialDayRepeat.MONTHLY -> {
                val targetDay = minOf(start.dayOfMonth, date.lengthOfMonth())
                date.dayOfMonth == targetDay
            }
            SpecialDayRepeat.YEARLY -> {
                if (date.month != start.month) return false
                val targetDay = minOf(start.dayOfMonth, date.lengthOfMonth())
                date.dayOfMonth == targetDay
            }
        }
    }

    fun nextOccurrenceOnOrAfter(fromDate: LocalDate): LocalDate? {
        val start = baseDate
        if (!start.isBefore(fromDate)) return start
        return when (repeatRule) {
            SpecialDayRepeat.NONE -> null
            SpecialDayRepeat.DAILY -> fromDate
            SpecialDayRepeat.WEEKLY -> {
                val daysBetween = ChronoUnit.DAYS.between(start, fromDate)
                val remainder = (daysBetween % 7L).toInt()
                if (remainder == 0) fromDate else fromDate.plusDays((7 - remainder).toLong())
            }
            SpecialDayRepeat.MONTHLY -> {
                var ym = YearMonth.from(fromDate)
                var candidate = ym.atDay(minOf(start.dayOfMonth, ym.lengthOfMonth()))
                if (candidate.isBefore(fromDate)) {
                    ym = ym.plusMonths(1)
                    candidate = ym.atDay(minOf(start.dayOfMonth, ym.lengthOfMonth()))
                }
                candidate
            }
            SpecialDayRepeat.YEARLY -> {
                var year = fromDate.year
                var ym = YearMonth.of(year, start.month)
                var candidate = ym.atDay(minOf(start.dayOfMonth, ym.lengthOfMonth()))
                if (candidate.isBefore(fromDate)) {
                    year += 1
                    ym = YearMonth.of(year, start.month)
                    candidate = ym.atDay(minOf(start.dayOfMonth, ym.lengthOfMonth()))
                }
                candidate
            }
        }
    }

    fun occurrencesInRange(startDate: LocalDate, endDate: LocalDate): List<LocalDate> {
        if (endDate.isBefore(startDate)) return emptyList()
        val result = mutableListOf<LocalDate>()
        var cursor = nextOccurrenceOnOrAfter(startDate)
        while (cursor != null && !cursor.isAfter(endDate)) {
            result += cursor
            cursor = if (repeatRule == SpecialDayRepeat.NONE) {
                null
            } else {
                nextOccurrenceOnOrAfter(cursor.plusDays(1))
            }
        }
        return result
    }

    fun daysRemainingFrom(today: LocalDate = LocalDate.now()): Long {
        val next = nextOccurrenceOnOrAfter(today)
        return if (next != null) {
            next.toEpochDay() - today.toEpochDay()
        } else {
            epochDay - today.toEpochDay()
        }
    }
}
