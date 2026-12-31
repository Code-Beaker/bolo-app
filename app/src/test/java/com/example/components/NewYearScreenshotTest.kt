package com.example.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TranscriptionEntity
import com.example.models.AccentColorOption
import com.example.models.ThemeMode
import com.example.screens.home.HomeScreen
import com.example.screens.home.HomeUiState
import com.example.ui.theme.LocalSuperWhisperExtras
import com.example.ui.theme.SuperWhisperTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewYearScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `newYearSeason detects Dec 28 to Jan 7 and returns upcoming year`() {
        val dec31 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 31) }
        val jan1 = Calendar.getInstance().apply { set(2027, Calendar.JANUARY, 1) }
        val jul10 = Calendar.getInstance().apply { set(2027, Calendar.JULY, 10) }

        assertTrue(NewYearSeason.isActive(dec31))
        assertTrue(NewYearSeason.displayYear(dec31) == 2027)
        assertTrue(NewYearSeason.isActive(jan1))
        assertTrue(NewYearSeason.displayYear(jan1) == 2027)
        assertTrue(!NewYearSeason.isActive(jul10))
    }

    @Test
    fun `renderNewYearHomePreview`() {
        val outPath = System.getProperty("screenshot.out") ?: return
        composeRule.mainClock.autoAdvance = false

        val now = System.currentTimeMillis()
        val sampleState = HomeUiState(
            totalWordsSpoken = 2027,
            totalHistoryCount = 2,
            historyEntries = listOf(
                TranscriptionEntity(
                    id = 1L,
                    text = "Happy New Year! Testing the Malayalam and Hindi packs offline with Bolo.",
                    timestampMillis = now - 300_000L,
                    durationSeconds = 8,
                    wordCount = 12,
                    languageCode = "en-US",
                    source = "OVERLAY",
                ),
                TranscriptionEntity(
                    id = 2L,
                    text = "Wishing everyone a smooth, private, and productive 2027.",
                    timestampMillis = now - 3_600_000L,
                    durationSeconds = 6,
                    wordCount = 9,
                    languageCode = "en-US",
                    source = "IN_APP",
                ),
            ),
        )

        var rootView: View? = null
        composeRule.setContent {
            rootView = LocalView.current
            SuperWhisperTheme(
                themeMode = ThemeMode.AMOLED,
                accentColor = AccentColorOption.TERRACOTTA,
            ) {
                PreviewFrame(state = sampleState)
            }
        }

        // Advance clock so the confetti burst & sparkles are mid-motion in the screenshot.
        composeRule.mainClock.advanceTimeBy(320L)

        val view = checkNotNull(rootView) { "Root view was not attached" }
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread {
            view.draw(Canvas(bitmap))
        }
        val outFile = File(outPath)
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        assertTrue(outFile.exists() && outFile.length() > 0L)
    }
}

@Composable
private fun PreviewFrame(state: HomeUiState) {
    val extras = LocalSuperWhisperExtras.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        HomeScreen(
            uiState = state,
            topContentPadding = 76.dp,
            bottomContentPadding = 104.dp,
            animateHeroGradient = true,
            onTapToSpeak = {},
            onOpenInsights = {},
            onStartInlineDictation = {},
            onToggleFloatingMic = {},
            onOpenOverlayConfig = {},
            onCopyText = {},
            onDeleteHistory = {},
            onClearAllHistory = {},
            onHistoryQueryChange = {},
            onSelectHistoryEntry = {},
            onTestPadChange = {},
            onPasteTestPad = {},
            onClearTestPad = {},
            onPauseResumeDictation = {},
            onStopDictation = {},
            onInsertToTestPad = {},
            onDismissDictation = {},
        )

        // Top Header with New Year badge
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.88f))
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Bolo!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            NewYearBadge(year = 2027)
        }

        // Floating pill bottom navbar with champagne gold festive border
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = extras.surfaceElevated,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(max = 520.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("Dictate", "Insights", "Dictionary", "Settings").forEachIndexed { idx, label ->
                        val selected = idx == 0
                        Box(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
