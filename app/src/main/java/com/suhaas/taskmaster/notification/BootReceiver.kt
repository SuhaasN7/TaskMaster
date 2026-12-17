package com.suhaas.taskmaster.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.time.ClockProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Restores scheduled [AlarmManager] reminders after device reboot, app update,
 * or system clock / timezone adjustments.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: TaskRepository

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    @Inject
    lateinit var clockProvider: ClockProvider

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val activeReminders = repository.getActiveFutureRemindersWithTasks(
                    nowMillis = clockProvider.nowMillis()
                )
                activeReminders.forEach { (reminder, task) ->
                    reminderScheduler.scheduleReminder(
                        reminderId = reminder.id,
                        taskTitle = task.title,
                        taskNotes = task.notes,
                        triggerAtMillis = reminder.triggerAtMillis
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
