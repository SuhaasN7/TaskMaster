package com.suhaas.taskmaster.data.local.converter

import androidx.room.TypeConverter
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode

class TaskMasterConverters {

    @TypeConverter
    fun fromTaskStatus(value: TaskStatus): String = value.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus =
        enumValueOrDefault(value, TaskStatus.OPEN)

    @TypeConverter
    fun fromScheduleBucket(value: ScheduleBucket): String = value.name

    @TypeConverter
    fun toScheduleBucket(value: String): ScheduleBucket =
        enumValueOrDefault(value, ScheduleBucket.INBOX)

    @TypeConverter
    fun fromRecurrenceMode(value: RecurrenceMode): String = value.name

    @TypeConverter
    fun toRecurrenceMode(value: String): RecurrenceMode =
        enumValueOrDefault(value, RecurrenceMode.NONE)

    @TypeConverter
    fun fromRecurrenceFrequency(value: RecurrenceFrequency?): String? = value?.name

    @TypeConverter
    fun toRecurrenceFrequency(value: String?): RecurrenceFrequency? =
        value?.let { enumValueOrNull<RecurrenceFrequency>(it) }

    @TypeConverter
    fun fromAttachmentType(value: AttachmentType): String = value.name

    @TypeConverter
    fun toAttachmentType(value: String): AttachmentType =
        enumValueOrDefault(value, AttachmentType.FILE)

    @TypeConverter
    fun fromTimeTrackingMode(value: TimeTrackingMode): String = value.name

    @TypeConverter
    fun toTimeTrackingMode(value: String): TimeTrackingMode =
        enumValueOrDefault(value, TimeTrackingMode.POMODORO)

    @TypeConverter
    fun fromPomodoroPhase(value: PomodoroPhase): String = value.name

    @TypeConverter
    fun toPomodoroPhase(value: String): PomodoroPhase =
        enumValueOrDefault(value, PomodoroPhase.FOCUS)

    @TypeConverter
    fun fromTimeSessionStatus(value: TimeSessionStatus): String = value.name

    @TypeConverter
    fun toTimeSessionStatus(value: String): TimeSessionStatus =
        enumValueOrDefault(value, TimeSessionStatus.CANCELED)

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, default: T): T =
        enumValueOrNull<T>(name) ?: default

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? =
        enumValues<T>().firstOrNull { it.name == name }
}
