package com.suhaas.taskmaster.ui.screens

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
private val weekdayDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
private val time12hFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val time24hFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

@Volatile
var use24HourClockGlobal: Boolean = false

private fun activeTimeFormatter(use24Hour: Boolean = use24HourClockGlobal): DateTimeFormatter =
    if (use24Hour) time24hFormatter else time12hFormatter

fun formatEpochDay(epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    val today = LocalDate.now()
    return when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> if (date.year == today.year) {
            date.format(shortDateFormatter)
        } else {
            date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
        }
    }
}

fun formatUpcomingHeader(epochDay: Long, today: LocalDate = LocalDate.now()): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> date.format(weekdayDateFormatter)
    }
}

fun formatTimeMinutes(minutesFromMidnight: Int, use24Hour: Boolean = use24HourClockGlobal): String {
    val hour = (minutesFromMidnight / 60).coerceIn(0, 23)
    val minute = (minutesFromMidnight % 60).coerceIn(0, 59)
    return LocalTime.of(hour, minute).format(activeTimeFormatter(use24Hour))
}

fun formatMillisDateTime(millis: Long, use24Hour: Boolean = use24HourClockGlobal): String {
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val datePart = formatEpochDay(zoned.toLocalDate().toEpochDay())
    val timePart = zoned.toLocalTime().format(activeTimeFormatter(use24Hour))
    return "$datePart, $timePart"
}

fun formatDurationTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}

fun formatCompactDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "${safe}s"
    }
}
