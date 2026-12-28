package com.example.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.engine.SimulatedTranscriptionEngine
import com.example.engine.TranscriptionEngine
import kotlinx.coroutines.delay

@Composable
fun AnimatedWaveform(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 18,
    accentStart: Color = Color(0xFFA84A2C),
    accentEnd: Color = Color(0xFFD46F4E),
    inactiveColor: Color = Color(0xFF837D73),
    engine: TranscriptionEngine = remember { SimulatedTranscriptionEngine() },
) {
    var tick by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isActive) {
        if (isActive) {
            while (true) {
                tick += 0.16f
                delay(50L)
            }
        } else {
            while (true) {
                tick += 0.08f
                delay(110L)
            }
        }
    }

    val levels = remember(tick, barCount, isActive) {
        engine.sampleWaveformLevels(tick, barCount, isActive)
    }

    val brush = remember(isActive, accentStart, accentEnd, inactiveColor) {
        if (isActive) {
            Brush.verticalGradient(listOf(accentEnd, accentStart))
        } else {
            Brush.verticalGradient(
                listOf(inactiveColor.copy(alpha = 0.7f), inactiveColor.copy(alpha = 0.35f)),
            )
        }
    }

    Canvas(modifier = modifier) {
        val gapRatio = 0.42f
        val step = size.width / barCount.coerceAtLeast(1)
        val barWidth = (step * (1f - gapRatio)).coerceAtLeast(2f)
        val maxHeight = size.height

        for (index in levels.indices) {
            val amplitude = levels[index]
            val h = (amplitude * maxHeight).coerceIn(barWidth, maxHeight)
            val x = index * step + (step - barWidth) / 2f
            val y = (maxHeight - h) / 2f
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
