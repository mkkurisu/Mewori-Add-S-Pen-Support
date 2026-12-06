package com.mewori.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TaskItemRecurrenceTest {

    @Test
    fun weekdaysTaskOccursOnlyMonToFri() {
        val start = LocalDate.of(2026, 12, 7) // Monday
        val task = TaskItem(
            id = 1L,
            epochDay = start.toEpochDay(),
            title = "Gym",
            repeatRule = SpecialDayRepeat.WEEKDAYS,
            itemType = PlanItemType.TASK,
        )

        assertTrue(task.occursOn(LocalDate.of(2026, 12, 7)))  // Mon
        assertTrue(task.occursOn(LocalDate.of(2026, 12, 11))) // Fri
        assertFalse(task.occursOn(LocalDate.of(2026, 12, 12))) // Sat
        assertFalse(task.occursOn(LocalDate.of(2026, 12, 13))) // Sun
        assertTrue(task.occursOn(LocalDate.of(2026, 12, 14)))  // Next Mon
        assertFalse(task.occursOn(LocalDate.of(2026, 12, 6)))  // Before start

        assertEquals(
            LocalDate.of(2026, 12, 14),
            task.nextOccurrenceOnOrAfter(LocalDate.of(2026, 12, 12)),
        )
    }

    @Test
    fun weeklyCustomMaskMatchesSelectedDaysOnly() {
        val start = LocalDate.of(2026, 12, 7)
        val mask = SpecialDay.bitFor(DayOfWeek.MONDAY) or
            SpecialDay.bitFor(DayOfWeek.WEDNESDAY) or
            SpecialDay.bitFor(DayOfWeek.FRIDAY)
        val task = TaskItem(
            id = 2L,
            epochDay = start.toEpochDay(),
            title = "Workout",
            repeatRule = SpecialDayRepeat.WEEKLY,
            repeatDaysMask = mask,
        )

        val range = task.occurrencesInRange(
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 13),
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 12, 9),
                LocalDate.of(2026, 12, 11),
            ),
            range,
        )
    }

    @Test
    fun monthlyReminderClampsToShortMonthEnd() {
        val start = LocalDate.of(2026, 1, 31)
        val bill = TaskItem(
            id = 3L,
            epochDay = start.toEpochDay(),
            title = "Rent",
            repeatRule = SpecialDayRepeat.MONTHLY,
            itemType = PlanItemType.REMINDER,
            isCheckable = true,
        )

        assertTrue(bill.effectiveCheckable)
        assertTrue(bill.occursOn(LocalDate.of(2026, 2, 28)))
        assertFalse(bill.occursOn(LocalDate.of(2026, 2, 27)))
        assertTrue(bill.occursOn(LocalDate.of(2026, 4, 30)))
    }

    @Test
    fun taskAlwaysCheckableWhileReminderRespectsFlag() {
        val task = TaskItem(
            epochDay = LocalDate.of(2026, 12, 7).toEpochDay(),
            title = "Read",
            itemType = PlanItemType.TASK,
            isCheckable = false,
        )
        val passiveReminder = TaskItem(
            epochDay = LocalDate.of(2026, 12, 7).toEpochDay(),
            title = "Doctor 15:00",
            itemType = PlanItemType.REMINDER,
            isCheckable = false,
        )
        val payableReminder = TaskItem(
            epochDay = LocalDate.of(2026, 12, 7).toEpochDay(),
            title = "Electric Bill",
            itemType = PlanItemType.REMINDER,
            isCheckable = true,
        )

        assertTrue(task.effectiveCheckable)
        assertFalse(passiveReminder.effectiveCheckable)
        assertTrue(payableReminder.effectiveCheckable)
    }

    @Test
    fun yearlyLeapDayClampsOnNonLeapYearAndMatchesLeapYear() {
        val start = LocalDate.of(2024, 2, 29)
        val leapEvent = TaskItem(
            id = 4L,
            epochDay = start.toEpochDay(),
            title = "Leap Anniversary",
            repeatRule = SpecialDayRepeat.YEARLY,
            itemType = PlanItemType.REMINDER,
        )

        assertTrue(leapEvent.occursOn(LocalDate.of(2025, 2, 28)))
        assertFalse(leapEvent.occursOn(LocalDate.of(2025, 2, 27)))
        assertTrue(leapEvent.occursOn(LocalDate.of(2028, 2, 29)))
        assertFalse(leapEvent.occursOn(LocalDate.of(2028, 2, 28)))
    }

    @Test
    fun weekendsRuleMatchesSaturdayAndSundayOnly() {
        val start = LocalDate.of(2026, 12, 5) // Saturday
        val weekendTask = TaskItem(
            id = 5L,
            epochDay = start.toEpochDay(),
            title = "Brunch",
            repeatRule = SpecialDayRepeat.WEEKENDS,
        )

        assertTrue(weekendTask.occursOn(LocalDate.of(2026, 12, 5)))
        assertTrue(weekendTask.occursOn(LocalDate.of(2026, 12, 6)))
        assertFalse(weekendTask.occursOn(LocalDate.of(2026, 12, 7)))
        assertEquals(
            LocalDate.of(2026, 12, 12),
            weekendTask.nextOccurrenceOnOrAfter(LocalDate.of(2026, 12, 7)),
        )
    }
}
