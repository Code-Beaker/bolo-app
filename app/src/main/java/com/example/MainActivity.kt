package com.example

import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.navigation.SuperWhisperRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        enableHighestRefreshRate()
        setContent {
            SuperWhisperRoot()
        }
    }

    override fun onResume() {
        super.onResume()
        enableHighestRefreshRate()
    }

    /**
     * Requests the display's highest available refresh rate (e.g., 90 / 120 / 144 Hz)
     * while keeping the current physical resolution unchanged.
     */
    private fun enableHighestRefreshRate() {
        val activeDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display ?: return
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay ?: return
        }
        val currentMode = activeDisplay.mode
        val bestMode = activeDisplay.supportedModes
            .filter { mode ->
                mode.physicalWidth == currentMode.physicalWidth &&
                    mode.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return

        val attrs = window.attributes
        val needsModeUpdate = attrs.preferredDisplayModeId != bestMode.modeId
        val needsRateUpdate = attrs.preferredRefreshRate != bestMode.refreshRate
        if (needsModeUpdate || needsRateUpdate) {
            attrs.preferredDisplayModeId = bestMode.modeId
            attrs.preferredRefreshRate = bestMode.refreshRate
            window.attributes = attrs
        }
    }
}
