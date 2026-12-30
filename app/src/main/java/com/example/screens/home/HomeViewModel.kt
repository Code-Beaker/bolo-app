package com.example.screens.home

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SuperWhisperApp
import com.example.data.DictionaryRepository
import com.example.data.TranscriptionEntity
import com.example.models.AppPreferences
import com.example.models.DictationDraft
import com.example.models.OverlayPhase
import com.example.models.PermissionStatus
import com.example.models.TranscriptionSource
import com.example.overlay.OverlayRuntimeState
import com.example.services.FloatingOverlayService
import com.example.utils.ClipboardHelper
import com.example.utils.HapticHelper
import com.example.utils.PermissionHelper
import com.example.utils.TimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class HomeUiState(
    val preferences: AppPreferences = AppPreferences(),
    val isServiceRunning: Boolean = false,
    val permissions: PermissionStatus = PermissionStatus(),
    val historyEntries: List<TranscriptionEntity> = emptyList(),
    val totalHistoryCount: Int = 0,
    val totalWordsSpoken: Int = 0,
    val historyQuery: String = "",
    val selectedHistoryEntry: TranscriptionEntity? = null,
    val testPadText: String = "",
    val dictationPhase: OverlayPhase = OverlayPhase.COLLAPSED,
    val elapsedSeconds: Int = 0,
    val activeDraft: DictationDraft? = null,
    val lastError: String? = null,
    val isModelReady: Boolean = false,
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as SuperWhisperApp).container

    private val _permissions = MutableStateFlow(PermissionHelper.snapshot(application))
    private val _testPadText = MutableStateFlow("")
    private val _historyQuery = MutableStateFlow("")
    private val _selectedEntry = MutableStateFlow<TranscriptionEntity?>(null)
    private val _phase = MutableStateFlow(OverlayPhase.COLLAPSED)
    private val _elapsed = MutableStateFlow(0)
    private val _draft = MutableStateFlow<DictationDraft?>(null)

    private var timerJob: Job? = null
    private var processingJob: Job? = null
    private var lastDeleted: TranscriptionEntity? = null

    val uiState: StateFlow<HomeUiState> = combine(
        container.preferencesRepository.preferencesFlow,
        OverlayRuntimeState.status,
        _permissions,
        container.transcriptionRepository.allEntries,
        _historyQuery,
        _selectedEntry,
        _testPadText,
        _phase,
        _elapsed,
        _draft,
        container.transcriptionEngine.modelState,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as AppPreferences
        val serviceStatus = values[1] as com.example.overlay.OverlayServiceStatus
        val perms = values[2] as PermissionStatus
        @Suppress("UNCHECKED_CAST")
        val entries = values[3] as List<TranscriptionEntity>
        val query = values[4] as String
        val selected = values[5] as TranscriptionEntity?
        val padText = values[6] as String
        val phase = values[7] as OverlayPhase
        val elapsed = values[8] as Int
        val draft = values[9] as DictationDraft?
        val modelLoadState = values[10] as com.example.engine.ModelLoadState
        val isModelReady = modelLoadState == com.example.engine.ModelLoadState.Ready

        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            entries
        } else {
            entries.filter { it.text.contains(trimmed, ignoreCase = true) }
        }

        val totalWords = entries.sumOf { it.wordCount }

        HomeUiState(
            preferences = prefs,
            isServiceRunning = serviceStatus.isRunning,
            permissions = perms,
            historyEntries = filtered,
            totalHistoryCount = entries.size,
            totalWordsSpoken = totalWords,
            historyQuery = query,
            selectedHistoryEntry = selected,
            testPadText = padText,
            dictationPhase = phase,
            elapsedSeconds = elapsed,
            activeDraft = draft,
            lastError = serviceStatus.lastError,
            isModelReady = isModelReady,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(),
    )

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.snapshot(getApplication())
    }

    fun updateHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun selectHistoryEntry(entry: TranscriptionEntity?) {
        _selectedEntry.value = entry
    }

    fun deleteHistoryEntry(entry: TranscriptionEntity) {
        lastDeleted = entry
        if (_selectedEntry.value?.id == entry.id) {
            _selectedEntry.value = null
        }
        viewModelScope.launch {
            container.transcriptionRepository.deleteById(entry.id)
        }
    }

    fun undoDeleteHistory() {
        val entry = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch {
            container.transcriptionRepository.restore(entry)
        }
    }

    fun clearAllHistory() {
        lastDeleted = null
        _selectedEntry.value = null
        viewModelScope.launch(Dispatchers.IO) {
            container.transcriptionRepository.deleteAll()
        }
    }

    fun updateTestPad(text: String) {
        _testPadText.value = text
    }

    fun pasteFromClipboard(): Boolean {
        val text = ClipboardHelper.readText(getApplication()) ?: return false
        val current = _testPadText.value
        _testPadText.value = if (current.isBlank()) text else "$current\n$text"
        HapticHelper.perform(getApplication(), uiState.value.preferences.hapticFeedbackEnabled, HapticHelper.Style.TICK)
        return true
    }

    fun clearTestPad() {
        _testPadText.value = ""
    }

    fun toggleTapToSpeak() {
        if (container.transcriptionEngine.modelState.value != com.example.engine.ModelLoadState.Ready) {
            return
        }
        when (_phase.value) {
            OverlayPhase.COLLAPSED,
            OverlayPhase.PREVIEW,
            -> startDictation()
            OverlayPhase.RECORDING,
            OverlayPhase.PAUSED,
            -> stopDictation()
            OverlayPhase.PROCESSING -> Unit
        }
    }

    fun startDictation() {
        if (container.transcriptionEngine.modelState.value != com.example.engine.ModelLoadState.Ready) {
            OverlayRuntimeState.setRunning(
                running = uiState.value.isServiceRunning,
                error = "Offline speech model is not ready yet.",
            )
            return
        }
        processingJob?.cancel()
        _draft.value = null
        val startResult = container.transcriptionEngine.startRecording()
        if (startResult.isFailure) {
            val message = startResult.exceptionOrNull()?.message
                ?: "Microphone permission required to start recording."
            OverlayRuntimeState.setRunning(
                running = uiState.value.isServiceRunning,
                error = message,
            )
            _phase.value = OverlayPhase.COLLAPSED
            return
        }
        _elapsed.value = 0
        _phase.value = OverlayPhase.RECORDING
        HapticHelper.perform(getApplication(), uiState.value.preferences.hapticFeedbackEnabled, HapticHelper.Style.START)
        startTimer()
    }

    fun togglePause() {
        when (_phase.value) {
            OverlayPhase.RECORDING -> {
                container.transcriptionEngine.pauseRecording()
                _phase.value = OverlayPhase.PAUSED
                timerJob?.cancel()
                HapticHelper.perform(getApplication(), uiState.value.preferences.hapticFeedbackEnabled, HapticHelper.Style.TICK)
            }
            OverlayPhase.PAUSED -> {
                container.transcriptionEngine.resumeRecording()
                _phase.value = OverlayPhase.RECORDING
                HapticHelper.perform(getApplication(), uiState.value.preferences.hapticFeedbackEnabled, HapticHelper.Style.START)
                startTimer()
            }
            else -> Unit
        }
    }

    fun stopDictation() {
        timerJob?.cancel()
        val duration = _elapsed.value.coerceAtLeast(1)
        val prefs = uiState.value.preferences
        HapticHelper.perform(getApplication(), prefs.hapticFeedbackEnabled, HapticHelper.Style.STOP)
        _phase.value = OverlayPhase.PROCESSING
        processingJob?.cancel()
        processingJob = viewModelScope.launch {
            val rawResult = container.transcriptionEngine.stopAndTranscribe(
                durationSeconds = duration,
                languageCode = prefs.defaultLanguage.code,
                source = TranscriptionSource.IN_APP,
            )
            val rawDraft = rawResult.getOrElse { err ->
                OverlayRuntimeState.setRunning(
                    running = uiState.value.isServiceRunning,
                    error = err.message ?: "Offline transcription failed.",
                )
                _phase.value = OverlayPhase.COLLAPSED
                return@launch
            }
            val rules = container.dictionaryRepository.allWords.first()
            val finalText = DictionaryRepository.applyReplacements(rawDraft.text, rules)
            val draft = rawDraft.copy(
                text = finalText,
                wordCount = TimeFormatter.countWords(finalText),
            )
            _draft.value = draft
            if (draft.text.isNotBlank()) {
                ClipboardHelper.copyText(getApplication(), draft.text)
                if (prefs.autoPasteOnStop) {
                    val current = _testPadText.value
                    _testPadText.value = if (current.isBlank()) draft.text else "$current\n\n${draft.text}"
                    HapticHelper.perform(getApplication(), prefs.hapticFeedbackEnabled, HapticHelper.Style.CONFIRM)
                }
                val shouldSave = container.preferencesRepository.preferencesFlow.first().autoSaveHistory
                if (shouldSave) {
                    withContext(NonCancellable + Dispatchers.IO) {
                        container.transcriptionRepository.saveDraft(draft)
                    }
                }
            }
            _elapsed.value = 0
            _phase.value = OverlayPhase.COLLAPSED
        }
    }

    fun insertDraftToTestPad(text: String) {
        val current = _testPadText.value
        _testPadText.value = if (current.isBlank()) text else "$current\n\n$text"
        ClipboardHelper.copyText(getApplication(), text)
        HapticHelper.perform(getApplication(), uiState.value.preferences.hapticFeedbackEnabled, HapticHelper.Style.CONFIRM)
        dismissDictation()
    }

    fun copyText(text: String): Boolean {
        val ok = ClipboardHelper.copyText(getApplication(), text)
        if (ok) {
            HapticHelper.perform(getApplication(), uiState.value.preferences.hapticFeedbackEnabled, HapticHelper.Style.CONFIRM)
        }
        return ok
    }

    fun dismissDictation() {
        timerJob?.cancel()
        processingJob?.cancel()
        container.transcriptionEngine.cancelRecording()
        _phase.value = OverlayPhase.COLLAPSED
        _elapsed.value = 0
        _draft.value = null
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

    fun clearError() {
        OverlayRuntimeState.clearError()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _phase.value == OverlayPhase.RECORDING) {
                delay(1000L)
                if (_phase.value == OverlayPhase.RECORDING) {
                    _elapsed.update { it + 1 }
                }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        processingJob?.cancel()
        container.transcriptionEngine.cancelRecording()
        super.onCleared()
    }
}
