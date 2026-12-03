package com.munish.batterybuddy

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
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

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalResumed provides resumed.value) {
                BuddyApp(resumeCount.intValue)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumed.value = true
        resumeCount.intValue = resumeCount.intValue + 1
        // Make sure the pet is running if it should be (for example after a tile or boot start was refused).
        if (Prefs.isEnabled(this) && Settings.canDrawOverlays(this)) {
            PetOverlayService.start(this)
        }
    }

    override fun onPause() {
        resumed.value = false
        super.onPause()
    }
}
