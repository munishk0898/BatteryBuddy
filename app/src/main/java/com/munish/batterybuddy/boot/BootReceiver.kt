package com.munish.batterybuddy.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.overlay.PetOverlayService

/** Starts the pet after a reboot, only if the user enabled it and the overlay permission is granted. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val s = Prefs.read(context)
        if (!s.enabled || !s.startOnBoot) return
        if (!Settings.canDrawOverlays(context)) return
        // start() catches any refusal from the system, so a failed start is silent.
        PetOverlayService.start(context)
    }
}
