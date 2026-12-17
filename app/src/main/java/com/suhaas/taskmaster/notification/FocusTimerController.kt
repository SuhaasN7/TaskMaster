package com.suhaas.taskmaster.notification

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.suhaas.taskmaster.domain.model.TimeSession
import com.suhaas.taskmaster.domain.model.TimeSessionStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface FocusTimerController {
    fun syncSession(session: TimeSession?, taskTitle: String?)
}

@Singleton
class AndroidFocusTimerController @Inject constructor(
    @ApplicationContext private val context: Context
) : FocusTimerController {

    private var lastSyncedKey: String? = null

    override fun syncSession(session: TimeSession?, taskTitle: String?) {
        if (session == null || session.status != TimeSessionStatus.RUNNING) {
            if (lastSyncedKey != null) {
                lastSyncedKey = null
                context.stopService(Intent(context, FocusTimerService::class.java))
            }
            return
        }

        val key = "${session.id}:${session.startedAtMillis}:${session.elapsedSeconds}:${session.phase}:${taskTitle.orEmpty()}"
        if (key == lastSyncedKey) return
        lastSyncedKey = key

        val intent = FocusTimerService.createSyncIntent(
            context = context,
            taskTitle = taskTitle
        )
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (_: IllegalStateException) {
            // App may not be permitted to launch an FGS from a background transition;
            // wall-clock calculation in TimeSession still preserves exact elapsed time.
            lastSyncedKey = null
        }
    }
}
