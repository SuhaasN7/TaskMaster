package com.suhaas.taskmaster.domain.model

import java.time.DayOfWeek

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    E_INK("E-Ink")
}

enum class TimeFormatPreference(val label: String) {
    SYSTEM("System"),
    TWELVE_HOUR("12-hour"),
    TWENTY_FOUR_HOUR("24-hour")
}

enum class StartOfWeekPreference(val label: String, val dayOfWeek: DayOfWeek) {
    MONDAY("Mon", DayOfWeek.MONDAY),
    SUNDAY("Sun", DayOfWeek.SUNDAY),
    SATURDAY("Sat", DayOfWeek.SATURDAY);

    fun orderedDaysOfWeek(): List<DayOfWeek> {
        val all = DayOfWeek.entries
        val startIdx = all.indexOf(dayOfWeek)
        return all.drop(startIdx) + all.take(startIdx)
    }
}

enum class DefaultStartScreen(val label: String) {
    INBOX("Inbox"),
    TODAY("Today")
}

enum class CompletionSoundStyle(val label: String) {
    BUBBLE_POP("Bubble Pop"),
    WARM_POP("Warm Pop"),
    GLASS_CHIME("Glass Chime"),
    MARIMBA("Marimba"),
    OFF("Off")
}

enum class FocusTimerStyle(val label: String) {
    RING("Ring"),
    FLIP_CLOCK("Flip Clock")
}

enum class TodayViewMode(val label: String) {
    LIST("List"),
    TIMELINE("Timeline")
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val timeFormat: TimeFormatPreference = TimeFormatPreference.SYSTEM,
    val startOfWeek: StartOfWeekPreference = StartOfWeekPreference.MONDAY,
    val defaultStartScreen: DefaultStartScreen = DefaultStartScreen.INBOX,
    val nlpEnabledByDefault: Boolean = true,
    val confirmBeforeDelete: Boolean = false,
    val defaultPomodoroMinutes: Int = 25,
    val lastCustomPomodoroMinutes: Int = 30,
    val focusTimerStyle: FocusTimerStyle = FocusTimerStyle.RING,
    val todayViewMode: TodayViewMode = TodayViewMode.LIST,
    val compactTaskRows: Boolean = false,
    val completionSoundStyle: CompletionSoundStyle = CompletionSoundStyle.BUBBLE_POP,
    val hapticsEnabled: Boolean = true,
    val hasSeenTutorial: Boolean = false
)
