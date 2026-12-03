package com.munish.batterybuddy.ui.screens

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import androidx.annotation.RequiresApi
import com.munish.batterybuddy.R
import com.munish.batterybuddy.tile.PetTileService

/** Asks System UI to add the Quick Settings tile (Android 13 and newer). */
object TileHelper {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun requestAdd(context: Context) {
        val sbm = context.getSystemService(StatusBarManager::class.java) ?: return
        try {
            sbm.requestAddTileService(
                ComponentName(context, PetTileService::class.java),
                context.getString(R.string.tile_label),
                Icon.createWithResource(context, R.drawable.ic_qs_pet),
                context.mainExecutor,
            ) { _ -> }
        } catch (e: Exception) {
            // System UI refused (for example the app is not in the foreground); nothing to do.
        }
    }
}
