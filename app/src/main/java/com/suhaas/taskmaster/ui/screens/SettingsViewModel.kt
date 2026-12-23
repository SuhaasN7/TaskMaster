package com.suhaas.taskmaster.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.suhaas.taskmaster.audio.FeedbackManager
import com.suhaas.taskmaster.data.backup.BackupSummary
import com.suhaas.taskmaster.data.backup.TaskMasterBackupManager
import com.suhaas.taskmaster.data.preferences.AppPreferencesRepository
import com.suhaas.taskmaster.domain.model.AppPreferences
import com.suhaas.taskmaster.domain.model.AppThemeMode
import com.suhaas.taskmaster.domain.model.CompletionSoundStyle
import com.suhaas.taskmaster.domain.model.DefaultStartScreen
import com.suhaas.taskmaster.domain.model.FocusTimerStyle
import com.suhaas.taskmaster.domain.model.StartOfWeekPreference
import com.suhaas.taskmaster.domain.model.TimeFormatPreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data object Working : BackupUiState
    data class Success(val message: String) : BackupUiState
    data class Error(val message: String) : BackupUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
    private val backupManager: TaskMasterBackupManager,
    private val feedbackManager: FeedbackManager
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences

    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        preferencesRepository.update { it.copy(themeMode = mode) }
    }

    fun setTimeFormat(format: TimeFormatPreference) {
        preferencesRepository.update { it.copy(timeFormat = format) }
    }

    fun setStartOfWeek(start: StartOfWeekPreference) {
        preferencesRepository.update { it.copy(startOfWeek = start) }
    }

    fun setDefaultStartScreen(screen: DefaultStartScreen) {
        preferencesRepository.update { it.copy(defaultStartScreen = screen) }
    }

    fun setNlpEnabledByDefault(enabled: Boolean) {
        preferencesRepository.update { it.copy(nlpEnabledByDefault = enabled) }
    }

    fun setConfirmBeforeDelete(confirm: Boolean) {
        preferencesRepository.update { it.copy(confirmBeforeDelete = confirm) }
    }

    fun setDefaultPomodoroMinutes(minutes: Int) {
        preferencesRepository.update { it.copy(defaultPomodoroMinutes = minutes.coerceIn(5, 120)) }
    }

    fun setFocusTimerStyle(style: FocusTimerStyle) {
        preferencesRepository.update { it.copy(focusTimerStyle = style) }
    }

    fun setCompactTaskRows(compact: Boolean) {
        preferencesRepository.update { it.copy(compactTaskRows = compact) }
    }

    fun setCompletionSoundStyle(style: CompletionSoundStyle) {
        preferencesRepository.update { it.copy(completionSoundStyle = style) }
        feedbackManager.previewCompletionSound(style)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        preferencesRepository.update { it.copy(hapticsEnabled = enabled) }
        if (enabled) {
            feedbackManager.performLightTickHaptic()
        }
    }

    fun exportBackup(writeContent: suspend (String) -> Unit) {
        viewModelScope.launch {
            _backupState.value = BackupUiState.Working
            runCatching {
                val (json, summary) = backupManager.exportToJson()
                writeContent(json)
                summary
            }.onSuccess { summary ->
                _backupState.value = BackupUiState.Success(
                    formatSummary("Backup saved", summary)
                )
            }.onFailure { err ->
                _backupState.value = BackupUiState.Error(
                    err.message ?: "Failed to export backup"
                )
            }
        }
    }

    fun restoreBackup(readContent: suspend () -> String) {
        viewModelScope.launch {
            _backupState.value = BackupUiState.Working
            runCatching {
                val json = readContent()
                backupManager.restoreFromJson(json)
            }.onSuccess { summary ->
                _backupState.value = BackupUiState.Success(
                    formatSummary("Restored", summary)
                )
            }.onFailure { err ->
                _backupState.value = BackupUiState.Error(
                    err.message ?: "Could not restore backup file"
                )
            }
        }
    }

    fun clearBackupBanner() {
        _backupState.value = BackupUiState.Idle
    }

    private fun formatSummary(prefix: String, summary: BackupSummary): String =
        "$prefix: ${summary.tasksCount} tasks, ${summary.areasCount} areas, ${summary.projectsCount} projects"
}
