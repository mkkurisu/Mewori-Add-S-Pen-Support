package com.mewori.app.core.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CyclePhase {
    MENSTRUAL,
    FOLLICULAR,
    FERTILE,
    LUTEAL,
    LATE,
}

data class CycleStatus(
    val cycleDay: Int,
    val cycleLengthDays: Int,
    val phase: CyclePhase,
    val daysUntilNextPeriod: Long,
    val lateDays: Long,
    val estimatedOvulationEpochDay: Long,
    val progressFraction: Float,
)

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

    fun currentStatus(
        lastStartEpochDay: Long?,
        cycleLengthDays: Int,
        periodDurationDays: Int,
        today: LocalDate,
    ): CycleStatus? {
        if (lastStartEpochDay == null) return null
        val cycleLen = cycleLengthDays.coerceIn(21, 45)
        val duration = periodDurationDays.coerceIn(2, 10)
        val todayEpoch = today.toEpochDay()
        val elapsed = (todayEpoch - lastStartEpochDay).toInt()
        if (elapsed < 0) return null

        val cycleDay = elapsed + 1
        val nextStart = lastStartEpochDay + cycleLen.toLong()
        val daysUntilNext = (nextStart - todayEpoch).coerceAtLeast(0L)
        val lateDays = (todayEpoch - nextStart).coerceAtLeast(0L)
        val ovulationOffset = (cycleLen - 14).coerceAtLeast(duration + 2)
        val ovulationEpochDay = lastStartEpochDay + ovulationOffset.toLong() - 1L

        val phase = when {
            lateDays > 0L -> CyclePhase.LATE
            cycleDay <= duration -> CyclePhase.MENSTRUAL
            cycleDay in (ovulationOffset - 4)..(ovulationOffset + 1) -> CyclePhase.FERTILE
            cycleDay < ovulationOffset - 4 -> CyclePhase.FOLLICULAR
            else -> CyclePhase.LUTEAL
        }

        val progress = (cycleDay.toFloat() / cycleLen.toFloat()).coerceIn(0f, 1f)
        return CycleStatus(
            cycleDay = cycleDay,
            cycleLengthDays = cycleLen,
            phase = phase,
            daysUntilNextPeriod = daysUntilNext,
            lateDays = lateDays,
            estimatedOvulationEpochDay = ovulationEpochDay,
            progressFraction = progress,
        )
    }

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

    fun predictedFertileEpochDaysInRange(
        lastStartEpochDay: Long?,
        cycleLengthDays: Int,
        rangeStartEpochDay: Long,
        rangeEndEpochDay: Long,
    ): Set<Long> {
        if (lastStartEpochDay == null) return emptySet()
        val cycleLen = cycleLengthDays.coerceIn(21, 45).toLong()
        val ovulationOffset = (cycleLen - 14L).coerceAtLeast(7L)
        val result = mutableSetOf<Long>()

        var cycleStart = lastStartEpochDay
        var guard = 0
        while (cycleStart <= rangeEndEpochDay && guard < 120) {
            val fertileStart = cycleStart + (ovulationOffset - 4L)
            val fertileEnd = cycleStart + (ovulationOffset + 1L)
            if (fertileEnd >= rangeStartEpochDay && fertileStart <= rangeEndEpochDay) {
                for (day in fertileStart..fertileEnd) {
                    if (day in rangeStartEpochDay..rangeEndEpochDay) {
                        result += day
                    }
                }
            }
            cycleStart += cycleLen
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
