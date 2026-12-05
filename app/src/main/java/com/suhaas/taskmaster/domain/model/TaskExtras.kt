package com.suhaas.taskmaster.domain.model

data class Subtask(
    val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class Reminder(
    val id: Long = 0,
    val taskId: Long,
    val triggerAtMillis: Long,
    val offsetMinutesBefore: Int? = null,
    val isEnabled: Boolean = true,
    val isTriggered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class Attachment(
    val id: Long = 0,
    val taskId: Long,
    val type: AttachmentType,
    val uri: String,
    val displayName: String,
    val mimeType: String? = null,
    val sizeBytes: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class TimeSession(
    val id: Long = 0,
    val taskId: Long? = null,
    val mode: TimeTrackingMode = TimeTrackingMode.POMODORO,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val status: TimeSessionStatus = TimeSessionStatus.RUNNING,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val endedAtMillis: Long? = null,
    val targetDurationSeconds: Int? = 25 * 60,
    val elapsedSeconds: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
