package com.suhaas.taskmaster

import com.suhaas.taskmaster.domain.model.StartOfWeekPreference
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PreferencesAndFormattingTest {

    @Test
    fun startOfWeekOrdersSevenDaysCorrectly() {
        assertEquals(DayOfWeek.MONDAY, StartOfWeekPreference.MONDAY.orderedDaysOfWeek().first())
        assertEquals(DayOfWeek.SUNDAY, StartOfWeekPreference.MONDAY.orderedDaysOfWeek().last())

        assertEquals(DayOfWeek.SUNDAY, StartOfWeekPreference.SUNDAY.orderedDaysOfWeek().first())
        assertEquals(DayOfWeek.SATURDAY, StartOfWeekPreference.SUNDAY.orderedDaysOfWeek().last())

        assertEquals(DayOfWeek.SATURDAY, StartOfWeekPreference.SATURDAY.orderedDaysOfWeek().first())
        assertEquals(DayOfWeek.FRIDAY, StartOfWeekPreference.SATURDAY.orderedDaysOfWeek().last())
    }

    @Test
    fun formats12HourAnd24HourClockProperly() {
        assertEquals("5:30 PM", formatTimeMinutes(17 * 60 + 30, use24Hour = false))
        assertEquals("17:30", formatTimeMinutes(17 * 60 + 30, use24Hour = true))
        assertEquals("00:05", formatTimeMinutes(5, use24Hour = true))
    }

    @Test
    fun nlpNextWeekRespectsStartOfWeekPreference() {
        // Friday Dec 18, 2026
        val friday = LocalDate.of(2026, 12, 18)
        val mondayWeek = TaskNaturalLanguageParser.parse(
            "Plan next week",
            today = friday,
            weekStartDay = DayOfWeek.MONDAY
        )
        val sundayWeek = TaskNaturalLanguageParser.parse(
            "Plan next week",
            today = friday,
            weekStartDay = DayOfWeek.SUNDAY
        )
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), mondayWeek.scheduledDateEpochDay)
        assertEquals(LocalDate.of(2026, 12, 20).toEpochDay(), sundayWeek.scheduledDateEpochDay)
    }
}
