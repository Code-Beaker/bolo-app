package com.example.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TinyAsrParserTest {

    @Test
    fun `mapLanguageCode maps supported languages and defaults to pack primary language`() {
        // Dedicated English pack (en.tzf v11) maps all English variants and other languages to en
        assertEquals("en", TinyAsrTranscriptionEngine.mapLanguageCode("en-US"))
        assertEquals("en", TinyAsrTranscriptionEngine.mapLanguageCode("en-GB"))
        assertEquals("en", TinyAsrTranscriptionEngine.mapLanguageCode("es-ES"))
        assertEquals("en", TinyAsrTranscriptionEngine.mapLanguageCode("ja-JP"))

        // South India pack (ta, te, kn, ml) defaults to ml when non-South-India language is selected
        assertEquals("ml", TinyAsrTranscriptionEngine.mapLanguageCode("ml-IN", SpeechModelBackend.TINYASR_TA_TE_KN_ML))
        assertEquals("ta", TinyAsrTranscriptionEngine.mapLanguageCode("ta-IN", SpeechModelBackend.TINYASR_TA_TE_KN_ML))
        assertEquals("te", TinyAsrTranscriptionEngine.mapLanguageCode("te-IN", SpeechModelBackend.TINYASR_TA_TE_KN_ML))
        assertEquals("kn", TinyAsrTranscriptionEngine.mapLanguageCode("kn-IN", SpeechModelBackend.TINYASR_TA_TE_KN_ML))
        assertEquals("ml", TinyAsrTranscriptionEngine.mapLanguageCode("en-US", SpeechModelBackend.TINYASR_TA_TE_KN_ML))

        // Hindi/Marathi/Urdu pack
        assertEquals("hi", TinyAsrTranscriptionEngine.mapLanguageCode("hi-IN", SpeechModelBackend.TINYASR_HI_MR_UR))
        assertEquals("mr", TinyAsrTranscriptionEngine.mapLanguageCode("mr-IN", SpeechModelBackend.TINYASR_HI_MR_UR))
        assertEquals("ur", TinyAsrTranscriptionEngine.mapLanguageCode("ur-IN", SpeechModelBackend.TINYASR_HI_MR_UR))
        assertEquals("hi", TinyAsrTranscriptionEngine.mapLanguageCode("en-US", SpeechModelBackend.TINYASR_HI_MR_UR))

        // East & West India and Bengali packs
        assertEquals("gu", TinyAsrTranscriptionEngine.mapLanguageCode("en-US", SpeechModelBackend.TINYASR_GU_BN_PA_SI_OR_AS))
        assertEquals("bn", TinyAsrTranscriptionEngine.mapLanguageCode("bn-IN", SpeechModelBackend.TINYASR_GU_BN_PA_SI_OR_AS))
        assertEquals("bn", TinyAsrTranscriptionEngine.mapLanguageCode("en-US", SpeechModelBackend.TINYASR_BN))
    }

    @Test
    fun `parseTranscriptJson joins chunk arrays cleanly`() {
        val raw = """
            [{"text":"Hello","start":0.1,"end":0.4},{"text":"world","start":0.4,"end":0.8}]
            [{"text":".","start":0.8,"end":0.9}]
        """.trimIndent()
        assertEquals("Hello world.", TinyAsrTranscriptionEngine.parseTranscriptJson(raw))
    }

    @Test
    fun `parseTranscriptJson handles blank input`() {
        assertEquals("", TinyAsrTranscriptionEngine.parseTranscriptJson(""))
    }
}
