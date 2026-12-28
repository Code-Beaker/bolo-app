package com.example.screens.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SuperWhisperApp
import com.example.models.AppPreferences
import com.example.models.DictationLanguage
import com.example.models.DockSide
import com.example.models.MicPermissionMode
import com.example.models.OverlaySize
import com.example.models.OverlayStyle
import com.example.models.PermissionStatus
import com.example.models.ThemeMode
import com.example.models.WhisperModelOption
import com.example.overlay.OverlayRuntimeState
import com.example.services.FloatingOverlayService
import com.example.utils.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: AppPreferences = AppPreferences(),
    val isServiceRunning: Boolean = false,
    val permissions: PermissionStatus = PermissionStatus(),
    val replacementRuleCount: Int = 0,
    val hotwordCount: Int = 0,
    val isLoadingModel: Boolean = false,
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as SuperWhisperApp).container
    private val _permissions = MutableStateFlow(PermissionHelper.snapshot(application))
    private val _isLoadingModel = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        container.preferencesRepository.preferencesFlow,
        OverlayRuntimeState.status,
        _permissions,
        container.dictionaryRepository.allWords,
        _isLoadingModel,
    ) { prefs, serviceStatus, perms, rules, loadingModel ->
        val hotwordsCount = prefs.hotwords
            .split(",")
            .map { it.trim() }
            .count { it.isNotEmpty() }
        SettingsUiState(
            preferences = prefs,
            isServiceRunning = serviceStatus.isRunning,
            permissions = perms,
            replacementRuleCount = rules.size,
            hotwordCount = hotwordsCount,
            isLoadingModel = loadingModel,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(),
    )

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.snapshot(getApplication())
    }

    fun loadWhisperModel(model: WhisperModelOption, onComplete: () -> Unit = {}) {
        if (_isLoadingModel.value) return
        viewModelScope.launch {
            _isLoadingModel.value = true
            delay(550L)
            container.preferencesRepository.setWhisperModel(model)
            _isLoadingModel.value = false
            onComplete()
        }
    }

    fun setOverlayStyle(style: OverlayStyle) = viewModelScope.launch {
        container.preferencesRepository.setOverlayStyle(style)
    }

    fun setDockSide(side: DockSide) = viewModelScope.launch {
        container.preferencesRepository.setDockSide(side)
    }

    fun setButtonSize(size: OverlaySize) = viewModelScope.launch {
        container.preferencesRepository.setButtonSize(size)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        container.preferencesRepository.setThemeMode(mode)
    }

    fun toggleQuickTheme() {
        val current = uiState.value.preferences.themeMode
        val next = if (current == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun setDefaultLanguage(lang: DictationLanguage) = viewModelScope.launch {
        container.preferencesRepository.setDefaultLanguage(lang)
    }

    fun setMicPermissionMode(mode: MicPermissionMode) = viewModelScope.launch {
        container.preferencesRepository.setMicPermissionMode(mode)
    }

    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setHapticFeedback(enabled)
    }

    fun setAutoSaveHistory(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setAutoSaveHistory(enabled)
    }

    fun setAutoPasteOnStop(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setAutoPasteOnStop(enabled)
    }

    fun setLaunchAtStartupUiOnly(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setLaunchAtStartupUiOnly(enabled)
    }

    fun setFloatingServiceEnabled(enabled: Boolean): Boolean {
        val app = getApplication<Application>()
        return if (enabled) {
            if (container.transcriptionEngine.modelState.value != com.example.engine.ModelLoadState.Ready) {
                OverlayRuntimeState.setRunning(
                    running = false,
                    error = "Download and load the speech model before starting the floating pill.",
                )
                return false
            }
            if (!PermissionHelper.canDrawOverlays(app)) {
                false
            } else {
                viewModelScope.launch { container.preferencesRepository.setOverlayEnabled(true) }
                FloatingOverlayService.start(app)
            }
        } else {
            viewModelScope.launch { container.preferencesRepository.setOverlayEnabled(false) }
            FloatingOverlayService.stop(app)
            true
        }
    }
}
