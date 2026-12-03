package com.munish.batterybuddy.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.munish.batterybuddy.battery.BatteryState
import com.munish.batterybuddy.data.BadgeStyle
import com.munish.batterybuddy.overlay.BadgeRenderer
import com.munish.batterybuddy.pet.Mood
import com.munish.batterybuddy.pet.PetKind
import com.munish.batterybuddy.pet.PetRenderer
import com.munish.batterybuddy.pet.PreviewAnimator
import com.munish.batterybuddy.pet.RenderState
import com.munish.batterybuddy.pet.SpriteCache
import kotlinx.coroutines.delay
import kotlin.math.floor

/** True while the activity is resumed, so previews stop animating in the background. */
val LocalResumed = compositionLocalOf { true }

@Composable
fun rememberBatteryState(): BatteryState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(BatteryState()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                state = if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                    BatteryState.from(intent, BatteryState.isPowerSave(c))
                } else {
                    state.copy(powerSave = BatteryState.isPowerSave(c))
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        val sticky = ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (sticky != null) state = BatteryState.from(sticky, BatteryState.isPowerSave(context))
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) {
            }
        }
    }
    return state
}

/** Animated pet drawn with the same bitmaps as the overlay. */
@Composable
fun PetPreview(
    kind: PetKind,
    mood: Mood,
    modifier: Modifier = Modifier,
    battery: BatteryState? = null,
    fps: Int = 10,
) {
    val bucket = battery?.bucket ?: 0
    val sheet = remember(kind, bucket) { SpriteCache.get(kind, bucket) }
    val state = remember { RenderState() }
    val tickState = rememberTickState(fps)
    Canvas(modifier) {
        val tick = tickState.intValue
        PreviewAnimator.fill(
            state, mood, tick,
            charging = battery?.charging == true,
            hot = battery?.hot == true,
            powerSave = battery?.powerSave == true,
        )
        val raw = minOf(size.width, size.height) / PetRenderer.CELL
        // Whole-pixel scale keeps every sprite pixel the same size.
        val unit = if (raw >= 1f) floor(raw) else raw
        val ox = (size.width - unit * PetRenderer.CELL) / 2f
        val oy = (size.height - unit * PetRenderer.CELL) / 2f
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.translate(ox, oy)
            PetRenderer.draw(nc, sheet, state, unit)
            nc.restore()
        }
    }
}

/** Tick holder read only inside draw, so previews redraw without recomposing. */
@Composable
private fun rememberTickState(fps: Int): MutableIntState {
    val resumed = LocalResumed.current
    val tick = remember { mutableIntStateOf(0) }
    LaunchedEffect(resumed, fps) {
        if (!resumed) return@LaunchedEffect
        val step = 1000L / fps
        while (true) {
            delay(step)
            tick.intValue = tick.intValue + 1
        }
    }
    return tick
}

/** Static badge preview using the overlay renderer. */
@Composable
fun BadgePreview(style: BadgeStyle, battery: BatteryState, kind: PetKind, modifier: Modifier = Modifier) {
    val sheet = remember(kind, battery.bucket) { SpriteCache.get(kind, battery.bucket) }
    Canvas(modifier) {
        val h = BadgeRenderer.height(style)
        val w = BadgeRenderer.width(style, battery)
        val raw = minOf(size.height / h, size.width / w)
        val unit = if (raw >= 1f) floor(raw) else raw
        val ox = (size.width - w * unit) / 2f
        val oy = (size.height - h * unit) / 2f
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.translate(ox, oy)
            BadgeRenderer.draw(nc, style, battery, sheet, unit)
            nc.restore()
        }
    }
}
