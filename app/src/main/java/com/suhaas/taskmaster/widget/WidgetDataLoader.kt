package com.suhaas.taskmaster.widget

import android.content.Context
import android.content.Intent
import com.suhaas.taskmaster.MainActivity
import com.suhaas.taskmaster.audio.FeedbackManager
import com.suhaas.taskmaster.data.preferences.AppPreferencesRepository
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.PomodoroPhase
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.time.ClockProvider
import com.suhaas.taskmaster.notification.ReminderScheduler
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId

data class WidgetTaskItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    val priority: Priority,
    val isOverdue: Boolean,
    val isEvening: Boolean
)

data class TodayWidgetSnapshot(
    val openTasks: List<WidgetTaskItem>,
    val completedTodayCount: Int,
    val totalOpenCount: Int
)

data class DailyStatsWidgetSnapshot(
    val completedToday: Int,
    val currentStreakDays: Int,
    val focusedSecondsToday: Int,
    val openTodayCount: Int
)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun taskRepository(): TaskRepository
    fun reminderScheduler(): ReminderScheduler
    fun clockProvider(): ClockProvider
    fun preferencesRepository(): AppPreferencesRepository
    fun feedbackManager(): FeedbackManager
}

object WidgetLaunchContract {
    const val EXTRA_WIDGET_ACTION = "extra_widget_action"
    const val EXTRA_OPEN_TASK_ID = "extra_widget_open_task_id"

    const val ACTION_OPEN_TODAY = "open_today"
    const val ACTION_QUICK_ADD_TODAY = "quick_add_today"
    const val ACTION_OPEN_LOGBOOK = "open_logbook"

    fun createOpenTodayIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = "com.suhaas.taskmaster.widget.OPEN_TODAY"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_TODAY)
        }

    fun createQuickAddTodayIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = "com.suhaas.taskmaster.widget.QUICK_ADD_TODAY"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_ACTION, ACTION_QUICK_ADD_TODAY)
        }

    fun createOpenTaskIntent(context: Context, taskId: Long): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = "com.suhaas.taskmaster.widget.OPEN_TASK_$taskId"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_TODAY)
            putExtra(EXTRA_OPEN_TASK_ID, taskId)
        }

    fun createOpenLogbookIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = "com.suhaas.taskmaster.widget.OPEN_LOGBOOK"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_LOGBOOK)
        }
}

object WidgetDataLoader {

    fun entryPoint(context: Context): WidgetEntryPoint =
        EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

    suspend fun loadTodaySnapshot(context: Context, maxItems: Int = 12): TodayWidgetSnapshot {
        val ep = entryPoint(context)
        val clock = ep.clockProvider()
        val todayDay = clock.today().toEpochDay()
        val zone = clock.zoneId()
        val use24Hour = ep.preferencesRepository().resolveUse24Hour()
        val allTasks = ep.taskRepository().getTasks().first()
        return buildTodayWidgetSnapshot(
            allTasks = allTasks,
            todayEpochDay = todayDay,
            zoneId = zone,
            use24Hour = use24Hour,
            maxItems = maxItems
        )
    }

    suspend fun loadDailyStatsSnapshot(context: Context): DailyStatsWidgetSnapshot {
        val ep = entryPoint(context)
        val clock = ep.clockProvider()
        val todayDay = clock.today().toEpochDay()
        val zone = clock.zoneId()
        val allTasks = ep.taskRepository().getTasks().first()
        val allSessions = ep.taskRepository().getSessionsInRange(0L, Long.MAX_VALUE).first()
        return buildDailyStatsWidgetSnapshot(
            allTasks = allTasks,
            allSessions = allSessions,
            todayEpochDay = todayDay,
            zoneId = zone
        )
    }

