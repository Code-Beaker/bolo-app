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
    fun `mapLanguageCode maps supported languages and defaults others to en`() {
        assertEquals("en", TinyAsrTranscriptionEngine.mapLanguageCode("en-US"))
        assertEquals("es", TinyAsrTranscriptionEngine.mapLanguageCode("es-ES"))
        assertEquals("it", TinyAsrTranscriptionEngine.mapLanguageCode("it-IT"))
        assertEquals("pt", TinyAsrTranscriptionEngine.mapLanguageCode("pt-BR"))
        assertEquals("en", TinyAsrTranscriptionEngine.mapLanguageCode("ja-JP"))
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
