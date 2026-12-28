package com.example.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PcmAudioRecorderTest {

    @Test
    fun `pcm16ToNormalizedFloat converts bounds accurately`() {
        val pcm = shortArrayOf(0, Short.MAX_VALUE, Short.MIN_VALUE, 16384, -16384)
        val normalized = PcmAudioRecorder.pcm16ToNormalizedFloat(pcm)

        assertEquals(pcm.size, normalized.size)
        assertEquals(0f, normalized[0], 1e-5f)
        assertEquals(32767f / 32768f, normalized[1], 1e-5f)
        assertEquals(-1f, normalized[2], 1e-5f)
        assertEquals(0.5f, normalized[3], 1e-5f)
        assertEquals(-0.5f, normalized[4], 1e-5f)
        assertTrue(normalized.all { it in -1f..1f })
    }

    @Test
    fun `pcm16ToNormalizedFloat handles empty input`() {
        val normalized = PcmAudioRecorder.pcm16ToNormalizedFloat(ShortArray(0))
        assertEquals(0, normalized.size)
    }

    @Test
    fun `computeRmsAmplitude handles silence and active signal`() {
        val silence = ShortArray(100) { 0 }
        assertEquals(0f, PcmAudioRecorder.computeRmsAmplitude(silence, silence.size), 1e-5f)

        val tone = ShortArray(100) { 8192 } // 0.25 normalized
        val amp = PcmAudioRecorder.computeRmsAmplitude(tone, tone.size)
        assertEquals(1f, amp, 1e-5f)
    }
}
