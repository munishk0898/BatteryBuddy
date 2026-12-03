package com.munish.batterybuddy.ui.screens

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.munish.batterybuddy.data.AppTheme
import com.munish.batterybuddy.data.PetSettings
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.ui.SystemScreens
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(settings: PetSettings, resumeCount: Int, modifier: Modifier = Modifier, onAbout: () -> Unit) {
    val context = LocalContext.current
    var canOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    LaunchedEffect(resumeCount) { canOverlay = Settings.canDrawOverlays(context) }

    fun putBool(key: String, v: Boolean) = Prefs.edit(context) { putBoolean(key, v) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard("Pets") {
            CommitSlider(
                "Number of pets", settings.count.toFloat(), 1f..3f, 1,
                { it.roundToInt().toString() },
            ) { v -> Prefs.edit(context) { putInt(Prefs.COUNT, v.roundToInt().coerceIn(1, 3)) } }
            Text("Size", style = MaterialTheme.typography.bodyLarge)
            ChipGroup(listOf(0, 1, 2, 3), settings.size, { PetSettings.SIZE_LABELS[it] }) { v ->
                Prefs.edit(context) { putInt(Prefs.SIZE, v) }
            }
            CommitSlider(
                "Speed", settings.speed, 0.5f..2f, 5,
                { if (kotlin.math.abs(it - 1f) < 0.01f) "Normal" else "%.2fx".format(it) },
            ) { v -> Prefs.edit(context) { putFloat(Prefs.SPEED, v) } }
            CommitSlider(
                "Opacity", settings.opacity, 0.3f..1f, 6,
                { "${(it * 100).roundToInt()}%" },
            ) { v -> Prefs.edit(context) { putFloat(Prefs.OPACITY, v) } }
            Text("Animation smoothness", style = MaterialTheme.typography.bodyLarge)
            ChipGroup(
                PetSettings.FPS_OPTIONS.toList(),
                settings.fps,
                { PetSettings.FPS_LABELS[PetSettings.FPS_OPTIONS.indexOf(it).coerceAtLeast(0)] },
            ) { v ->
                Prefs.edit(context) { putInt(Prefs.FPS, v) }
            }
        }

        SectionCard("Behaviour") {
            SwitchRow("Allow throwing", "Fling your pet and watch it bounce", settings.allowThrow) {
                putBool(Prefs.THROW, it)
            }
            SwitchRow("Wall climbing", "Climbs up the sides of the screen", settings.wallClimb) {
                putBool(Prefs.WALL, it)
            }
            SwitchRow("Ceiling crawl", "Hangs upside down from the top edge", settings.ceiling) {
                putBool(Prefs.CEILING, it)
            }
            SwitchRow(
                "Ghost mode",
                "Taps go through the pet to the app underneath. You can't drag or tap the pet while this is on. " +
                    "Use Snooze in the notification, the Quick Settings tile or Turn off to get it out of the way.",
                settings.ghost,
            ) { putBool(Prefs.GHOST, it) }
            SwitchRow("Hide in landscape", "Good for videos and games", settings.hideLandscape) {
                putBool(Prefs.HIDE_LAND, it)
            }
            SwitchRow("Start on boot", "Brings the pet back after a restart", settings.startOnBoot) {
                putBool(Prefs.BOOT, it)
            }
            Text(
                "The pet always pauses while the screen is off to save battery.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("Look") {
            Text("App colours (the pet is not affected)", style = MaterialTheme.typography.bodyLarge)
            ChipGroup(AppTheme.entries.toList(), settings.theme, { it.label }) { t ->
                Prefs.edit(context) { putString(Prefs.THEME, t.name) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchRow(
                    "Wallpaper colours",
                    if (settings.theme == AppTheme.SYSTEM) "Use colours from your wallpaper" else "Only with the System theme",
                    settings.dynamicColor,
                    enabled = settings.theme == AppTheme.SYSTEM,
                ) { putBool(Prefs.DYNAMIC, it) }
            }
        }

        SectionCard("Permissions") {
            Text(
                if (canOverlay) "Display over other apps: allowed" else "Display over other apps: not allowed",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = { SystemScreens.overlayPermission(context) }, modifier = Modifier.fillMaxWidth()) {
                Text("Overlay permission")
            }
            OutlinedButton(onClick = { SystemScreens.appDetails(context) }, modifier = Modifier.fillMaxWidth()) {
                Text("App info and battery settings")
            }
        }

        Button(onClick = { Prefs.recall(context) }, modifier = Modifier.fillMaxWidth()) {
            Text("Bring pet back on screen")
        }
        OutlinedButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) { Text("About and privacy") }
    }
}
