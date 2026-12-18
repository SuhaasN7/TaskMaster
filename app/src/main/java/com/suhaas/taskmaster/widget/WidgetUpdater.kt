package com.suhaas.taskmaster.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface WidgetUpdater {
    fun refreshAllWidgets()
}

object NoOpWidgetUpdater : WidgetUpdater {
    override fun refreshAllWidgets() = Unit
}

@Singleton
class AndroidWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) : WidgetUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun refreshAllWidgets() {
        scope.launch {
            runCatching { TodayTasksWidget().updateAll(context) }
            runCatching { DailyStatsWidget().updateAll(context) }
        }
    }
}
