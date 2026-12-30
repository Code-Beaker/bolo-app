package com.example.services

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.overlay.OverlayRuntimeState
import com.example.utils.PermissionHelper

/**
 * Quick Settings tile allowing one-tap pause/resume of the Bolo! floating pill
 * before opening banking or UPI payment apps.
 */
class BoloQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val status = OverlayRuntimeState.status.value
        when {
            status.isRunning -> {
                val intent = Intent(this, FloatingOverlayService::class.java).apply {
                    action = FloatingOverlayService.ACTION_TOGGLE_PAUSE
                }
                startService(intent)
                val nextPaused = !status.isPaused
                updateTile(isActive = !nextPaused, subtitleText = if (nextPaused) "Paused" else "Active")
            }
            PermissionHelper.canDrawOverlays(this) -> {
                val started = FloatingOverlayService.start(this)
                updateTile(isActive = started, subtitleText = if (started) "Active" else "Tap to start")
            }
            else -> {
                val intent = Intent(this, com.example.MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val pending = PendingIntent.getActivity(
                        this,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    startActivityAndCollapse(pending)
                } else {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(intent)
                }
            }
        }
    }

    private fun refreshTile() {
        val status = OverlayRuntimeState.status.value
        when {
            status.isRunning && !status.isPaused -> updateTile(isActive = true, subtitleText = "Active")
            status.isRunning && status.isPaused -> updateTile(isActive = false, subtitleText = "Paused")
            else -> updateTile(isActive = false, subtitleText = "Off")
        }
    }

    private fun updateTile(isActive: Boolean, subtitleText: String) {
        val tile = qsTile ?: return
        tile.label = getString(R.string.quick_tile_label)
        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitleText
        }
        tile.updateTile()
    }
}
