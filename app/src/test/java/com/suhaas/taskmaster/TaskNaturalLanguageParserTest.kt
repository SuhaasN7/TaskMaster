package com.suhaas.taskmaster

import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.nlp.ParsedTokenKind
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TaskNaturalLanguageParserTest {

    // Friday, December 18, 2026
    private val fixedToday = LocalDate.of(2026, 12, 18)

    private val sampleAreas = listOf(
        Area(id = 1L, title = "Work"),
        Area(id = 2L, title = "Personal"),
        Area(id = 3L, title = "Side Quest")
    )

    private val sampleProjects = listOf(
        Project(id = 10L, title = "Launch v1", areaId = 1L),
        Project(id = 11L, title = "Fitness", areaId = 2L)
    )

    @Test
    fun parsesRelativeDatesAndBuckets() {
        val today = TaskNaturalLanguageParser.parse("Review PR today", today = fixedToday)
        assertEquals("Review PR", today.cleanTitle)
        assertEquals(ScheduleBucket.TODAY, today.scheduleBucket)
        assertEquals(fixedToday.toEpochDay(), today.scheduledDateEpochDay)

        val evening = TaskNaturalLanguageParser.parse("Read book tonight", today = fixedToday)
        assertEquals("Read book", evening.cleanTitle)
        assertEquals(ScheduleBucket.EVENING, evening.scheduleBucket)
        assertEquals(fixedToday.toEpochDay(), evening.scheduledDateEpochDay)

        val thisEvening = TaskNaturalLanguageParser.parse("Watch talk this evening", today = fixedToday)
        assertEquals("Watch talk", thisEvening.cleanTitle)
        assertEquals(ScheduleBucket.EVENING, thisEvening.scheduleBucket)

        val tomorrow = TaskNaturalLanguageParser.parse("Call dentist tmrw", today = fixedToday)
        assertEquals("Call dentist", tomorrow.cleanTitle)
        assertEquals(ScheduleBucket.SCHEDULED, tomorrow.scheduleBucket)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), tomorrow.scheduledDateEpochDay)

        val inThreeDays = TaskNaturalLanguageParser.parse("Follow up in 3 days", today = fixedToday)
        assertEquals("Follow up", inThreeDays.cleanTitle)
        assertEquals(ScheduleBucket.SCHEDULED, inThreeDays.scheduleBucket)
        assertEquals(fixedToday.plusDays(3).toEpochDay(), inThreeDays.scheduledDateEpochDay)

        val nextWeek = TaskNaturalLanguageParser.parse("Plan sprint next week", today = fixedToday)
        assertEquals("Plan sprint", nextWeek.cleanTitle)
        assertEquals(ScheduleBucket.SCHEDULED, nextWeek.scheduleBucket)
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), nextWeek.scheduledDateEpochDay)

        val someday = TaskNaturalLanguageParser.parse("Learn Rust someday", today = fixedToday)
        assertEquals("Learn Rust", someday.cleanTitle)
        assertEquals(ScheduleBucket.SOMEDAY, someday.scheduleBucket)
        assertNull(someday.scheduledDateEpochDay)

        val anytime = TaskNaturalLanguageParser.parse("Clean desk anytime", today = fixedToday)
        assertEquals("Clean desk", anytime.cleanTitle)
        assertEquals(ScheduleBucket.ANYTIME, anytime.scheduleBucket)

        val inbox = TaskNaturalLanguageParser.parse("Random idea inbox", today = fixedToday)
        assertEquals("Random idea", inbox.cleanTitle)
        assertEquals(ScheduleBucket.INBOX, inbox.scheduleBucket)
    }

    @Test
    fun parsesWeekdaysAndCalendarDatesWithRolloverAndSafety() {
        // fixedToday is Friday Dec 18, 2026 -> next Monday is Dec 21, 2026
        val monday = TaskNaturalLanguageParser.parse("Standup monday", today = fixedToday)
        assertEquals("Standup", monday.cleanTitle)
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), monday.scheduledDateEpochDay)

        // Friday on Friday -> next Friday Dec 25, 2026
        val friday = TaskNaturalLanguageParser.parse("Ship build friday", today = fixedToday)
        assertEquals(LocalDate.of(2026, 12, 25).toEpochDay(), friday.scheduledDateEpochDay)

        // Next Saturday from Friday Dec 18 -> start of next week is Mon Dec 21 -> Sat Dec 26
        val nextSat = TaskNaturalLanguageParser.parse("Hike next saturday", today = fixedToday)
        assertEquals("Hike", nextSat.cleanTitle)
        assertEquals(LocalDate.of(2026, 12, 26).toEpochDay(), nextSat.scheduledDateEpochDay)

        // Calendar date this year
        val dec25 = TaskNaturalLanguageParser.parse("Buy gift Dec 25", today = fixedToday)
        assertEquals("Buy gift", dec25.cleanTitle)
        assertEquals(LocalDate.of(2026, 12, 25).toEpochDay(), dec25.scheduledDateEpochDay)

        // Day-first format & past-date rollover to next year
        val jan5 = TaskNaturalLanguageParser.parse("Renew passport 5 jan", today = fixedToday)
        assertEquals("Renew passport", jan5.cleanTitle)
        assertEquals(LocalDate.of(2027, 1, 5).toEpochDay(), jan5.scheduledDateEpochDay)

        // Invalid date in non-leap year is safely ignored
        val invalidDate = TaskNaturalLanguageParser.parse("Party feb 29", today = fixedToday)
        assertFalse(invalidDate.hasMatches)
        assertEquals("Party feb 29", invalidDate.cleanTitle)

        // Modal verb "may" without day number is not misparsed as a date
        val modalMay = TaskNaturalLanguageParser.parse("I may call Mom later", today = fixedToday)
        assertFalse(modalMay.hasMatches)
        assertEquals("I may call Mom later", modalMay.cleanTitle)
    }

    @Test
    fun parsesTimesAndDefaultsTimeOnlyToToday() {
        val fivePm = TaskNaturalLanguageParser.parse("Call Sam at 5pm", today = fixedToday)
        assertEquals("Call Sam", fivePm.cleanTitle)
        assertEquals(17 * 60, fivePm.scheduledTimeMinutes)
        assertEquals(ScheduleBucket.TODAY, fivePm.scheduleBucket)
        assertEquals(fixedToday.toEpochDay(), fivePm.scheduledDateEpochDay)

        val amPmMinutes = TaskNaturalLanguageParser.parse("Standup 9:30 am", today = fixedToday)
        assertEquals("Standup", amPmMinutes.cleanTitle)
        assertEquals(9 * 60 + 30, amPmMinutes.scheduledTimeMinutes)

        val noonAndMidnight = TaskNaturalLanguageParser.parse("Lunch 12pm", today = fixedToday)
        assertEquals(12 * 60, noonAndMidnight.scheduledTimeMinutes)

        val midnight = TaskNaturalLanguageParser.parse("Deploy 12am", today = fixedToday)
        assertEquals(0, midnight.scheduledTimeMinutes)

        val twentyFourHour = TaskNaturalLanguageParser.parse("Dinner at 18:30", today = fixedToday)
        assertEquals("Dinner", twentyFourHour.cleanTitle)
        assertEquals(18 * 60 + 30, twentyFourHour.scheduledTimeMinutes)

        val morning = TaskNaturalLanguageParser.parse("Stretch in the morning", today = fixedToday)
        assertEquals("Stretch", morning.cleanTitle)
        assertEquals(9 * 60, morning.scheduledTimeMinutes)

        val afternoon = TaskNaturalLanguageParser.parse("Coffee afternoon", today = fixedToday)
        assertEquals("Coffee", afternoon.cleanTitle)
        assertEquals(14 * 60, afternoon.scheduledTimeMinutes)
    }

    @Test
    fun parsesRecurrenceRulesWithoutCollidingWithScheduleDate() {
        val daily = TaskNaturalLanguageParser.parse("Take vitamins daily", today = fixedToday)
        assertEquals("Take vitamins", daily.cleanTitle)
        assertEquals(RecurrenceFrequency.DAILY, daily.recurrenceRule?.frequency)
        assertEquals(1, daily.recurrenceRule?.interval)
        assertEquals(ScheduleBucket.TODAY, daily.scheduleBucket)

        val everyTwoWeeks = TaskNaturalLanguageParser.parse("Water plants every 2 weeks", today = fixedToday)
        assertEquals("Water plants", everyTwoWeeks.cleanTitle)
        assertEquals(RecurrenceFrequency.WEEKLY, everyTwoWeeks.recurrenceRule?.frequency)
        assertEquals(2, everyTwoWeeks.recurrenceRule?.interval)

        val everyOtherDay = TaskNaturalLanguageParser.parse("Run every other day", today = fixedToday)
        assertEquals("Run", everyOtherDay.cleanTitle)
        assertEquals(RecurrenceFrequency.DAILY, everyOtherDay.recurrenceRule?.frequency)
        assertEquals(2, everyOtherDay.recurrenceRule?.interval)

        val monWed = TaskNaturalLanguageParser.parse("Gym every mon and wed", today = fixedToday)
        assertEquals("Gym", monWed.cleanTitle)
        assertEquals(RecurrenceFrequency.WEEKLY, monWed.recurrenceRule?.frequency)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), monWed.recurrenceRule?.daysOfWeek)
        // Anchored to next Monday (Dec 21) from Friday Dec 18
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), monWed.scheduledDateEpochDay)
        assertEquals(ScheduleBucket.SCHEDULED, monWed.scheduleBucket)
        // Must only claim one RECURRENCE span, not double-claim mon/wed as SCHEDULE
        assertEquals(1, monWed.spans.size)
        assertEquals(ParsedTokenKind.RECURRENCE, monWed.spans.first().kind)

        val weekdays = TaskNaturalLanguageParser.parse("Standup every weekday", today = fixedToday)
        assertEquals(5, weekdays.recurrenceRule?.daysOfWeek?.size)

        val weekends = TaskNaturalLanguageParser.parse("Clean kitchen every weekend", today = fixedToday)
        assertEquals(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), weekends.recurrenceRule?.daysOfWeek)
        // Anchored to Saturday Dec 19
        assertEquals(LocalDate.of(2026, 12, 19).toEpochDay(), weekends.scheduledDateEpochDay)
    }

    @Test
    fun parsesDeadlinesIndependentlyFromScheduleDate() {
        val result = TaskNaturalLanguageParser.parse(
            "Finish report tomorrow due dec 25",
            today = fixedToday
        )
        assertEquals("Finish report", result.cleanTitle)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), result.scheduledDateEpochDay)
        assertEquals(LocalDate.of(2026, 12, 25).toEpochDay(), result.deadlineEpochDay)

        val byFriday = TaskNaturalLanguageParser.parse("Submit taxes by friday", today = fixedToday)
        assertEquals("Submit taxes", byFriday.cleanTitle)
        assertNull(byFriday.scheduledDateEpochDay)
        assertEquals(LocalDate.of(2026, 12, 25).toEpochDay(), byFriday.deadlineEpochDay)
    }

    @Test
    fun parsesRemindersBeforeAndRelativeFromNow() {
        val beforeMins = TaskNaturalLanguageParser.parse("Meeting at 3pm remind 15m before", today = fixedToday)
        assertEquals("Meeting", beforeMins.cleanTitle)
        assertEquals(15 * 60, beforeMins.scheduledTimeMinutes)
        assertEquals(15, beforeMins.reminderOffsetMinutesBefore)
        assertNull(beforeMins.reminderRelativeFromNowMinutes)

        val beforeHours = TaskNaturalLanguageParser.parse("Flight tomorrow remind me 2h before", today = fixedToday)
        assertEquals("Flight", beforeHours.cleanTitle)
        assertEquals(120, beforeHours.reminderOffsetMinutesBefore)

        val inThirty = TaskNaturalLanguageParser.parse("Check oven remind in 30m", today = fixedToday)
        assertEquals("Check oven", inThirty.cleanTitle)
        assertEquals(30, inThirty.reminderRelativeFromNowMinutes)
        assertNull(inThirty.reminderOffsetMinutesBefore)
    }

    @Test
    fun parsesPrioritiesWithoutFalsePositiveOnSingleExclamation() {
        assertEquals(Priority.HIGH, TaskNaturalLanguageParser.parse("Fix crash !high", today = fixedToday).priority)
        assertEquals(Priority.HIGH, TaskNaturalLanguageParser.parse("Fix crash p1", today = fixedToday).priority)
        assertEquals(Priority.HIGH, TaskNaturalLanguageParser.parse("Fix crash !!!", today = fixedToday).priority)
        assertEquals(Priority.MEDIUM, TaskNaturalLanguageParser.parse("Write docs !med", today = fixedToday).priority)
        assertEquals(Priority.MEDIUM, TaskNaturalLanguageParser.parse("Write docs p2", today = fixedToday).priority)
        assertEquals(Priority.MEDIUM, TaskNaturalLanguageParser.parse("Write docs !!", today = fixedToday).priority)
        assertEquals(Priority.LOW, TaskNaturalLanguageParser.parse("Refactor CSS !low", today = fixedToday).priority)
        assertEquals(Priority.LOW, TaskNaturalLanguageParser.parse("Refactor CSS p3", today = fixedToday).priority)

        val normalSentence = TaskNaturalLanguageParser.parse("Call mom!", today = fixedToday)
        assertNull(normalSentence.priority)
        assertFalse(normalSentence.hasMatches)
        assertEquals("Call mom!", normalSentence.cleanTitle)
    }

    @Test
    fun matchesAreasAndProjectsCaseInsensitivelyIncludingMultiWordAndCompactHashtags() {
        val areaMatch = TaskNaturalLanguageParser.parse(
            "Buy groceries #personal",
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )
        assertEquals("Buy groceries", areaMatch.cleanTitle)
        assertEquals(2L, areaMatch.areaId)
        assertNull(areaMatch.projectId)
        assertEquals("Personal", areaMatch.matchedDestinationName)

        val multiWordProject = TaskNaturalLanguageParser.parse(
            "Finalize icons #Launch v1",
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )
        assertEquals("Finalize icons", multiWordProject.cleanTitle)
        assertEquals(10L, multiWordProject.projectId)
        assertEquals(1L, multiWordProject.areaId)
        assertEquals("Launch v1", multiWordProject.matchedDestinationName)

        val compactProject = TaskNaturalLanguageParser.parse(
            "Finalize icons #launchv1",
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )
        assertEquals("Finalize icons", compactProject.cleanTitle)
        assertEquals(10L, compactProject.projectId)
        assertEquals(1L, compactProject.areaId)

        val unknownHashtag = TaskNaturalLanguageParser.parse(
            "Check #UnknownTag",
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )
        assertNull(unknownHashtag.areaId)
        assertNull(unknownHashtag.projectId)
        assertFalse(unknownHashtag.hasMatches)
    }

    @Test
    fun parsesFullCompoundSentenceWithValidNonOverlappingSpans() {
        val raw = "Pay rent tomorrow 9am every month due fri !high #Personal remind 30m before"
        val parsed = TaskNaturalLanguageParser.parse(
            input = raw,
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )

        assertEquals("Pay rent", parsed.cleanTitle)
        assertEquals(ScheduleBucket.SCHEDULED, parsed.scheduleBucket)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), parsed.scheduledDateEpochDay)
        assertEquals(9 * 60, parsed.scheduledTimeMinutes)
        assertEquals(RecurrenceFrequency.MONTHLY, parsed.recurrenceRule?.frequency)
        assertEquals(LocalDate.of(2026, 12, 25).toEpochDay(), parsed.deadlineEpochDay)
        assertEquals(Priority.HIGH, parsed.priority)
        assertEquals(2L, parsed.areaId)
        assertEquals("Personal", parsed.matchedDestinationName)
        assertEquals(30, parsed.reminderOffsetMinutesBefore)

        assertNotNull(parsed.spans)
        assertTrue(parsed.spans.size >= 6)
        // Verify spans are sorted, within bounds, and strictly non-overlapping
        for (i in parsed.spans.indices) {
            val span = parsed.spans[i]
            assertTrue(span.range.first >= 0)
            assertTrue(span.range.last < raw.length)
            if (i > 0) {
                assertTrue(
                    "Spans overlapped: ${parsed.spans[i - 1]} and $span",
                    parsed.spans[i - 1].range.last < span.range.first
                )
            }
        }
    }

    @Test
    fun preservesOriginalTextWhenInputContainsOnlyTokens() {
        val tokenOnly = TaskNaturalLanguageParser.parse("tomorrow", today = fixedToday)
        assertEquals("tomorrow", tokenOnly.cleanTitle)
        assertEquals(ScheduleBucket.SCHEDULED, tokenOnly.scheduleBucket)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), tokenOnly.scheduledDateEpochDay)
    }
}
