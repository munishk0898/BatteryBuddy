package com.munish.batterybuddy.battery

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.PowerManager
import com.munish.batterybuddy.pet.Mood
import com.munish.batterybuddy.pet.PetPalette
import kotlin.math.roundToInt

/** Snapshot of the battery, read from the sticky ACTION_BATTERY_CHANGED broadcast. */
data class BatteryState(
    val level: Int = 50,
    val charging: Boolean = false,
    val full: Boolean = false,
    val tempC: Float = 25f,
    val powerSave: Boolean = false,
) {
    val mood: Mood get() = Mood.of(this)
    val hot: Boolean get() = tempC > 45f
    val levelColor: Int get() = PetPalette.levelColor(level)
    val bucket: Int get() = PetPalette.levelBucket(level)

    companion object {
        fun from(intent: Intent?, powerSave: Boolean): BatteryState {
            if (intent == null) return BatteryState(powerSave = powerSave)
            val raw = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val pct = if (raw >= 0 && scale > 0) (raw * 100f / scale).roundToInt().coerceIn(0, 100) else 50
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                (plugged != 0 && status == BatteryManager.BATTERY_STATUS_FULL)
            val full = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100
            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 250) / 10f
            return BatteryState(pct, charging, full, temp, powerSave)
        }

        fun isPowerSave(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            return pm?.isPowerSaveMode == true
        }
    }
}
