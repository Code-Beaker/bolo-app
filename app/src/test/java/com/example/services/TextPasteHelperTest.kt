package com.example.services

import org.junit.Assert.assertEquals
import org.junit.Test

class TextPasteHelperTest {

    @Test
    fun `computeInsertedText inserts into empty field`() {
        val (text, cursor) = TextPasteAccessibilityService.computeInsertedText(
            existingText = "",
            selectionStart = 0,
            selectionEnd = 0,
            newText = "hello world",
        )
        assertEquals("hello world", text)
        assertEquals(11, cursor)
    }

    @Test
    fun `computeInsertedText appends with smart space when selection invalid`() {
        val (text, cursor) = TextPasteAccessibilityService.computeInsertedText(
            existingText = "First sentence.",
            selectionStart = -1,
            selectionEnd = -1,
            newText = "Second.",
        )
        assertEquals("First sentence. Second.", text)
        assertEquals(text.length, cursor)
    }

    @Test
    fun `computeInsertedText inserts at middle cursor position`() {
        val (text, cursor) = TextPasteAccessibilityService.computeInsertedText(
            existingText = "Hello world",
            selectionStart = 6,
            selectionEnd = 6,
            newText = "beautiful ",
        )
        assertEquals("Hello beautiful world", text)
        assertEquals(16, cursor)
    }

    @Test
    fun `computeInsertedText replaces selected range`() {
        val (text, cursor) = TextPasteAccessibilityService.computeInsertedText(
            existingText = "Hello old world",
            selectionStart = 6,
            selectionEnd = 9,
            newText = "new",
        )
        assertEquals("Hello new world", text)
        assertEquals(9, cursor)
    }
}
