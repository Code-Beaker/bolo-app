package com.example.utils

import com.example.data.TranscriptionEntity
import com.example.models.TranscriptionSource
import com.example.screens.insights.InsightsStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerAndInsightsTest {

    @Test
    fun `isNewerVersion compares semantic versions correctly`() {
        assertTrue(UpdateChecker.isNewerVersion("v1.1.0", "1.0"))
        assertTrue(UpdateChecker.isNewerVersion("v2.0.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewerVersion("1.0.1", "1.0.0"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(UpdateChecker.isNewerVersion("v0.9.5", "1.0.0"))
    }

    @Test
    fun `resolveVersionLabel falls back to release name when tag is non-numeric`() {
        assertEquals("v1.2.3", UpdateChecker.resolveVersionLabel("Stable", "v1.2.3"))
        assertEquals("v1.4.0", UpdateChecker.resolveVersionLabel("v1.4.0", "Release 1.4"))
        assertTrue(
            UpdateChecker.isNewerVersion(
                UpdateChecker.resolveVersionLabel("Stable", "v1.2.3"),
                "1.0",
            ),
        )
    }

    @Test
    fun `InsightsStats compute handles empty list`() {
        val stats = InsightsStats.compute(emptyList())
        assertEquals(0, stats.totalDictations)
        assertEquals(0, stats.totalWords)
        assertEquals(0, stats.streakDays)
        assertEquals(7, stats.dailyPoints.size)
    }

    @Test
    fun `InsightsStats compute aggregates totals, today, streak, and sources`() {
        val now = 1_798_470_000_000L
        val oneDay = 24L * 60L * 60L * 1000L
        val entries = listOf(
            TranscriptionEntity(
                id = 1,
                text = "one two three",
                timestampMillis = now - 1000L,
                durationSeconds = 5,
                wordCount = 3,
                languageCode = "en-US",
                source = TranscriptionSource.OVERLAY.name,
            ),
            TranscriptionEntity(
                id = 2,
                text = "four five",
                timestampMillis = now - 2000L,
                durationSeconds = 4,
                wordCount = 2,
                languageCode = "en-US",
                source = TranscriptionSource.IN_APP.name,
            ),
            TranscriptionEntity(
                id = 3,
                text = "yesterday words here",
                timestampMillis = now - oneDay,
                durationSeconds = 6,
                wordCount = 3,
                languageCode = "en-US",
                source = TranscriptionSource.OVERLAY.name,
            ),
        )

        val stats = InsightsStats.compute(entries, nowMillis = now)
        assertEquals(3, stats.totalDictations)
        assertEquals(8, stats.totalWords)
        assertEquals(15, stats.totalDurationSeconds)
        assertEquals(2, stats.todayDictations)
        assertEquals(5, stats.todayWords)
        assertEquals(2, stats.streakDays)
        assertEquals(2, stats.overlayCount)
        assertEquals(1, stats.inAppCount)
    }
}
