package com.example.screens.settings

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SuperWhisperApp
import com.example.engine.ModelLoadState
import com.example.engine.SpeechModelBackend
import com.example.models.AccentColorOption
import com.example.models.AppPreferences
import com.example.models.DictationLanguage
import com.example.models.DockSide
import com.example.models.FontMode
import com.example.models.MicPermissionMode
import com.example.models.OverlaySize
import com.example.models.OverlayStyle
import com.example.models.PermissionStatus
import com.example.models.ThemeMode
import com.example.overlay.OverlayRuntimeState
import com.example.services.FloatingOverlayService
import com.example.utils.PermissionHelper
import com.example.utils.UpdateCheckResult
import com.example.utils.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
    val isPreferencesLoaded: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val isServiceRunning: Boolean = false,
    val permissions: PermissionStatus = PermissionStatus(),
    val replacementRuleCount: Int = 0,
    val hotwordCount: Int = 0,
    val activeBackend: SpeechModelBackend = SpeechModelBackend.WHISPER_BASE_EN,
    val modelLoadState: ModelLoadState = ModelLoadState.NotDownloaded,
    val downloadedBackends: Set<SpeechModelBackend> = emptySet(),
    val updateCheckResult: UpdateCheckResult = UpdateCheckResult.Idle,
) {
    val activeModelLabel: String
        get() = formatActiveModelLabel(activeBackend, modelLoadState)

    companion object {
        fun formatActiveModelLabel(
            backend: SpeechModelBackend,
            loadState: ModelLoadState,
        ): String {
            val status = when (loadState) {
                ModelLoadState.NotDownloaded -> "Not downloaded"
                ModelLoadState.Loading -> "Loading…"
                ModelLoadState.Ready -> "Ready"
                is ModelLoadState.Error -> "Error"
            }
            return "${backend.displayName} · $status"
        }
    }
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as SuperWhisperApp).container
    private val _permissions = MutableStateFlow(PermissionHelper.snapshot(application))
    private val _updateResult = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)

    val uiState: StateFlow<SettingsUiState> = combine(
        container.preferencesRepository.preferencesFlow,
        OverlayRuntimeState.status,
        _permissions,
        container.dictionaryRepository.allWords,
        container.modelDownloader.selectedBackend,
        container.transcriptionEngine.modelState,
        _updateResult,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as AppPreferences
        val serviceStatus = values[1] as com.example.overlay.OverlayServiceStatus
        val perms = values[2] as PermissionStatus
        @Suppress("UNCHECKED_CAST")
        val rules = values[3] as List<com.example.data.DictionaryWordEntity>
        val backend = values[4] as SpeechModelBackend
        val loadState = values[5] as ModelLoadState
        val updateResult = values[6] as UpdateCheckResult

        val hotwordsCount = prefs.hotwords
            .split(",")
            .map { it.trim() }
            .count { it.isNotEmpty() }
        val downloaded = SpeechModelBackend.entries
            .filter { container.modelDownloader.hasAllFiles(it) }
            .toSet()

        SettingsUiState(
            isPreferencesLoaded = true,
            preferences = prefs,
            isServiceRunning = serviceStatus.isRunning,
            permissions = perms,
            replacementRuleCount = rules.size,
            hotwordCount = hotwordsCount,
            activeBackend = backend,
            modelLoadState = loadState,
            downloadedBackends = downloaded,
            updateCheckResult = updateResult,
        )
    }.flowOn(Dispatchers.IO).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(
            activeBackend = container.modelDownloader.selectedBackend.value,
            modelLoadState = container.transcriptionEngine.modelState.value,
            downloadedBackends = SpeechModelBackend.entries
                .filter { container.modelDownloader.hasAllFiles(it) }
                .toSet(),
        ),
    )

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.snapshot(getApplication())
    }

    fun selectSpeechBackend(backend: SpeechModelBackend, onSwitched: (Boolean) -> Unit = {}) {
        val alreadyDownloaded = container.modelDownloader.hasAllFiles(backend)
        container.modelDownloader.selectBackend(backend)
        container.switchableEngine.selectBackend(backend)
        if (alreadyDownloaded) {
            container.transcriptionEngine.warmUp()
        }
        onSwitched(alreadyDownloaded)
    }

    fun checkForUpdates(notifyIfAvailable: Boolean = true) {
        if (_updateResult.value is UpdateCheckResult.Checking) return
        viewModelScope.launch {
            _updateResult.value = UpdateCheckResult.Checking
            _updateResult.value = UpdateChecker.checkForUpdates(
                context = getApplication(),
                notifyIfAvailable = notifyIfAvailable,
            )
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

    fun setFontMode(mode: FontMode) = viewModelScope.launch {
        container.preferencesRepository.setFontMode(mode)
    }

    fun setAccentColor(accent: AccentColorOption) = viewModelScope.launch {
        container.preferencesRepository.setAccentColor(accent)
    }

    fun toggleQuickTheme() {
        val current = uiState.value.preferences.themeMode
        val next = if (current == ThemeMode.DARK || current == ThemeMode.AMOLED) ThemeMode.LIGHT else ThemeMode.DARK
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

    fun setMinimalRecordingPill(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setMinimalRecordingPill(enabled)
    }

    fun setBlurEffectsEnabled(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setBlurEffectsEnabled(enabled)
    }

    fun setNewYearDecorationsEnabled(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setNewYearDecorationsEnabled(enabled)
    }

    fun setLaunchAtStartupUiOnly(enabled: Boolean) = viewModelScope.launch {
        container.preferencesRepository.setLaunchAtStartupUiOnly(enabled)
    }

    fun setFloatingServiceEnabled(enabled: Boolean): Boolean {
        val app = getApplication<Application>()
        return if (enabled) {
            if (container.transcriptionEngine.modelState.value != ModelLoadState.Ready) {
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
