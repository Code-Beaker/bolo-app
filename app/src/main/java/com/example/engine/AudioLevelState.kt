package com.example.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Publishes live smoothed microphone amplitude (`0f..1f`) from [PcmAudioRecorder]
 * so `AnimatedWaveform` renders real audio reactivity instead of fake sine waves.
 */
object AudioLevelState {
    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    fun update(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        val prev = _amplitude.value
        // Fast attack, smooth decay for natural voice meter motion.
        val smoothed = if (clamped >= prev) {
            prev + (clamped - prev) * 0.65f
        } else {
            prev + (clamped - prev) * 0.30f
        }
        _amplitude.value = smoothed
    }

    fun reset() {
        _amplitude.value = 0f
    }
}
