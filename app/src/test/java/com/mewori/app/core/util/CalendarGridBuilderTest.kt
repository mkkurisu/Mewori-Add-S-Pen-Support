package com.mewori.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarGridBuilderTest {

    @Test
    fun buildMonthDays_mondayStart_marksTodayContentAndSpecialDay() {
        val month = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 5)
        val specialDate = LocalDate.of(2026, 12, 20)

        val days = CalendarGridBuilder.buildMonthDays(
            yearMonth = month,
            today = today,
            activeEpochDays = setOf(today.toEpochDay()),
            specialEpochDays = setOf(specialDate.toEpochDay()),
            weekStartsOnMonday = true,
        )

        assertTrue(days.size == 35 || days.size == 42)
        assertEquals(1, days.count { it.isToday })

        val todayCell = days.first { it.date == today }
        assertTrue(todayCell.isCurrentMonth)
        assertTrue(todayCell.hasContent)
        assertFalse(todayCell.hasSpecialDay)

        val specialCell = days.first { it.date == specialDate }
        assertTrue(specialCell.hasSpecialDay)
    }

    @Test
    fun buildMonthDays_sundayStart_startsGridOnSunday() {
        val month = YearMonth.of(2026, 2)
        val days = CalendarGridBuilder.buildMonthDays(
            yearMonth = month,
            today = LocalDate.of(2026, 2, 1),
            activeEpochDays = emptySet(),
            weekStartsOnMonday = false,
        )

        assertEquals(7, days.first().date.dayOfWeek.value)
        assertEquals(28, days.count { it.isCurrentMonth })
    }
}
