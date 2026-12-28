package com.example.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.engine.AudioLevelState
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
    @Suppress("UNUSED_PARAMETER") engine: TranscriptionEngine? = null,
) {
    var bars by remember(barCount) {
        mutableStateOf(List(barCount) { 0.14f })
    }

    LaunchedEffect(isActive, barCount) {
        val current = MutableList(barCount) { bars.getOrElse(it) { 0.14f } }
        while (true) {
            if (isActive) {
                val live = AudioLevelState.amplitude.value
                // Shift previous samples left to create a smooth scrolling real-time waveform.
                for (i in 0 until barCount - 1) {
                    current[i] = current[i + 1]
                }
                current[barCount - 1] = (0.12f + live * 0.88f).coerceIn(0.12f, 1.0f)
                bars = current.toList()
                delay(42L) // ~24 fps smooth live audio meter
            } else {
                var anyMoving = false
                for (i in 0 until barCount) {
                    val next = current[i] + (0.14f - current[i]) * 0.25f
                    if (kotlin.math.abs(next - current[i]) > 0.005f) {
                        anyMoving = true
                    }
                    current[i] = next
                }
                bars = current.toList()
                delay(if (anyMoving) 48L else 180L)
            }
        }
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

        for (index in bars.indices) {
            val amplitude = bars[index]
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
