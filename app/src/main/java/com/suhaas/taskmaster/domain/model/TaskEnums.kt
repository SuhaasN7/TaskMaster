package com.suhaas.taskmaster.domain.model

enum class TaskStatus {
    OPEN,
    COMPLETED,
    CANCELED
}

enum class ScheduleBucket {
    INBOX,
    TODAY,
    EVENING,
    SCHEDULED,
    ANYTIME,
    SOMEDAY
}

enum class RecurrenceMode {
    NONE,
    FIXED_SCHEDULE,
    AFTER_COMPLETION
}

enum class RecurrenceFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY
}

enum class AttachmentType {
    IMAGE,
    FILE,
    AUDIO,
    LINK
}

enum class TimeTrackingMode {
    POMODORO,
    STOPWATCH
}

enum class PomodoroPhase {
    FOCUS,
    SHORT_BREAK,
    LONG_BREAK,
    FREE_TRACK
}

enum class TimeSessionStatus {
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELED
}
