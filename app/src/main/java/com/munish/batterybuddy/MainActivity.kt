package com.munish.batterybuddy

import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.overlay.PetOverlayService
import com.munish.batterybuddy.ui.BuddyApp
import com.munish.batterybuddy.ui.LocalResumed

class MainActivity : ComponentActivity() {
    private val resumed = mutableStateOf(false)
    private val resumeCount = mutableIntStateOf(0)
    private var appliedDark: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Prefs.migrate(this)
        setContent {
            CompositionLocalProvider(LocalResumed provides resumed.value) {
                BuddyApp(resumeCount.intValue, onDarkChanged = ::applySystemBars)
            }
        }
    }

    /** Status and navigation bar icons follow the app theme, not the system setting. */
    private fun applySystemBars(dark: Boolean) {
        if (appliedDark == dark) return
        appliedDark = dark
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        val navStyle = if (dark) {
            SystemBarStyle.dark(NAV_SCRIM_DARK)
        } else {
            SystemBarStyle.light(NAV_SCRIM_LIGHT, NAV_SCRIM_DARK)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = navStyle)
    }

    override fun onResume() {
        super.onResume()
        resumed.value = true
        resumeCount.intValue = resumeCount.intValue + 1
        val canOverlay = Settings.canDrawOverlays(this)
        val sp = Prefs.sp(this)
        if (sp.getBoolean(Prefs.PENDING_ON, false)) {
            // The user tapped "on" before granting the permission.
            Prefs.edit(this) {
                putBoolean(Prefs.PENDING_ON, false)
                if (canOverlay) putBoolean(Prefs.ENABLED, true)
            }
            if (canOverlay) PetOverlayService.start(this)
            return
        }
        // Bring the pet back if it should be running (for example after a refused tile or boot start).
        if (canOverlay && Prefs.isEnabled(this) && !PetOverlayService.running) {
            PetOverlayService.start(this)
        }
    }

    override fun onPause() {
        resumed.value = false
        super.onPause()
    }

    private companion object {
        const val NAV_SCRIM_LIGHT = 0xE6FFFFFF.toInt()
        const val NAV_SCRIM_DARK = 0x801B1B1B.toInt()
    }
}
