package com.suhaas.taskmaster.data.backup

import com.suhaas.taskmaster.data.local.DatabaseTransactionRunner
import com.suhaas.taskmaster.data.local.dao.BackupDao
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.AttachmentEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.data.local.entity.ProjectHeadingEntity
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.SubtaskEntity
import com.suhaas.taskmaster.data.local.entity.TagEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.entity.TaskTagCrossRef
import com.suhaas.taskmaster.data.local.entity.TimeSessionEntity
import com.suhaas.taskmaster.data.preferences.AppPreferencesRepository
import com.suhaas.taskmaster.domain.model.AppPreferences
import com.suhaas.taskmaster.domain.model.AppThemeMode
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.CompletionSoundStyle
import com.suhaas.taskmaster.domain.model.DefaultStartScreen
import com.suhaas.taskmaster.domain.model.FocusTimerStyle
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.StartOfWeekPreference
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeFormatPreference
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import com.suhaas.taskmaster.domain.model.TimeTrackingMode
import com.suhaas.taskmaster.domain.model.TodayViewMode
import com.suhaas.taskmaster.notification.ReminderScheduler
import com.suhaas.taskmaster.widget.NoOpWidgetUpdater
import com.suhaas.taskmaster.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class BackupSummary(
    val tasksCount: Int,
    val areasCount: Int,
    val projectsCount: Int,
    val subtasksCount: Int,
    val remindersCount: Int
)

/**
 * Lossless, 100% offline JSON backup & restore engine for TaskMaster.
 */
