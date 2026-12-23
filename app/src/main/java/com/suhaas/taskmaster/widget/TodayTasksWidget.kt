package com.suhaas.taskmaster.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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
import com.suhaas.taskmaster.R
import com.suhaas.taskmaster.audio.SoundCue
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.TaskStatus
import kotlinx.coroutines.flow.first

private val TASK_ID_KEY = ActionParameters.Key<Long>("widget_task_id")

class TodayTasksWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = WidgetDataLoader.entryPoint(context)
        val repository = ep.taskRepository()
        val prefsRepo = ep.preferencesRepository()
        val clock = ep.clockProvider()
        val initialTasks = runCatching { repository.getTasks().first() }.getOrDefault(emptyList())

        provideContent {
            // Observe refresh token so explicit updateAppWidgetState bumps always recompose
            val prefsState = currentState<Preferences>()
            val _refreshTick = prefsState[WidgetRefreshHelper.REFRESH_TS_KEY] ?: 0L

            // Collect live Room Flow so changes made while the Glance session is active appear immediately
            val liveTasks by repository.getTasks().collectAsState(initial = initialTasks)
            val appPrefs by prefsRepo.preferences.collectAsState()
            val use24Hour = prefsRepo.resolveUse24Hour(appPrefs.timeFormat)

            val snapshot = WidgetDataLoader.buildTodayWidgetSnapshot(
                allTasks = liveTasks,
                todayEpochDay = clock.today().toEpochDay(),
                zoneId = clock.zoneId(),
                use24Hour = use24Hour,
                maxItems = 12
            )
            // Keep reference used cleanly
            if (_refreshTick >= 0L) {
                TodayWidgetContent(context = context, snapshot = snapshot)
            }
        }
    }
}

class TodayTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayTasksWidget()
}

class CompleteTaskWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[TASK_ID_KEY] ?: return
        val ep = WidgetDataLoader.entryPoint(context)
        val repository = ep.taskRepository()
        val task = repository.getTaskById(taskId).first()
            ?: repository.getTaskSnapshot(taskId)
            ?: return

        if (task.status == TaskStatus.OPEN && !task.isDeleted) {
            repository.toggleComplete(task, completionDate = ep.clockProvider().today())
            task.reminders.forEach { rem -> ep.reminderScheduler().cancelReminder(rem.id) }
            ep.feedbackManager().playCue(SoundCue.TASK_COMPLETE)
        }

        WidgetRefreshHelper.refreshAll(context)
    }
}

@Composable
private fun TodayWidgetContent(
    context: Context,
    snapshot: TodayWidgetSnapshot
) {
    val bgColor = ColorProvider(day = Color(0xFFFAFAFA), night = Color(0xFF141619))
    val cardColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1F24))
    val textPrimary = ColorProvider(day = Color(0xFF1A1A1A), night = Color(0xFFF2F4F8))
    val textSecondary = ColorProvider(day = Color(0xFF8E8E93), night = Color(0xFF9AA0AA))
    val blueAccent = ColorProvider(day = Color(0xFF3D7BF5), night = Color(0xFF5B92FF))
    val redAccent = ColorProvider(day = Color(0xFFE53935), night = Color(0xFFFF6B6B))
    val amberAccent = ColorProvider(day = Color(0xFFF59E0B), night = Color(0xFFFBBF24))
    val greenAccent = ColorProvider(day = Color(0xFF22C55E), night = Color(0xFF4ADE80))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(22.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Header Row: Star + Today + Quick Add (+)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(WidgetLaunchContract.createOpenTodayIntent(context)))
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_star),
                    contentDescription = "Today",
                    modifier = GlanceModifier.size(20.dp)
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = "Today",
                    style = TextStyle(
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                if (snapshot.totalOpenCount > 0) {
                    Spacer(GlanceModifier.width(7.dp))
                    Text(
                        text = snapshot.totalOpenCount.toString(),
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .size(32.dp)
                    .background(blueAccent)
                    .cornerRadius(16.dp)
                    .clickable(actionStartActivity(WidgetLaunchContract.createQuickAddTodayIntent(context)))
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_add),
                    contentDescription = "Quick add task",
                    modifier = GlanceModifier.size(18.dp)
                )
            }
        }

        Spacer(GlanceModifier.height(10.dp))

        if (snapshot.openTasks.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(WidgetLaunchContract.createOpenTodayIntent(context)))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        provider = ImageProvider(
                            if (snapshot.completedTodayCount > 0) R.drawable.ic_widget_done else R.drawable.ic_widget_star
                        ),
                        contentDescription = null,
                        modifier = GlanceModifier.size(26.dp)
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        text = if (snapshot.completedTodayCount > 0) "All done for today" else "No tasks for today",
                        style = TextStyle(
                            color = if (snapshot.completedTodayCount > 0) greenAccent else textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = if (snapshot.completedTodayCount > 0) {
                            "${snapshot.completedTodayCount} completed"
                        } else {
                            "Tap + to add a task"
                        },
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(
                    items = snapshot.openTasks,
                    itemId = { it.id }
                ) { item ->
                    val ringColor = when (item.priority) {
                        Priority.HIGH -> redAccent
                        Priority.MEDIUM -> amberAccent
                        Priority.LOW -> blueAccent
                        Priority.NONE -> textSecondary
                    }
                    Box(modifier = GlanceModifier.padding(bottom = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(cardColor)
                                .cornerRadius(12.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = GlanceModifier
                                    .size(28.dp)
                                    .clickable(
                                        actionRunCallback<CompleteTaskWidgetAction>(
                                            actionParametersOf(TASK_ID_KEY to item.id)
                                        )
                                    )
                            ) {
                                Image(
                                    provider = ImageProvider(R.drawable.ic_widget_check_ring),
                                    contentDescription = "Complete ${item.title}",
                                    colorFilter = ColorFilter.tint(ringColor),
                                    modifier = GlanceModifier.size(20.dp)
                                )
                            }
                            Spacer(GlanceModifier.width(8.dp))
                            Column(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .clickable(
                                        actionStartActivity(
                                            WidgetLaunchContract.createOpenTaskIntent(context, item.id)
                                        )
                                    )
                            ) {
                                Text(
                                    text = item.title,
                                    style = TextStyle(
                                        color = textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                                if (item.subtitle.isNotEmpty()) {
                                    Text(
                                        text = item.subtitle,
                                        style = TextStyle(
                                            color = if (item.isOverdue) redAccent else textSecondary,
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