    internal fun buildTodayWidgetSnapshot(
        allTasks: List<Task>,
        todayEpochDay: Long,
        zoneId: ZoneId,
        use24Hour: Boolean = false,
        maxItems: Int = 12
    ): TodayWidgetSnapshot {
        val active = allTasks.filter { !it.isDeleted }
        val openDay = active.filter { task ->
            val isOverdue = task.scheduledDateEpochDay != null && task.scheduledDateEpochDay < todayEpochDay
            task.status == TaskStatus.OPEN &&
                !isOverdue &&
                task.scheduleBucket != ScheduleBucket.EVENING &&
                (task.scheduledDateEpochDay == todayEpochDay ||
                    (task.scheduleBucket == ScheduleBucket.TODAY && task.scheduledDateEpochDay == null))
        }.sortedWith(
            compareBy<Task> { it.scheduledTimeMinutes ?: Int.MAX_VALUE }
                .thenBy { it.endTimeMinutes ?: Int.MAX_VALUE }
                .thenBy { it.sortOrder }
                .thenByDescending { it.priority.level }
        )
        val openEvening = active.filter { task ->
            val isOverdue = task.scheduledDateEpochDay != null && task.scheduledDateEpochDay < todayEpochDay
            task.status == TaskStatus.OPEN &&
                !isOverdue &&
                task.scheduleBucket == ScheduleBucket.EVENING
        }.sortedWith(
            compareBy<Task> { it.scheduledTimeMinutes ?: Int.MAX_VALUE }
                .thenBy { it.endTimeMinutes ?: Int.MAX_VALUE }
                .thenBy { it.sortOrder }
                .thenByDescending { it.priority.level }
        )
        val combinedOpen = openDay + openEvening

        val completedToday = active.count { task ->
            if (task.status != TaskStatus.COMPLETED) return@count false
            val ts = task.completedAt ?: return@count false
            val day = Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate().toEpochDay()
            day == todayEpochDay
        }

        val items = combinedOpen.take(maxItems).map { task ->
            val isOverdue = (task.scheduledDateEpochDay != null && task.scheduledDateEpochDay < todayEpochDay) ||
                (task.deadlineEpochDay != null && task.deadlineEpochDay < todayEpochDay)
            val isEvening = task.scheduleBucket == ScheduleBucket.EVENING
            val parts = buildList {
                if (isOverdue) add("Overdue")
                else if (isEvening) add("This Evening")
                task.scheduledTimeMinutes?.let { add(formatTimeMinutes(it, use24Hour)) }
                val origin = task.project?.title ?: task.area?.title
                if (!origin.isNullOrBlank()) add(origin)
            }
            WidgetTaskItem(
                id = task.id,
                title = task.title,
                subtitle = parts.joinToString(" · "),
                priority = task.priority,
                isOverdue = isOverdue,
                isEvening = isEvening
            )
        }

        return TodayWidgetSnapshot(
            openTasks = items,
            completedTodayCount = completedToday,
            totalOpenCount = combinedOpen.size
        )
    }

    internal fun buildDailyStatsWidgetSnapshot(
        allTasks: List<Task>,
        allSessions: List<TimeSession>,
        todayEpochDay: Long,
        zoneId: ZoneId
    ): DailyStatsWidgetSnapshot {
        val active = allTasks.filter { !it.isDeleted }
        val completedTasks = active.filter { it.status == TaskStatus.COMPLETED }
        val completedDays = completedTasks.mapNotNull { t ->
            t.completedAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate().toEpochDay() }
        }.toSet()
        val completedToday = completedTasks.count { t ->
            val ts = t.completedAt ?: return@count false
            Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate().toEpochDay() == todayEpochDay
        }
        val focusedSecondsToday = allSessions
            .filter { session ->
                (session.phase == PomodoroPhase.FOCUS || session.phase == PomodoroPhase.FREE_TRACK) &&
                    Instant.ofEpochMilli(session.startedAtMillis).atZone(zoneId).toLocalDate().toEpochDay() == todayEpochDay
            }
            .sumOf { it.elapsedSeconds }

        var streak = 0
        var cursor = if (todayEpochDay in completedDays) todayEpochDay else todayEpochDay - 1
        while (cursor in completedDays) {
            streak++
            cursor--
        }

        val openToday = active.count { task ->
            val isOverdue = task.scheduledDateEpochDay != null && task.scheduledDateEpochDay < todayEpochDay
            task.status == TaskStatus.OPEN && !isOverdue && (
                task.scheduledDateEpochDay == todayEpochDay ||
                    ((task.scheduleBucket == ScheduleBucket.TODAY || task.scheduleBucket == ScheduleBucket.EVENING) &&
                        task.scheduledDateEpochDay == null)
                )
        }

        return DailyStatsWidgetSnapshot(
            completedToday = completedToday,
            currentStreakDays = streak,
            focusedSecondsToday = focusedSecondsToday,
            openTodayCount = openToday
        )
    }

    fun formatFocusSummary(seconds: Int): String {
        if (seconds <= 0) return "0m"
        val totalMins = seconds / 60
        if (totalMins < 1) return "<1m"
        val hours = totalMins / 60
        val mins = totalMins % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }
}
