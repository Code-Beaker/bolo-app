package com.example.engine

import com.example.models.DictationDraft
import com.example.models.TranscriptionSource

/**
 * Abstraction for voice dictation engines so an offline speech recognition model
 * (e.g., whisper.cpp) can later replace [SimulatedTranscriptionEngine] without
 * redesigning any UI, service, or overlay layer.
 */
interface TranscriptionEngine {
    val engineName: String
    val isSimulated: Boolean

    fun sampleWaveformLevels(tick: Float, barCount: Int, isActive: Boolean): List<Float>

    fun generateDraft(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): DictationDraft
}
