package com.suhaas.taskmaster.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.suhaas.taskmaster.R
import kotlinx.coroutines.flow.first

class DailyStatsWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = WidgetDataLoader.entryPoint(context)
        val repository = ep.taskRepository()
        val clock = ep.clockProvider()
        val initialTasks = runCatching { repository.getTasks().first() }.getOrDefault(emptyList())
        val initialSessions = runCatching { repository.getSessionsInRange(0L, Long.MAX_VALUE).first() }.getOrDefault(emptyList())

        provideContent {
            val prefsState = currentState<Preferences>()
            val _refreshTick = prefsState[WidgetRefreshHelper.REFRESH_TS_KEY] ?: 0L

            val liveTasks by repository.getTasks().collectAsState(initial = initialTasks)
            val liveSessions by repository.getSessionsInRange(0L, Long.MAX_VALUE).collectAsState(initial = initialSessions)

            val snapshot = WidgetDataLoader.buildDailyStatsWidgetSnapshot(
                allTasks = liveTasks,
                allSessions = liveSessions,
                todayEpochDay = clock.today().toEpochDay(),
                zoneId = clock.zoneId()
            )
            if (_refreshTick >= 0L) {
                DailyStatsWidgetContent(context = context, snapshot = snapshot)
            }
        }
    }
}

class DailyStatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyStatsWidget()
}

@Composable
private fun DailyStatsWidgetContent(
    context: Context,
    snapshot: DailyStatsWidgetSnapshot
) {
    val bgColor = ColorProvider(day = Color(0xFFFAFAFA), night = Color(0xFF141619))
    val tileColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1F24))
    val textPrimary = ColorProvider(day = Color(0xFF1A1A1A), night = Color(0xFFF2F4F8))
    val textSecondary = ColorProvider(day = Color(0xFF8E8E93), night = Color(0xFF9AA0AA))
    val blueAccent = ColorProvider(day = Color(0xFF3D7BF5), night = Color(0xFF5B92FF))
    val greenAccent = ColorProvider(day = Color(0xFF22C55E), night = Color(0xFF4ADE80))
    val amberAccent = ColorProvider(day = Color(0xFFF59E0B), night = Color(0xFFFBBF24))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(22.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clickable(actionStartActivity(WidgetLaunchContract.createOpenLogbookIntent(context)))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier.fillMaxWidth()
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Daily Focus",
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (snapshot.openTodayCount == 0) {
                        "All clear today"
                    } else {
                        "${snapshot.openTodayCount} left today"
                    },
                    style = TextStyle(
                        color = textSecondary,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .size(30.dp)
                    .background(blueAccent)
                    .cornerRadius(15.dp)
                    .clickable(actionStartActivity(WidgetLaunchContract.createQuickAddTodayIntent(context)))
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_add),
                    contentDescription = "Quick add task",
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        }

        Spacer(GlanceModifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier.fillMaxWidth().defaultWeight()
        ) {
            StatMetricTile(
                iconRes = R.drawable.ic_widget_done,
                value = snapshot.completedToday.toString(),
                label = "Done",
                valueColor = greenAccent,
                labelColor = textSecondary,
                tileColor = tileColor,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(8.dp))
            StatMetricTile(
                iconRes = R.drawable.ic_widget_sparkles,
                value = "${snapshot.currentStreakDays}d",
                label = "Streak",
                valueColor = amberAccent,
                labelColor = textSecondary,
                tileColor = tileColor,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(8.dp))
            StatMetricTile(
                iconRes = R.drawable.ic_widget_timer,
                value = WidgetDataLoader.formatFocusSummary(snapshot.focusedSecondsToday),
                label = "Focus",
                valueColor = blueAccent,
                labelColor = textSecondary,
                tileColor = tileColor,
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

@Composable
private fun StatMetricTile(
    iconRes: Int,
    value: String,
    label: String,
    valueColor: GlanceColorProvider,
    labelColor: GlanceColorProvider,
    tileColor: GlanceColorProvider,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(tileColor)
            .cornerRadius(14.dp)
            .padding(horizontal = 6.dp, vertical = 10.dp)
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = label,
            modifier = GlanceModifier.size(16.dp)
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = value,
            style = TextStyle(
                color = valueColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Text(
            text = label,
            style = TextStyle(
                color = labelColor,
                fontSize = 11.sp
            ),
            maxLines = 1
        )
    }
}
