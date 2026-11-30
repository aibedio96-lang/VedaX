package com.example.services

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.data.SecurityPreferences

/**
 * Android Quick Settings Tile for Ephemeral Clipboard Shield:
 * Tapping scrubs the clipboard immediately and arms timed protection.
 */
class VedaXClipboardTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val prefs = SecurityPreferences(applicationContext).settings.value
        val currentState = ClipboardShieldController.status.value
        if (currentState.countdownSecondsRemaining != null) {
            ClipboardShieldController.wipeClipboardNow(applicationContext)
        } else {
            ClipboardShieldController.inspectCurrentClipboard(
                context = applicationContext,
                wipeDurationSeconds = prefs.clipboardWipeSeconds,
                forceArmIfAnyText = true
            )
            // If nothing was in clipboard or after inspecting, toggle armed state cleanly
            if (ClipboardShieldController.status.value.countdownSecondsRemaining == null) {
                ClipboardShieldController.wipeClipboardNow(applicationContext)
            }
        }
        syncTileState()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val status = ClipboardShieldController.status.value
        tile.state = if (status.isArmed) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = status.countdownSecondsRemaining?.let { "Wiping in ${it}s" }
                ?: if (status.isArmed) "Tap to scrub" else "Paused"
        }
        tile.updateTile()
    }
}