@Singleton
class TaskMasterBackupManager @Inject constructor(
    private val backupDao: BackupDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val preferencesRepository: AppPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater = NoOpWidgetUpdater
) {
    suspend fun exportToJson(): Pair<String, BackupSummary> = withContext(Dispatchers.IO) {
        val areas = backupDao.getAllAreasOnce()
        val projects = backupDao.getAllProjectsOnce()
        val headings = backupDao.getAllHeadingsOnce()
        val tasks = backupDao.getAllTasksOnce()
        val subtasks = backupDao.getAllSubtasksOnce()
        val reminders = backupDao.getAllRemindersOnce()
        val attachments = backupDao.getAllAttachmentsOnce()
        val timeSessions = backupDao.getAllTimeSessionsOnce()
        val tags = backupDao.getAllTagsOnce()
        val taskTags = backupDao.getAllTaskTagsOnce()
        val prefs = preferencesRepository.preferences.value

        val root = JSONObject().apply {
            put("app", "TaskMaster")
            put("backupVersion", BACKUP_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())
            put("preferences", prefs.toJson())
            put("areas", JSONArray().apply { areas.forEach { put(it.toJson()) } })
            put("projects", JSONArray().apply { projects.forEach { put(it.toJson()) } })
            put("headings", JSONArray().apply { headings.forEach { put(it.toJson()) } })
            put("tasks", JSONArray().apply { tasks.forEach { put(it.toJson()) } })
            put("subtasks", JSONArray().apply { subtasks.forEach { put(it.toJson()) } })
            put("reminders", JSONArray().apply { reminders.forEach { put(it.toJson()) } })
            put("attachments", JSONArray().apply { attachments.forEach { put(it.toJson()) } })
            put("timeSessions", JSONArray().apply { timeSessions.forEach { put(it.toJson()) } })
            put("tags", JSONArray().apply { tags.forEach { put(it.toJson()) } })
            put("taskTags", JSONArray().apply { taskTags.forEach { put(it.toJson()) } })
        }

        val summary = BackupSummary(
            tasksCount = tasks.count { !it.isRecurringTemplate },
            areasCount = areas.size,
            projectsCount = projects.size,
            subtasksCount = subtasks.size,
            remindersCount = reminders.size
        )
        root.toString(2) to summary
    }

    suspend fun restoreFromJson(jsonText: String): BackupSummary = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonText)
        val appTag = root.optString("app", "")
        if (appTag != "TaskMaster" && !root.has("tasks")) {
            throw IllegalArgumentException("Not a valid TaskMaster backup file")
        }

        val areas = root.optJSONArray("areas").toList { it.toAreaEntity() }
        val projects = root.optJSONArray("projects").toList { it.toProjectEntity() }
        val headings = root.optJSONArray("headings").toList { it.toHeadingEntity() }
        val tasks = root.optJSONArray("tasks").toList { it.toTaskEntity() }
        val subtasks = root.optJSONArray("subtasks").toList { it.toSubtaskEntity() }
        val reminders = root.optJSONArray("reminders").toList { it.toReminderEntity() }
        val attachments = root.optJSONArray("attachments").toList { it.toAttachmentEntity() }
        val timeSessions = root.optJSONArray("timeSessions").toList { it.toTimeSessionEntity() }
        val tags = root.optJSONArray("tags").toList { it.toTagEntity() }
        val taskTags = root.optJSONArray("taskTags").toList { it.toTaskTagCrossRef() }
        val restoredPrefs = root.optJSONObject("preferences")?.toAppPreferences()

        // Cancel any currently scheduled reminders before replacing DB rows
        val existingReminders = backupDao.getAllRemindersOnce()
        existingReminders.forEach { reminderScheduler.cancelReminder(it.id) }

        transactionRunner.runInTransaction {
            backupDao.clearTaskTags()
            backupDao.clearTags()
            backupDao.clearTimeSessions()
            backupDao.clearAttachments()
            backupDao.clearReminders()
            backupDao.clearSubtasks()
            backupDao.clearTasks()
            backupDao.clearHeadings()
            backupDao.clearProjects()
            backupDao.clearAreas()

            if (areas.isNotEmpty()) backupDao.insertAreas(areas)
            if (projects.isNotEmpty()) backupDao.insertProjects(projects)
            if (headings.isNotEmpty()) backupDao.insertHeadings(headings)

            // Insert root tasks (parentTemplateId == null) before child tasks for FK safety
            val rootTasks = tasks.filter { it.parentTemplateId == null }
            val childTasks = tasks.filter { it.parentTemplateId != null }
            if (rootTasks.isNotEmpty()) backupDao.insertTasks(rootTasks)
            if (childTasks.isNotEmpty()) backupDao.insertTasks(childTasks)

            if (subtasks.isNotEmpty()) backupDao.insertSubtasks(subtasks)
            if (reminders.isNotEmpty()) backupDao.insertReminders(reminders)
            if (attachments.isNotEmpty()) backupDao.insertAttachments(attachments)
            if (timeSessions.isNotEmpty()) backupDao.insertTimeSessions(timeSessions)
            if (tags.isNotEmpty()) backupDao.insertTags(tags)
            if (taskTags.isNotEmpty()) backupDao.insertTaskTags(taskTags)
        }

        restoredPrefs?.let {
            preferencesRepository.saveAll(
                it.copy(hasSeenTutorial = preferencesRepository.preferences.value.hasSeenTutorial)
            )
        }
        widgetUpdater.refreshAllWidgets()

        // Reschedule active future reminders for open tasks
        val now = System.currentTimeMillis()
        val taskById = tasks.associateBy { it.id }
        reminders.filter { it.isEnabled && !it.isTriggered && it.triggerAtMillis > now }.forEach { rem ->
            val task = taskById[rem.taskId]
            if (task != null && task.status == TaskStatus.OPEN && task.deletedAt == null) {
                reminderScheduler.scheduleReminder(
                    reminderId = rem.id,
                    taskTitle = task.title,
                    taskNotes = task.notes,
                    triggerAtMillis = rem.triggerAtMillis
                )
            }
        }

        BackupSummary(
            tasksCount = tasks.count { !it.isRecurringTemplate },
            areasCount = areas.size,
            projectsCount = projects.size,
            subtasksCount = subtasks.size,
            remindersCount = reminders.size
        )
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return List(length()) { idx -> mapper(getJSONObject(idx)) }
    }

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (has(key) && !isNull(key)) getLong(key) else null

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) getInt(key) else null

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) getString(key) else null

    private fun AppPreferences.toJson() = JSONObject().apply {
        put("themeMode", themeMode.name)
        put("timeFormat", timeFormat.name)
        put("startOfWeek", startOfWeek.name)
        put("defaultStartScreen", defaultStartScreen.name)
        put("nlpEnabledByDefault", nlpEnabledByDefault)
        put("confirmBeforeDelete", confirmBeforeDelete)
        put("defaultPomodoroMinutes", defaultPomodoroMinutes)
        put("lastCustomPomodoroMinutes", lastCustomPomodoroMinutes)
        put("focusTimerStyle", focusTimerStyle.name)
        put("todayViewMode", todayViewMode.name)
        put("compactTaskRows", compactTaskRows)
        put("completionSoundStyle", completionSoundStyle.name)
        put("hapticsEnabled", hapticsEnabled)
    }

    private fun JSONObject.toAppPreferences() = AppPreferences(
        themeMode = optString("themeMode").let { runCatching { AppThemeMode.valueOf(it) }.getOrDefault(AppThemeMode.SYSTEM) },
        timeFormat = optString("timeFormat").let { runCatching { TimeFormatPreference.valueOf(it) }.getOrDefault(TimeFormatPreference.SYSTEM) },
        startOfWeek = optString("startOfWeek").let { runCatching { StartOfWeekPreference.valueOf(it) }.getOrDefault(StartOfWeekPreference.MONDAY) },
        defaultStartScreen = optString("defaultStartScreen").let { runCatching { DefaultStartScreen.valueOf(it) }.getOrDefault(DefaultStartScreen.INBOX) },
        nlpEnabledByDefault = optBoolean("nlpEnabledByDefault", true),
        confirmBeforeDelete = optBoolean("confirmBeforeDelete", false),
        defaultPomodoroMinutes = optInt("defaultPomodoroMinutes", 25).coerceIn(5, 120),
        lastCustomPomodoroMinutes = optInt("lastCustomPomodoroMinutes", 30).coerceIn(1, 180),
        focusTimerStyle = optString("focusTimerStyle").let {
            runCatching { FocusTimerStyle.valueOf(it) }.getOrDefault(FocusTimerStyle.RING)
        },
        todayViewMode = optString("todayViewMode").let {
            runCatching { TodayViewMode.valueOf(it) }.getOrDefault(TodayViewMode.LIST)
        },
        compactTaskRows = optBoolean("compactTaskRows", false),
        completionSoundStyle = optString("completionSoundStyle").let {
            runCatching { CompletionSoundStyle.valueOf(it) }.getOrDefault(CompletionSoundStyle.BUBBLE_POP)
        },
        hapticsEnabled = optBoolean("hapticsEnabled", true)
    )

    private fun AreaEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("notes", notes)
        put("colorHex", colorHex ?: JSONObject.NULL)
        put("iconName", iconName ?: JSONObject.NULL)
        put("sortOrder", sortOrder)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    private fun JSONObject.toAreaEntity() = AreaEntity(
        id = getLong("id"),
        title = getString("title"),
        notes = optString("notes", ""),
        colorHex = optLongOrNull("colorHex"),
        iconName = optStringOrNull("iconName"),
        sortOrder = optInt("sortOrder", 0),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        updatedAt = optLong("updatedAt", System.currentTimeMillis())
    )

    private fun ProjectEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("notes", notes)
        put("areaId", areaId ?: JSONObject.NULL)
        put("scheduleBucket", scheduleBucket.name)
        put("scheduledDateEpochDay", scheduledDateEpochDay ?: JSONObject.NULL)
        put("deadlineEpochDay", deadlineEpochDay ?: JSONObject.NULL)
        put("status", status.name)
        put("colorHex", colorHex ?: JSONObject.NULL)
        put("iconName", iconName ?: JSONObject.NULL)
        put("completedAt", completedAt ?: JSONObject.NULL)
        put("sortOrder", sortOrder)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    private fun JSONObject.toProjectEntity() = ProjectEntity(
        id = getLong("id"),
        title = getString("title"),
        notes = optString("notes", ""),
        areaId = optLongOrNull("areaId"),
        scheduleBucket = optString("scheduleBucket").let { runCatching { ScheduleBucket.valueOf(it) }.getOrDefault(ScheduleBucket.ANYTIME) },
        scheduledDateEpochDay = optLongOrNull("scheduledDateEpochDay"),
        deadlineEpochDay = optLongOrNull("deadlineEpochDay"),
        status = optString("status").let { runCatching { TaskStatus.valueOf(it) }.getOrDefault(TaskStatus.OPEN) },
        colorHex = optLongOrNull("colorHex"),
        iconName = optStringOrNull("iconName"),
        completedAt = optLongOrNull("completedAt"),
        sortOrder = optInt("sortOrder", 0),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        updatedAt = optLong("updatedAt", System.currentTimeMillis())
    )

    private fun ProjectHeadingEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("projectId", projectId)
        put("title", title)
        put("sortOrder", sortOrder)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toHeadingEntity() = ProjectHeadingEntity(
        id = getLong("id"),
        projectId = getLong("projectId"),
        title = getString("title"),
        sortOrder = optInt("sortOrder", 0),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun TaskEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("notes", notes)
        put("status", status.name)
        put("priority", priority)
        put("scheduleBucket", scheduleBucket.name)
        put("scheduledDateEpochDay", scheduledDateEpochDay ?: JSONObject.NULL)
        put("scheduledTimeMinutes", scheduledTimeMinutes ?: JSONObject.NULL)
        put("endDateEpochDay", endDateEpochDay ?: JSONObject.NULL)
        put("endTimeMinutes", endTimeMinutes ?: JSONObject.NULL)
        put("deadlineEpochDay", deadlineEpochDay ?: JSONObject.NULL)
        put("deadlineTimeMinutes", deadlineTimeMinutes ?: JSONObject.NULL)
        put("areaId", areaId ?: JSONObject.NULL)
        put("projectId", projectId ?: JSONObject.NULL)
        put("headingId", headingId ?: JSONObject.NULL)
        put("recurrenceMode", recurrenceMode.name)
        put("recurrenceFrequency", recurrenceFrequency?.name ?: JSONObject.NULL)
        put("recurrenceInterval", recurrenceInterval)
        put("recurrenceDaysOfWeekBitmask", recurrenceDaysOfWeekBitmask)
        put("recurrenceDayOfMonth", recurrenceDayOfMonth ?: JSONObject.NULL)
        put("recurrenceEndEpochDay", recurrenceEndEpochDay ?: JSONObject.NULL)
        put("isRecurringTemplate", isRecurringTemplate)
        put("parentTemplateId", parentTemplateId ?: JSONObject.NULL)
        put("sortOrder", sortOrder)
        put("completedAt", completedAt ?: JSONObject.NULL)
        put("deletedAt", deletedAt ?: JSONObject.NULL)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    private fun JSONObject.toTaskEntity() = TaskEntity(
        id = getLong("id"),
        title = getString("title"),
        notes = optString("notes", ""),
        status = optString("status").let { runCatching { TaskStatus.valueOf(it) }.getOrDefault(TaskStatus.OPEN) },
        priority = optInt("priority", 0),
        scheduleBucket = optString("scheduleBucket").let { runCatching { ScheduleBucket.valueOf(it) }.getOrDefault(ScheduleBucket.INBOX) },
        scheduledDateEpochDay = optLongOrNull("scheduledDateEpochDay"),
        scheduledTimeMinutes = optIntOrNull("scheduledTimeMinutes"),
        endDateEpochDay = optLongOrNull("endDateEpochDay"),
        endTimeMinutes = optIntOrNull("endTimeMinutes"),
        deadlineEpochDay = optLongOrNull("deadlineEpochDay"),
        deadlineTimeMinutes = optIntOrNull("deadlineTimeMinutes"),
        areaId = optLongOrNull("areaId"),
        projectId = optLongOrNull("projectId"),
        headingId = optLongOrNull("headingId"),
        recurrenceMode = optString("recurrenceMode").let { runCatching { RecurrenceMode.valueOf(it) }.getOrDefault(RecurrenceMode.NONE) },
        recurrenceFrequency = optStringOrNull("recurrenceFrequency")?.let { runCatching { RecurrenceFrequency.valueOf(it) }.getOrNull() },
        recurrenceInterval = optInt("recurrenceInterval", 1),
        recurrenceDaysOfWeekBitmask = optInt("recurrenceDaysOfWeekBitmask", 0),
        recurrenceDayOfMonth = optIntOrNull("recurrenceDayOfMonth"),
        recurrenceEndEpochDay = optLongOrNull("recurrenceEndEpochDay"),
        isRecurringTemplate = optBoolean("isRecurringTemplate", false),
        parentTemplateId = optLongOrNull("parentTemplateId"),
        sortOrder = optInt("sortOrder", 0),
        completedAt = optLongOrNull("completedAt"),
        deletedAt = optLongOrNull("deletedAt"),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        updatedAt = optLong("updatedAt", System.currentTimeMillis())
    )

    private fun SubtaskEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("taskId", taskId)
        put("title", title)
        put("isCompleted", isCompleted)
        put("sortOrder", sortOrder)
        put("completedAt", completedAt ?: JSONObject.NULL)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toSubtaskEntity() = SubtaskEntity(
        id = getLong("id"),
        taskId = getLong("taskId"),
        title = getString("title"),
        isCompleted = optBoolean("isCompleted", false),
        sortOrder = optInt("sortOrder", 0),
        completedAt = optLongOrNull("completedAt"),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun ReminderEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("taskId", taskId)
        put("triggerAtMillis", triggerAtMillis)
        put("offsetMinutesBefore", offsetMinutesBefore ?: JSONObject.NULL)
        put("isEnabled", isEnabled)
        put("isTriggered", isTriggered)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toReminderEntity() = ReminderEntity(
        id = getLong("id"),
        taskId = getLong("taskId"),
        triggerAtMillis = getLong("triggerAtMillis"),
        offsetMinutesBefore = optIntOrNull("offsetMinutesBefore"),
        isEnabled = optBoolean("isEnabled", true),
        isTriggered = optBoolean("isTriggered", false),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun AttachmentEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("taskId", taskId)
        put("type", type.name)
        put("uri", uri)
        put("displayName", displayName)
        put("mimeType", mimeType ?: JSONObject.NULL)
        put("sizeBytes", sizeBytes ?: JSONObject.NULL)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toAttachmentEntity() = AttachmentEntity(
        id = getLong("id"),
        taskId = getLong("taskId"),
        type = optString("type").let { runCatching { AttachmentType.valueOf(it) }.getOrDefault(AttachmentType.FILE) },
        uri = getString("uri"),
        displayName = getString("displayName"),
        mimeType = optStringOrNull("mimeType"),
        sizeBytes = optLongOrNull("sizeBytes"),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun TimeSessionEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("taskId", taskId ?: JSONObject.NULL)
        put("mode", mode.name)
        put("phase", phase.name)
        put("status", status.name)
        put("startedAtMillis", startedAtMillis)
        put("endedAtMillis", endedAtMillis ?: JSONObject.NULL)
        put("targetDurationSeconds", targetDurationSeconds ?: JSONObject.NULL)
        put("elapsedSeconds", elapsedSeconds)
        put("notes", notes)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toTimeSessionEntity() = TimeSessionEntity(
        id = getLong("id"),
        taskId = optLongOrNull("taskId"),
        mode = optString("mode").let { runCatching { TimeTrackingMode.valueOf(it) }.getOrDefault(TimeTrackingMode.POMODORO) },
        phase = optString("phase").let { runCatching { PomodoroPhase.valueOf(it) }.getOrDefault(PomodoroPhase.FOCUS) },
        status = optString("status").let { runCatching { TimeSessionStatus.valueOf(it) }.getOrDefault(TimeSessionStatus.COMPLETED) },
        startedAtMillis = optLong("startedAtMillis", System.currentTimeMillis()),
        endedAtMillis = optLongOrNull("endedAtMillis"),
        targetDurationSeconds = optIntOrNull("targetDurationSeconds"),
        elapsedSeconds = optInt("elapsedSeconds", 0),
        notes = optString("notes", ""),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun TagEntity.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("createdAt", createdAt)
    }

    private fun JSONObject.toTagEntity() = TagEntity(
        id = getLong("id"),
        name = getString("name"),
        createdAt = optLong("createdAt", System.currentTimeMillis())
    )

    private fun TaskTagCrossRef.toJson() = JSONObject().apply {
        put("taskId", taskId)
        put("tagId", tagId)
    }

    private fun JSONObject.toTaskTagCrossRef() = TaskTagCrossRef(
        taskId = getLong("taskId"),
        tagId = getLong("tagId")
    )

    companion object {
        const val BACKUP_VERSION = 1
    }
}
