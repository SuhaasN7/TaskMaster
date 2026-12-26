package com.suhaas.taskmaster

import com.suhaas.taskmaster.domain.model.AppPreferences
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TodayViewMode
import com.suhaas.taskmaster.domain.timeline.TimelineEntry
import com.suhaas.taskmaster.domain.timeline.TodayTimelineEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class Phase3ATimelineTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 25).toEpochDay()
    private val tomorrow = today + 1L
    private val yesterday = today - 1L

    private fun task(
        id: Long,
        title: String,
        bucket: ScheduleBucket = ScheduleBucket.TODAY,
        day: Long? = today,
        startMins: Int? = null,
        endMins: Int? = null,
        status: TaskStatus = TaskStatus.OPEN,
        priority: Priority = Priority.NONE,
        completedAt: Long? = null,
        deletedAt: Long? = null
    ) = Task(
        id = id,
        title = title,
        scheduleBucket = bucket,
        scheduledDateEpochDay = day,
        scheduledTimeMinutes = startMins,
        endTimeMinutes = endMins,
        status = status,
        priority = priority,
        completedAt = completedAt,
        deletedAt = deletedAt
    )

    @Test
    fun splitsTimedAndUntimedAndInsertsFreeGapsCleanly() {
        val list = listOf(
            task(1, "Deep Work", startMins = 14 * 60, endMins = 15 * 60),
            task(2, "Morning Walk", startMins = 8 * 60, endMins = 8 * 60 + 45),
            task(3, "Quick Call", startMins = 9 * 60 + 15, endMins = 9 * 60 + 45), // 30m gap -> ignored (< 45m)
            task(4, "Pay bill", startMins = null), // untimed
            task(5, "Read tonight", bucket = ScheduleBucket.EVENING, startMins = null)
        )

        val snap = TodayTimelineEngine.buildForDay(
            allTasks = list,
            targetEpochDay = today,
            todayEpochDay = today,
            currentMinuteOfDay = 14 * 60 + 15,
            zoneId = zone
        )

        // Expected timeline entries: Walk (8:00-8:45), Call (9:15-9:45), Gap (9:45-14:00 = 255m), Deep Work (14:00-15:00)
        assertEquals(4, snap.entries.size)
        assertTrue(snap.entries[0] is TimelineEntry.Block)
        assertEquals("Morning Walk", (snap.entries[0] as TimelineEntry.Block).block.task.title)
        assertTrue((snap.entries[0] as TimelineEntry.Block).block.isPast)

        assertTrue(snap.entries[1] is TimelineEntry.Block)
        assertEquals("Quick Call", (snap.entries[1] as TimelineEntry.Block).block.task.title)

        assertTrue(snap.entries[2] is TimelineEntry.Gap)
        val gap = (snap.entries[2] as TimelineEntry.Gap).gap
        assertEquals(9 * 60 + 45, gap.startMinutes)
        assertEquals(14 * 60, gap.endMinutes)
        assertEquals(255, gap.durationMinutes)
        assertTrue(gap.isPast)

        assertTrue(snap.entries[3] is TimelineEntry.Block)
        val active = (snap.entries[3] as TimelineEntry.Block).block
        assertEquals("Deep Work", active.task.title)
        assertTrue(active.isNow)
        assertEquals(45, active.remainingMinutes)
        assertEquals(0.25f, active.elapsedFraction, 0.01f)

        // Planned total: 45 + 30 + 60 = 135m
        assertEquals(135, snap.totalPlannedMinutes)
        // Untimed tasks: Pay bill first, Read tonight (Evening) second
        assertEquals(listOf("Pay bill", "Read tonight"), snap.unscheduledTasks.map { it.title })
        assertEquals(5, snap.openCount)
        assertEquals(0, snap.completedCount)
    }

    @Test
    fun overlappingBlocksNeverProduceNegativeGaps() {
        val list = listOf(
            task(1, "Long Workshop", startMins = 10 * 60, endMins = 12 * 60),
            task(2, "Side Check-in", startMins = 10 * 60 + 30, endMins = 11 * 60),
            task(3, "Afternoon Sync", startMins = 13 * 60, endMins = 13 * 60 + 30)
        )

        val snap = TodayTimelineEngine.buildForDay(
            allTasks = list,
            targetEpochDay = today,
            todayEpochDay = today,
            currentMinuteOfDay = 9 * 60,
            zoneId = zone
        )

        // Blocks: Workshop (10-12), Side Check-in (10:30-11), Gap (12:00-13:00 = 60m), Sync (13-13:30)
        assertEquals(4, snap.entries.size)
        val gap = (snap.entries[2] as TimelineEntry.Gap).gap
        assertEquals(12 * 60, gap.startMinutes)
        assertEquals(13 * 60, gap.endMinutes)
        assertEquals(60, gap.durationMinutes)
        assertFalse(gap.isPast)
    }

    @Test
    fun completedActiveBlockIsNotMarkedUpNow() {
        val completedTodayMillis = LocalDate.ofEpochDay(today)
            .atTime(14, 10)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        val list = listOf(
            task(
                id = 1,
                title = "Finished Sprint",
                startMins = 14 * 60,
                endMins = 15 * 60,
                status = TaskStatus.COMPLETED,
                completedAt = completedTodayMillis
            )
        )

        val snap = TodayTimelineEngine.buildForDay(
            allTasks = list,
            targetEpochDay = today,
            todayEpochDay = today,
            currentMinuteOfDay = 14 * 60 + 20,
            zoneId = zone
        )

        assertEquals(1, snap.entries.size)
        val block = (snap.entries[0] as TimelineEntry.Block).block
        assertFalse(block.isNow)
        assertEquals(0, snap.openCount)
        assertEquals(1, snap.completedCount)
    }

    @Test
    fun overdueTasksAreExcludedFromTodayTimelineAndTomorrowFiltersCleanly() {
        val list = listOf(
            task(1, "Yesterday leftover", bucket = ScheduleBucket.SCHEDULED, day = yesterday, startMins = 10 * 60),
            task(2, "Today task", bucket = ScheduleBucket.TODAY, day = today, startMins = 11 * 60),
            task(3, "Tomorrow gym", bucket = ScheduleBucket.SCHEDULED, day = tomorrow, startMins = 7 * 60, endMins = 8 * 60),
            task(4, "Tomorrow untimed", bucket = ScheduleBucket.SCHEDULED, day = tomorrow, startMins = null),
            task(5, "Deleted task", bucket = ScheduleBucket.TODAY, day = today, startMins = 12 * 60, deletedAt = 1234L)
        )

        val todaySnap = TodayTimelineEngine.buildForDay(
            allTasks = list,
            targetEpochDay = today,
            todayEpochDay = today,
            currentMinuteOfDay = 9 * 60,
            zoneId = zone
        )
        assertEquals(1, todaySnap.entries.size)
        assertEquals("Today task", (todaySnap.entries[0] as TimelineEntry.Block).block.task.title)

        val tomorrowSnap = TodayTimelineEngine.buildForDay(
            allTasks = list,
            targetEpochDay = tomorrow,
            todayEpochDay = today,
            currentMinuteOfDay = 7 * 60 + 30, // even if clock matches 7:30, Tomorrow is NOT "Up Now"
            zoneId = zone
        )
        assertEquals(1, tomorrowSnap.entries.size)
        val gymBlock = (tomorrowSnap.entries[0] as TimelineEntry.Block).block
        assertEquals("Tomorrow gym", gymBlock.task.title)
        assertFalse(gymBlock.isNow)
        assertFalse(gymBlock.isPast)
        assertEquals(listOf("Tomorrow untimed"), tomorrowSnap.unscheduledTasks.map { it.title })
    }

    @Test
    fun startOnlyTask_hasNoFakeDurationOrEndTimeOnTimeline() {
        val list = listOf(
            task(1, "Prepare oats", startMins = 20 * 60, endMins = null),
            task(2, "Evening journal", startMins = 21 * 60, endMins = 21 * 60 + 20)
        )

        val snap = TodayTimelineEngine.buildForDay(
            allTasks = list,
            targetEpochDay = today,
            todayEpochDay = today,
            currentMinuteOfDay = 20 * 60 + 5,
            zoneId = zone
        )

        // Prepare oats (20:00 point-in-time), Gap (20:00-21:00 = 60m), Evening journal (21:00-21:20)
        assertEquals(3, snap.entries.size)
        val oats = (snap.entries[0] as TimelineEntry.Block).block
        assertEquals(20 * 60, oats.startMinutes)
        assertNull(oats.endMinutes)
        assertNull(oats.durationMinutes)
        assertNull(oats.remainingMinutes)
        assertFalse(oats.hasExplicitDuration)
        assertFalse(oats.isNow)
        assertTrue(oats.isPast)

        val gap = (snap.entries[1] as TimelineEntry.Gap).gap
        assertEquals(20 * 60, gap.startMinutes)
        assertEquals(21 * 60, gap.endMinutes)
        assertEquals(60, gap.durationMinutes)

        // Planned total only counts tasks with explicit end time (20m, not 20 + fake 30)
        assertEquals(20, snap.totalPlannedMinutes)
    }

    @Test
    fun midnightBoundaryDurationClampsAndFormatsProperly() {
        val startOnlyLateTask = task(1, "Late deploy", startMins = 23 * 60 + 45, endMins = null)
        assertNull(TodayTimelineEngine.resolveEndMinutes(startOnlyLateTask))

        val crossMidnightTask = task(2, "Overnight build", startMins = 23 * 60 + 45, endMins = 15)
            .copy(endDateEpochDay = tomorrow)
        assertEquals(24 * 60, TodayTimelineEngine.resolveEndMinutes(crossMidnightTask))

        assertEquals("0m", TodayTimelineEngine.formatDurationShort(0))
        assertEquals("30m", TodayTimelineEngine.formatDurationShort(30))
        assertEquals("1h", TodayTimelineEngine.formatDurationShort(60))
        assertEquals("1h 30m", TodayTimelineEngine.formatDurationShort(90))
        assertEquals(TodayViewMode.LIST, AppPreferences().todayViewMode)
    }
}
