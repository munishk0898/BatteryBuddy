package com.munish.batterybuddy.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.munish.batterybuddy.MainActivity
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.overlay.PetOverlayService

/** Quick Settings tile that shows or hides the pet. */
class PetTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val turnOn = !Prefs.isEnabled(this)
        if (turnOn) {
            if (!Settings.canDrawOverlays(this)) {
                openApp()
                return
            }
            Prefs.setEnabled(this, true)
            if (!PetOverlayService.start(this)) {
                // The system did not allow a start from here; the app will start it when opened.
                openApp()
            }
        } else {
            Prefs.setEnabled(this, false)
            PetOverlayService.stop(this)
        }
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = Prefs.isEnabled(this) && Settings.canDrawOverlays(this)
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } catch (e: Exception) {
            // Nothing else to do; the tile simply stays off.
        }
    }
}
