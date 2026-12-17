package com.suhaas.taskmaster.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.suhaas.taskmaster.MainActivity
import com.suhaas.taskmaster.R
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.TaskStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: TaskRepository

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, 0L)
        val fallbackTitle = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Task Reminder"
        val fallbackNotes = intent.getStringExtra(EXTRA_TASK_NOTES).orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                var resolvedTitle = fallbackTitle
                var resolvedNotes = fallbackNotes
                var shouldNotify = true

                if (reminderId > 0L) {
                    val reminder = repository.getReminderById(reminderId)
                    if (reminder == null || !reminder.isEnabled) {
                        shouldNotify = false
                    } else {
                        repository.markReminderTriggered(reminderId)
                        val task = repository.getTaskSnapshot(reminder.taskId)
                        if (task == null || task.status != TaskStatus.OPEN) {
                            shouldNotify = false
                        } else {
                            resolvedTitle = task.title
                            resolvedNotes = task.notes
                        }
                    }
                }

                if (shouldNotify) {
                    postReminderNotification(
                        context = context,
                        reminderId = reminderId,
                        title = resolvedTitle,
                        notes = resolvedNotes
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postReminderNotification(
        context: Context,
        reminderId: Long,
        title: String,
        notes: String
    ) {
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(notes.ifBlank { "Scheduled reminder" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted on Android 13+; ignore safely.
        }
    }

    companion object {
        const val CHANNEL_ID = "taskmaster_reminders"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_TASK_NOTES = "extra_task_notes"

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Task Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifications for scheduled task reminders"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
