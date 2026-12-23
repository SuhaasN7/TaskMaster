package com.suhaas.taskmaster.widget

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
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

object WidgetRefreshHelper {
    val REFRESH_TS_KEY = longPreferencesKey("widget_refresh_ts")
    private const val TAG = "WidgetRefreshHelper"

    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val manager = GlanceAppWidgetManager(appContext)

        runCatching {
            val todayWidget = TodayTasksWidget()
            val todayIds = manager.getGlanceIds(TodayTasksWidget::class.java)
            todayIds.forEach { glanceId ->
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply { this[REFRESH_TS_KEY] = now }
                }
                todayWidget.update(appContext, glanceId)
            }
        }.onFailure { Log.w(TAG, "Failed to update TodayTasksWidget", it) }

        runCatching {
            val statsWidget = DailyStatsWidget()
            val statsIds = manager.getGlanceIds(DailyStatsWidget::class.java)
            statsIds.forEach { glanceId ->
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply { this[REFRESH_TS_KEY] = now }
                }
                statsWidget.update(appContext, glanceId)
            }
        }.onFailure { Log.w(TAG, "Failed to update DailyStatsWidget", it) }
    }
}

@Singleton
class AndroidWidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) : WidgetUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun refreshAllWidgets() {
        scope.launch {
            WidgetRefreshHelper.refreshAll(context)
        }
    }
}
