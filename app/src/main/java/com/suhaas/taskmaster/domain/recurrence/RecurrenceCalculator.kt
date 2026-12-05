package com.suhaas.taskmaster.domain.recurrence

import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object RecurrenceCalculator {

    /**
     * Computes the next scheduled [LocalDate] for [rule], or `null` if non-recurring
     * or past [RecurrenceRule.endDateEpochDay].
     */
    fun nextOccurrenceDate(
        rule: RecurrenceRule,
        scheduledDate: LocalDate?,
        completionDate: LocalDate
    ): LocalDate? {
        if (!rule.isRecurring) return null
        val frequency = rule.frequency ?: return null
        val interval = rule.interval.coerceAtLeast(1).toLong()

        val nextDate = when (rule.mode) {
            RecurrenceMode.NONE -> return null
            RecurrenceMode.AFTER_COMPLETION -> addFrequency(
                base = completionDate,
                frequency = frequency,
                interval = interval,
                daysOfWeek = emptySet(),
                dayOfMonth = null
            )
            RecurrenceMode.FIXED_SCHEDULE -> {
                val anchor = scheduledDate ?: completionDate
                var candidate = addFrequency(
                    base = anchor,
                    frequency = frequency,
                    interval = interval,
                    daysOfWeek = rule.daysOfWeek,
                    dayOfMonth = rule.dayOfMonth
                )
                // If an overdue fixed-schedule task is completed late, advance from the schedule
                // until the next occurrence is strictly after completionDate (or on/after tomorrow).
                while (!candidate.isAfter(completionDate)) {
                    candidate = addFrequency(
                        base = candidate,
                        frequency = frequency,
                        interval = interval,
                        daysOfWeek = rule.daysOfWeek,
                        dayOfMonth = rule.dayOfMonth
                    )
                }
                candidate
            }
        }

        val endEpochDay = rule.endDateEpochDay
        if (endEpochDay != null && nextDate.toEpochDay() > endEpochDay) {
            return null
        }
        return nextDate
    }

    private fun addFrequency(
        base: LocalDate,
        frequency: RecurrenceFrequency,
        interval: Long,
        daysOfWeek: Set<DayOfWeek>,
        dayOfMonth: Int?
    ): LocalDate = when (frequency) {
        RecurrenceFrequency.DAILY -> base.plusDays(interval)
        RecurrenceFrequency.WEEKLY -> nextWeeklyDate(base, interval, daysOfWeek)
        RecurrenceFrequency.MONTHLY -> {
            val targetMonth = base.plusMonths(interval)
            val desiredDay = (dayOfMonth ?: base.dayOfMonth).coerceIn(1, targetMonth.lengthOfMonth())
            targetMonth.withDayOfMonth(desiredDay)
        }
        RecurrenceFrequency.YEARLY -> base.plusYears(interval)
    }

    private fun nextWeeklyDate(
        base: LocalDate,
        intervalWeeks: Long,
        daysOfWeek: Set<DayOfWeek>
    ): LocalDate {
        if (daysOfWeek.isEmpty()) {
            return base.plusWeeks(intervalWeeks)
        }
        val sortedDays = daysOfWeek.sortedBy { it.value }
        val laterInSameWeek = sortedDays.firstOrNull { it.value > base.dayOfWeek.value }
        return if (laterInSameWeek != null) {
            base.with(TemporalAdjusters.next(laterInSameWeek))
        } else {
            val startOfCurrentWeek = base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val targetWeekStart = startOfCurrentWeek.plusWeeks(intervalWeeks)
            val firstTargetDay = sortedDays.first()
            targetWeekStart.with(TemporalAdjusters.nextOrSame(firstTargetDay))
        }
    }
}
