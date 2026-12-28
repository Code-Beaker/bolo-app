package com.example.engine

import com.example.models.DictationDraft
import com.example.models.TranscriptionSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Delegates [TranscriptionEngine] calls to the currently selected offline backend
 * (`Whisper base.en` via sherpa-onnx or `Telegram TinyASR`), keeping ViewModels
 * and services decoupled from backend switching.
 */
class SwitchableTranscriptionEngine(
    private val scope: CoroutineScope,
    private val engines: Map<SpeechModelBackend, TranscriptionEngine>,
    initialBackend: SpeechModelBackend,
) : TranscriptionEngine {

    private var activeBackend: SpeechModelBackend = initialBackend
    private var activeEngine: TranscriptionEngine = engines.getValue(initialBackend)
    private var stateForwardJob: Job? = null

    private val _modelState = MutableStateFlow(activeEngine.modelState.value)
    override val modelState: StateFlow<ModelLoadState> = _modelState.asStateFlow()

    override val engineName: String
        get() = activeEngine.engineName

    override val isSimulated: Boolean
        get() = activeEngine.isSimulated

    init {
        observeActiveState()
    }

    fun selectBackend(backend: SpeechModelBackend) {
        if (backend == activeBackend) return
        activeEngine.cancelRecording()
        activeBackend = backend
        activeEngine = engines.getValue(backend)
        observeActiveState()
    }

    private fun observeActiveState() {
        stateForwardJob?.cancel()
        _modelState.value = activeEngine.modelState.value
        stateForwardJob = scope.launch {
            activeEngine.modelState.collect { state ->
                _modelState.value = state
            }
        }
    }

    override fun warmUp() {
        activeEngine.warmUp()
    }

    override fun startRecording(): Result<Unit> = activeEngine.startRecording()

    override fun pauseRecording() = activeEngine.pauseRecording()

    override fun resumeRecording() = activeEngine.resumeRecording()

    override fun cancelRecording() = activeEngine.cancelRecording()

    override suspend fun stopAndTranscribe(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): Result<DictationDraft> = activeEngine.stopAndTranscribe(durationSeconds, languageCode, source)

    override fun sampleWaveformLevels(tick: Float, barCount: Int, isActive: Boolean): List<Float> {
        return activeEngine.sampleWaveformLevels(tick, barCount, isActive)
    }

    override fun generateDraft(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): DictationDraft = activeEngine.generateDraft(durationSeconds, languageCode, source)

    override fun release() {
        stateForwardJob?.cancel()
        engines.values.forEach { it.release() }
    }
}
