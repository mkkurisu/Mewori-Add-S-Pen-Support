package com.mewori.app.core.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CyclePeriodWindow(
    val startEpochDay: Long,
    val endEpochDay: Long,
    val isPredicted: Boolean,
) {
    fun daysRemainingFrom(today: LocalDate): Long {
        return ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(startEpochDay))
    }
}

object CycleCalculator {

    fun loggedPeriodEpochDays(
        lastStartEpochDay: Long?,
        periodDurationDays: Int,
    ): Set<Long> {
        if (lastStartEpochDay == null) return emptySet()
        val duration = periodDurationDays.coerceIn(2, 10)
        return (0L until duration.toLong()).map { lastStartEpochDay + it }.toSet()
    }

    fun predictedPeriodEpochDaysInRange(
        lastStartEpochDay: Long?,
        cycleLengthDays: Int,
        periodDurationDays: Int,
        rangeStartEpochDay: Long,
        rangeEndEpochDay: Long,
    ): Set<Long> {
        if (lastStartEpochDay == null) return emptySet()
        val cycleLen = cycleLengthDays.coerceIn(21, 45).toLong()
        val duration = periodDurationDays.coerceIn(2, 10).toLong()
        val result = mutableSetOf<Long>()

        var nextStart = lastStartEpochDay + cycleLen
        var guard = 0
        while (nextStart <= rangeEndEpochDay && guard < 120) {
            val end = nextStart + duration - 1L
            if (end >= rangeStartEpochDay) {
                for (day in nextStart..end) {
                    if (day in rangeStartEpochDay..rangeEndEpochDay) {
                        result += day
                    }
                }
            }
            nextStart += cycleLen
            guard++
        }
        return result
    }

    fun upcomingPredictedWindows(
        lastStartEpochDay: Long?,
        cycleLengthDays: Int,
        periodDurationDays: Int,
        fromDate: LocalDate,
        count: Int = 3,
    ): List<CyclePeriodWindow> {
        if (lastStartEpochDay == null) return emptyList()
        val cycleLen = cycleLengthDays.coerceIn(21, 45).toLong()
        val duration = periodDurationDays.coerceIn(2, 10).toLong()
        val fromEpoch = fromDate.toEpochDay()

        var nextStart = lastStartEpochDay + cycleLen
        var guard = 0
        while (nextStart + duration - 1L < fromEpoch && guard < 120) {
            nextStart += cycleLen
            guard++
        }

        val windows = mutableListOf<CyclePeriodWindow>()
        repeat(count) {
            windows += CyclePeriodWindow(
                startEpochDay = nextStart,
                endEpochDay = nextStart + duration - 1L,
                isPredicted = true,
            )
            nextStart += cycleLen
        }
        return windows
    }
}
