package com.suhaas.taskmaster.data.preferences

import android.content.Context
import android.text.format.DateFormat
import com.suhaas.taskmaster.domain.model.AppPreferences
import com.suhaas.taskmaster.domain.model.AppThemeMode
import com.suhaas.taskmaster.domain.model.CompletionSoundStyle
import com.suhaas.taskmaster.domain.model.DefaultStartScreen
import com.suhaas.taskmaster.domain.model.FocusTimerStyle
import com.suhaas.taskmaster.domain.model.StartOfWeekPreference
import com.suhaas.taskmaster.domain.model.TimeFormatPreference
import com.suhaas.taskmaster.domain.model.TodayViewMode
import com.suhaas.taskmaster.ui.screens.use24HourClockGlobal
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    init {
        syncGlobalTimeFormat(_preferences.value.timeFormat)
    }

    private fun loadPreferences(): AppPreferences {
        return AppPreferences(
            themeMode = prefs.getString(KEY_THEME_MODE, null)
                ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?.takeUnless { it == AppThemeMode.E_INK }
                ?: AppThemeMode.SYSTEM,
            timeFormat = prefs.getString(KEY_TIME_FORMAT, null)
                ?.let { runCatching { TimeFormatPreference.valueOf(it) }.getOrNull() }
                ?: TimeFormatPreference.SYSTEM,
            startOfWeek = prefs.getString(KEY_START_OF_WEEK, null)
                ?.let { runCatching { StartOfWeekPreference.valueOf(it) }.getOrNull() }
                ?: StartOfWeekPreference.MONDAY,
            defaultStartScreen = prefs.getString(KEY_DEFAULT_START_SCREEN, null)
                ?.let { runCatching { DefaultStartScreen.valueOf(it) }.getOrNull() }
                ?: DefaultStartScreen.INBOX,
            nlpEnabledByDefault = prefs.getBoolean(KEY_NLP_DEFAULT, true),
            confirmBeforeDelete = prefs.getBoolean(KEY_CONFIRM_DELETE, false),
            defaultPomodoroMinutes = prefs.getInt(KEY_POMODORO_MINUTES, 25).coerceIn(5, 120),
            lastCustomPomodoroMinutes = prefs.getInt(KEY_CUSTOM_POMODORO_MINUTES, 30).coerceIn(1, 180),
            focusTimerStyle = prefs.getString(KEY_FOCUS_TIMER_STYLE, null)
                ?.let { runCatching { FocusTimerStyle.valueOf(it) }.getOrNull() }
                ?: FocusTimerStyle.RING,
            todayViewMode = prefs.getString(KEY_TODAY_VIEW_MODE, null)
                ?.let { runCatching { TodayViewMode.valueOf(it) }.getOrNull() }
                ?: TodayViewMode.LIST,
            compactTaskRows = prefs.getBoolean(KEY_COMPACT_ROWS, false),
            completionSoundStyle = prefs.getString(KEY_COMPLETION_SOUND, null)
                ?.let { runCatching { CompletionSoundStyle.valueOf(it) }.getOrNull() }
                ?: CompletionSoundStyle.BUBBLE_POP,
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
            hasSeenTutorial = prefs.getBoolean(KEY_HAS_SEEN_TUTORIAL, false)
        )
    }

    fun update(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_preferences.value)
        saveAll(next)
    }

    fun saveAll(next: AppPreferences) {
        prefs.edit()
            .putString(KEY_THEME_MODE, next.themeMode.name)
            .putString(KEY_TIME_FORMAT, next.timeFormat.name)
            .putString(KEY_START_OF_WEEK, next.startOfWeek.name)
            .putString(KEY_DEFAULT_START_SCREEN, next.defaultStartScreen.name)
            .putBoolean(KEY_NLP_DEFAULT, next.nlpEnabledByDefault)
            .putBoolean(KEY_CONFIRM_DELETE, next.confirmBeforeDelete)
            .putInt(KEY_POMODORO_MINUTES, next.defaultPomodoroMinutes)
            .putInt(KEY_CUSTOM_POMODORO_MINUTES, next.lastCustomPomodoroMinutes)
            .putString(KEY_FOCUS_TIMER_STYLE, next.focusTimerStyle.name)
            .putString(KEY_TODAY_VIEW_MODE, next.todayViewMode.name)
            .putBoolean(KEY_COMPACT_ROWS, next.compactTaskRows)
            .putString(KEY_COMPLETION_SOUND, next.completionSoundStyle.name)
            .putBoolean(KEY_HAPTICS_ENABLED, next.hapticsEnabled)
            .putBoolean(KEY_HAS_SEEN_TUTORIAL, next.hasSeenTutorial)
            .apply()
        syncGlobalTimeFormat(next.timeFormat)
        _preferences.value = next
    }

    fun markTutorialSeen() {
        update { it.copy(hasSeenTutorial = true) }
    }

    fun setLastCustomPomodoroMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 180)
        update { it.copy(lastCustomPomodoroMinutes = clamped) }
    }

    fun setFocusTimerStyle(style: FocusTimerStyle) {
        update { it.copy(focusTimerStyle = style) }
    }

    fun setTodayViewMode(mode: TodayViewMode) {
        update { it.copy(todayViewMode = mode) }
    }

    fun resolveUse24Hour(format: TimeFormatPreference = _preferences.value.timeFormat): Boolean =
        when (format) {
            TimeFormatPreference.SYSTEM -> DateFormat.is24HourFormat(context)
            TimeFormatPreference.TWELVE_HOUR -> false
            TimeFormatPreference.TWENTY_FOUR_HOUR -> true
        }

    private fun syncGlobalTimeFormat(format: TimeFormatPreference) {
        use24HourClockGlobal = resolveUse24Hour(format)
    }

    companion object {
        private const val PREFS_NAME = "taskmaster_preferences"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_TIME_FORMAT = "time_format"
        private const val KEY_START_OF_WEEK = "start_of_week"
        private const val KEY_DEFAULT_START_SCREEN = "default_start_screen"
        private const val KEY_NLP_DEFAULT = "nlp_enabled_by_default"
        private const val KEY_CONFIRM_DELETE = "confirm_before_delete"
        private const val KEY_POMODORO_MINUTES = "default_pomodoro_minutes"
        private const val KEY_CUSTOM_POMODORO_MINUTES = "last_custom_pomodoro_minutes"
        private const val KEY_FOCUS_TIMER_STYLE = "focus_timer_style"
        private const val KEY_TODAY_VIEW_MODE = "today_view_mode"
        private const val KEY_COMPACT_ROWS = "compact_task_rows"
        private const val KEY_COMPLETION_SOUND = "completion_sound_style"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_HAS_SEEN_TUTORIAL = "has_seen_tutorial"
    }
}
