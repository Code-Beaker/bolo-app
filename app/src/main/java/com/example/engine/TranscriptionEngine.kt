package com.example.engine

import com.example.models.DictationDraft
import com.example.models.TranscriptionSource
import kotlinx.coroutines.flow.StateFlow

sealed interface ModelLoadState {
    data object NotDownloaded : ModelLoadState
    data object Loading : ModelLoadState
    data object Ready : ModelLoadState
    data class Error(val message: String) : ModelLoadState
}

/**
 * Abstraction for voice dictation engines backing both the in-app recorder
 * and the floating overlay service.
 */
interface TranscriptionEngine {
    val engineName: String
    val isSimulated: Boolean
    val modelState: StateFlow<ModelLoadState>

    fun warmUp() = Unit

    fun startRecording(): Result<Unit> = Result.success(Unit)

    fun pauseRecording() = Unit

    fun resumeRecording() = Unit

    fun cancelRecording() = Unit

    suspend fun stopAndTranscribe(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): Result<DictationDraft> = Result.success(
        generateDraft(durationSeconds, languageCode, source),
    )

    fun sampleWaveformLevels(tick: Float, barCount: Int, isActive: Boolean): List<Float>

    fun generateDraft(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): DictationDraft

    fun release() = Unit
}
