package com.suhaas.taskmaster.domain.model

import java.time.DayOfWeek

data class RecurrenceRule(
    val mode: RecurrenceMode = RecurrenceMode.NONE,
    val frequency: RecurrenceFrequency? = null,
    val interval: Int = 1,
    val daysOfWeek: Set<DayOfWeek> = emptySet(),
    val dayOfMonth: Int? = null,
    val endDateEpochDay: Long? = null
) {
    val isRecurring: Boolean
        get() = mode != RecurrenceMode.NONE && frequency != null && interval >= 1

    fun toDaysBitmask(): Int = daysOfWeek.fold(0) { mask, day ->
        mask or (1 shl (day.value - 1))
    }

    companion object {
        fun fromDaysBitmask(bitmask: Int): Set<DayOfWeek> =
            DayOfWeek.entries.filterTo(mutableSetOf()) { day ->
                (bitmask and (1 shl (day.value - 1))) != 0
            }
    }
}
