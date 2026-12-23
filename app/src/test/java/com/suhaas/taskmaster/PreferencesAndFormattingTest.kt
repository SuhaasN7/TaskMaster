package com.suhaas.taskmaster

import com.suhaas.taskmaster.domain.model.AppPreferences
import com.suhaas.taskmaster.domain.model.FocusTimerStyle
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.StartOfWeekPreference
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.ui.components.orderedPomodoroPresets
import com.suhaas.taskmaster.ui.components.splitFlipClockGroups
import com.suhaas.taskmaster.ui.screens.PomodoroCompletionPrompt
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun pomodoroPresetsAreAlwaysSortedAscendingByDuration() {
        val defaultPresets = orderedPomodoroPresets(25)
        assertEquals(listOf(5, 15, 25), defaultPresets.map { it.durationMinutes })
        assertEquals(
            listOf(PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK, PomodoroPhase.FOCUS),
            defaultPresets.map { it.phase }
        )
        assertEquals(listOf("5m", "15m", "25m"), defaultPresets.map { it.label })

        val tenMinFocus = orderedPomodoroPresets(10)
        assertEquals(listOf(5, 10, 15), tenMinFocus.map { it.durationMinutes })
        assertEquals(
            listOf(PomodoroPhase.SHORT_BREAK, PomodoroPhase.FOCUS, PomodoroPhase.LONG_BREAK),
            tenMinFocus.map { it.phase }
        )

        val longFocus = orderedPomodoroPresets(60)
        assertEquals(listOf(5, 15, 60), longFocus.map { it.durationMinutes })
        assertEquals(3600, longFocus.last().durationSeconds)
    }

    @Test
    fun tutorialDefaultsToUnseenForFreshInstall() {
        assertFalse(AppPreferences().hasSeenTutorial)
        assertEquals(30, AppPreferences().lastCustomPomodoroMinutes)
    }

    @Test
    fun pomodoroCompletionPromptSuggestsCorrectNextPhase() {
        val afterFocus = PomodoroCompletionPrompt(
            completedPhase = PomodoroPhase.FOCUS,
            taskId = 7L,
            completedAtMillis = 1000L
        )
        assertTrue(afterFocus.suggestsBreak)
        assertEquals(PomodoroPhase.SHORT_BREAK, afterFocus.nextPhase)

        val afterShortBreak = PomodoroCompletionPrompt(
            completedPhase = PomodoroPhase.SHORT_BREAK,
            taskId = 7L,
            completedAtMillis = 2000L
        )
        assertFalse(afterShortBreak.suggestsBreak)
        assertEquals(PomodoroPhase.FOCUS, afterShortBreak.nextPhase)
    }

    @Test
    fun flipClockGroupsSplitMinutesSecondsAndHoursCleanly() {
        assertEquals(FocusTimerStyle.RING, AppPreferences().focusTimerStyle)
        assertEquals(listOf("25", "00"), splitFlipClockGroups("25:00"))
        assertEquals(listOf("120", "05"), splitFlipClockGroups("120:05"))
        assertEquals(listOf("1", "04", "09"), splitFlipClockGroups("1:04:09"))
    }
}
