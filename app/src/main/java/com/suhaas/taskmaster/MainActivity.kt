package com.suhaas.taskmaster

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.audio.FeedbackManager
import com.suhaas.taskmaster.audio.LocalFeedbackManager
import com.suhaas.taskmaster.data.preferences.AppPreferencesRepository
import com.suhaas.taskmaster.domain.model.AppThemeMode
import com.suhaas.taskmaster.ui.navigation.AppNavigation
import com.suhaas.taskmaster.ui.navigation.WidgetLaunchRequest
import com.suhaas.taskmaster.ui.theme.TaskMasterTheme
import com.suhaas.taskmaster.widget.WidgetLaunchContract
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: AppPreferencesRepository

    @Inject
    lateinit var feedbackManager: FeedbackManager

    private val pendingWidgetLaunch = mutableStateOf<WidgetLaunchRequest?>(null)

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleWidgetIntent(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkBars = when (prefs.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT, AppThemeMode.E_INK -> false
                AppThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(useDarkBars) {
                if (useDarkBars) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            TaskMasterTheme(
                themeMode = prefs.themeMode,
                preferences = prefs
            ) {
                CompositionLocalProvider(LocalFeedbackManager provides feedbackManager) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AppNavigation(
                            widgetLaunchRequest = pendingWidgetLaunch.value,
                            onConsumeWidgetLaunchRequest = { pendingWidgetLaunch.value = null },
                            onMarkTutorialSeen = { preferencesRepository.markTutorialSeen() },
                            onCustomPomodoroMinutesChange = { minutes ->
                                preferencesRepository.setLastCustomPomodoroMinutes(minutes)
                            },
                            onFocusTimerStyleChange = { style ->
                                preferencesRepository.setFocusTimerStyle(style)
                            },
                            onTodayViewModeChange = { mode ->
                                preferencesRepository.setTodayViewMode(mode)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val action = intent?.getStringExtra(WidgetLaunchContract.EXTRA_WIDGET_ACTION) ?: return
        val taskId = intent.getLongExtra(WidgetLaunchContract.EXTRA_OPEN_TASK_ID, -1L).takeIf { it > 0L }
        pendingWidgetLaunch.value = WidgetLaunchRequest(action = action, taskId = taskId)
        intent.removeExtra(WidgetLaunchContract.EXTRA_WIDGET_ACTION)
        intent.removeExtra(WidgetLaunchContract.EXTRA_OPEN_TASK_ID)
    }
}
