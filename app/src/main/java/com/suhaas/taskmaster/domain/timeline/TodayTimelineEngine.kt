package com.suhaas.taskmaster.domain.timeline

import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import java.time.Instant
import java.time.ZoneId

data class TimelineBlock(
    val task: Task,
    val startMinutes: Int,
    val endMinutes: Int?,
    val durationMinutes: Int?,
    val isNow: Boolean,
    val isPast: Boolean,
    val remainingMinutes: Int?,
    val elapsedFraction: Float
) {
    val hasExplicitDuration: Boolean
        get() = endMinutes != null && durationMinutes != null
}

data class TimelineGap(
    val startMinutes: Int,
    val endMinutes: Int,
    val durationMinutes: Int,
    val isPast: Boolean
)

sealed interface TimelineEntry {
    data class Block(val block: TimelineBlock) : TimelineEntry
    data class Gap(val gap: TimelineGap) : TimelineEntry
}

data class DayTimelineSnapshot(
    val epochDay: Long,
    val entries: List<TimelineEntry>,
    val unscheduledTasks: List<Task>,
    val totalPlannedMinutes: Int,
    val openCount: Int,
    val completedCount: Int
)

/**
 * Pure, deterministic builder for TaskMaster's Minimal Pulse Spine daily timeline.
 * Handles today vs. future/past dates, overlapping blocks, free-time gap collapsing,
 * and live "Up Now" progress + remaining minutes calculation.
 */
object TodayTimelineEngine {
    const val DEFAULT_BLOCK_DURATION_MINUTES = 30
    const val MIN_FREE_GAP_MINUTES = 45
    private const val MINUTES_PER_DAY = 24 * 60

    fun buildForDay(
        allTasks: List<Task>,
        targetEpochDay: Long,
        todayEpochDay: Long,
        currentMinuteOfDay: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DayTimelineSnapshot {
        val isToday = targetEpochDay == todayEpochDay
        val isPastDay = targetEpochDay < todayEpochDay

        val dayTasks = allTasks.filter { task ->
            if (task.isDeleted || task.isRecurringTemplate) return@filter false
            if (task.status == TaskStatus.CANCELED) return@filter false

            val completedOnTargetDay = task.status == TaskStatus.COMPLETED &&
                task.completedAt?.let { ts ->
                    Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate().toEpochDay() == targetEpochDay
                } == true

            if (isToday) {
                val isOverdueOpen = task.status == TaskStatus.OPEN &&
                    task.scheduledDateEpochDay != null &&
                    task.scheduledDateEpochDay < todayEpochDay
                if (isOverdueOpen) {
                    // Overdue items are surfaced cleanly in the Overdue Review Banner on Today Timeline
                    return@filter false
                }
                val belongsToday = task.scheduleBucket == ScheduleBucket.TODAY ||
                    task.scheduleBucket == ScheduleBucket.EVENING ||
                    task.scheduledDateEpochDay == todayEpochDay
                (task.status == TaskStatus.OPEN && belongsToday) || (completedOnTargetDay && belongsToday)
            } else {
                val scheduledForDay = task.scheduledDateEpochDay == targetEpochDay
                (task.status == TaskStatus.OPEN && scheduledForDay) || (completedOnTargetDay && scheduledForDay)
            }
        }

        val timedTasks = dayTasks
            .filter { it.scheduledTimeMinutes != null }
            .sortedWith(
                compareBy<Task> { it.scheduledTimeMinutes!! }
                    .thenBy { resolveEndMinutes(it) ?: it.scheduledTimeMinutes!! }
                    .thenByDescending { it.priority.level }
                    .thenBy { it.sortOrder }
            )

        val unscheduledTasks = dayTasks
            .filter { it.scheduledTimeMinutes == null }
            .sortedWith(
                compareBy<Task> { it.isCompleted }
                    .thenBy { if (it.scheduleBucket == ScheduleBucket.EVENING) 1 else 0 }
                    .thenBy { it.sortOrder }
            )

        val entries = mutableListOf<TimelineEntry>()
        var maxEndSoFar = -1
        var totalPlannedMinutes = 0

        for (task in timedTasks) {
            val start = task.scheduledTimeMinutes!!.coerceIn(0, MINUTES_PER_DAY - 1)
            val end = resolveEndMinutes(task)
            val duration = end?.let { (it - start).coerceAtLeast(1) }
            if (duration != null) {
                totalPlannedMinutes += duration
            }

            if (maxEndSoFar >= 0 && start - maxEndSoFar >= MIN_FREE_GAP_MINUTES) {
                val gapDuration = start - maxEndSoFar
                val gapIsPast = isPastDay || (isToday && start <= currentMinuteOfDay)
                entries.add(
                    TimelineEntry.Gap(
                        TimelineGap(
                            startMinutes = maxEndSoFar,
                            endMinutes = start,
                            durationMinutes = gapDuration,
                            isPast = gapIsPast
                        )
                    )
                )
            }

            val isNow = end != null && isToday && !task.isCompleted && currentMinuteOfDay in start until end
            val isPast = if (end != null) {
                isPastDay || (isToday && end <= currentMinuteOfDay)
            } else {
                isPastDay || (isToday && start < currentMinuteOfDay)
            }
            val remaining = if (end != null && duration != null) {
                if (isNow) (end - currentMinuteOfDay).coerceAtLeast(1) else duration
            } else {
                null
            }
            val elapsedFraction = if (isNow && duration != null) {
                ((currentMinuteOfDay - start).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else if (isPast) {
                1f
            } else {
                0f
            }

            entries.add(
                TimelineEntry.Block(
                    TimelineBlock(
                        task = task,
                        startMinutes = start,
                        endMinutes = end,
                        durationMinutes = duration,
                        isNow = isNow,
                        isPast = isPast,
                        remainingMinutes = remaining,
                        elapsedFraction = elapsedFraction
                    )
                )
            )

            val effectiveEndForGap = end ?: start
            if (effectiveEndForGap > maxEndSoFar) {
                maxEndSoFar = effectiveEndForGap
            }
        }

        val allShown = timedTasks + unscheduledTasks
        return DayTimelineSnapshot(
            epochDay = targetEpochDay,
            entries = entries,
            unscheduledTasks = unscheduledTasks,
            totalPlannedMinutes = totalPlannedMinutes,
            openCount = allShown.count { !it.isCompleted },
            completedCount = allShown.count { it.isCompleted }
        )
    }

    fun resolveEndMinutes(task: Task): Int? {
        val start = (task.scheduledTimeMinutes ?: return null).coerceIn(0, MINUTES_PER_DAY - 1)
        val rawEnd = task.endTimeMinutes ?: return null
        val endsNextDay = task.endDateEpochDay != null &&
            task.scheduledDateEpochDay != null &&
            task.endDateEpochDay > task.scheduledDateEpochDay
        return when {
            endsNextDay -> MINUTES_PER_DAY
            rawEnd > start -> rawEnd.coerceAtMost(MINUTES_PER_DAY)
            else -> null
        }
    }

    fun formatDurationShort(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }
}
