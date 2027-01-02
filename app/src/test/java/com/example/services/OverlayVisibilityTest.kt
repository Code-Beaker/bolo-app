package com.example.services

import com.example.engine.ModelLoadState
import com.example.engine.SpeechModelBackend
import com.example.models.OverlayPhase
import com.example.screens.settings.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayVisibilityTest {

    @Test
    fun `shouldShowOverlay hides collapsed pill when accessibility connected and keyboard closed`() {
        assertFalse(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.COLLAPSED,
                a11yConnected = true,
                keyboardOpen = false,
            ),
        )
    }

    @Test
    fun `shouldShowOverlay shows collapsed pill when keyboard open`() {
        assertTrue(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.COLLAPSED,
                a11yConnected = true,
                keyboardOpen = true,
            ),
        )
    }

    @Test
    fun `shouldShowOverlay keeps pill visible during recording even when keyboard closes`() {
        assertTrue(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.RECORDING,
                a11yConnected = true,
                keyboardOpen = false,
            ),
        )
        assertTrue(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.PROCESSING,
                a11yConnected = true,
                keyboardOpen = false,
            ),
        )
    }

    @Test
    fun `shouldShowOverlay falls back to visible when accessibility service disconnected`() {
        assertTrue(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.COLLAPSED,
                a11yConnected = false,
                keyboardOpen = false,
            ),
        )
    }

    @Test
    fun `shouldShowOverlay hides pill when paused or in payment app`() {
        assertFalse(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.COLLAPSED,
                a11yConnected = true,
                keyboardOpen = true,
                isPaused = true,
            ),
        )
        assertFalse(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.RECORDING,
                a11yConnected = true,
                keyboardOpen = true,
                isPaused = true,
            ),
        )
        assertFalse(
            FloatingOverlayService.shouldShowOverlay(
                phase = OverlayPhase.COLLAPSED,
                a11yConnected = true,
                keyboardOpen = true,
                paymentAppForeground = true,
            ),
        )
        assertTrue(TextPasteAccessibilityService.isKnownPaymentPackage("com.google.android.apps.nbu.paisa.user"))
        assertTrue(TextPasteAccessibilityService.isKnownPaymentPackage("com.phonepe.app"))
        assertFalse(TextPasteAccessibilityService.isKnownPaymentPackage("com.whatsapp"))
    }

    @Test
    fun `computeYAboveIme lifts pill when below keyboard top`() {
        val lifted = FloatingOverlayService.computeYAboveIme(
            currentY = 1800,
            viewHeightPx = 120,
            imeTopPx = 1400,
            marginPx = 32,
            minYPx = 80,
        )
        assertEquals(1248, lifted)
    }

    @Test
    fun `computeYAboveIme preserves pill position already above keyboard`() {
        val unchanged = FloatingOverlayService.computeYAboveIme(
            currentY = 600,
            viewHeightPx = 120,
            imeTopPx = 1400,
            marginPx = 32,
            minYPx = 80,
        )
        assertEquals(600, unchanged)
    }

    @Test
    fun `isImeHeightVisible filters zero and tiny strips`() {
        assertFalse(TextPasteAccessibilityService.isImeHeightVisible(imeHeightPx = 0, minHeightPx = 250))
        assertFalse(TextPasteAccessibilityService.isImeHeightVisible(imeHeightPx = 120, minHeightPx = 250))
        assertTrue(TextPasteAccessibilityService.isImeHeightVisible(imeHeightPx = 800, minHeightPx = 250))
    }

    @Test
    fun `formatActiveModelLabel displays real backend name and state`() {
        assertEquals(
            "Telegram TinyASR English (int4) · Ready",
            SettingsUiState.formatActiveModelLabel(
                backend = SpeechModelBackend.TINYASR_EN_ES_IT_PT,
                loadState = ModelLoadState.Ready,
            ),
        )
        assertEquals(
            "Whisper base.en (int8) · Loading…",
            SettingsUiState.formatActiveModelLabel(
                backend = SpeechModelBackend.WHISPER_BASE_EN,
                loadState = ModelLoadState.Loading,
            ),
        )
    }
}
