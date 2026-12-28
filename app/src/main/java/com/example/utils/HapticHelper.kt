package com.example.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object HapticHelper {
    enum class Style { TICK, START, STOP, CONFIRM }

    fun perform(context: Context, enabled: Boolean, style: Style = Style.TICK) {
        if (!enabled) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = when (style) {
                Style.TICK -> VibrationEffect.createOneShot(14L, 90)
                Style.START -> VibrationEffect.createOneShot(24L, 140)
                Style.STOP -> VibrationEffect.createOneShot(32L, 180)
                Style.CONFIRM -> VibrationEffect.createWaveform(longArrayOf(0, 14, 30, 18), -1)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(if (style == Style.TICK) 14L else 28L)
        }
    }
}
