package com.munish.batterybuddy.ui.screens

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munish.batterybuddy.data.PetSettings
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.ui.PetPreview
import com.munish.batterybuddy.ui.SystemScreens
import com.munish.batterybuddy.ui.rememberBatteryState
import com.munish.batterybuddy.ui.setPetEnabled

@Composable
fun HomeScreen(settings: PetSettings, resumeCount: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val battery = rememberBatteryState()
    val mood = battery.mood
    var canOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    LaunchedEffect(resumeCount) { canOverlay = Settings.canDrawOverlays(context) }
    // In phone landscape keep the preview to at most 40% of the screen height.
    val screenH = LocalConfiguration.current.screenHeightDp
    val previewH = minOf(200, (screenH * 0.4f).toInt()).coerceAtLeast(80).dp

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(previewH)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                PetPreview(settings.pet, mood, Modifier.size(previewH - 20.dp), battery, settings.fps)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(battery.levelColor)),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${battery.level}%" + if (battery.charging) "  Charging" else "",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text("${settings.pet.displayName} is ${mood.label.lowercase()}: ${mood.line.lowercase()}.")
            val extras = buildList {
                if (battery.hot) add("Phone is warm (${battery.tempC.toInt()} °C), your pet is sweating.")
                if (battery.powerSave) add("Battery saver is on, nightcap time.")
            }
            for (e in extras) {
                Text(e, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (!canOverlay) {
            SectionCard("Permission needed") {
                Text("Allow \"Display over other apps\" so your pet can walk on your screen.")
                Button(onClick = { SystemScreens.overlayPermission(context) }) { Text("Grant permission") }
            }
        }

        SectionCard(null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pet on screen", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (settings.enabled && canOverlay) "Your pet is out and about" else "Your pet is resting in the app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.enabled && canOverlay,
                    onCheckedChange = { setPetEnabled(context, it) },
                )
            }
            OutlinedButton(
                onClick = { Prefs.recall(context) },
                enabled = settings.enabled && canOverlay,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Bring pet back on screen") }
            Text(
                "Pet missing? Open this app to bring it back.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("Quick Settings tile") {
            Text("Add the BatteryBuddy tile to Quick Settings to show or hide your pet fast.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OutlinedButton(onClick = { TileHelper.requestAdd(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add tile")
                }
            } else {
                Text(
                    "Swipe down twice from the top of the screen, tap the pencil (edit) button, " +
                        "then drag the BatteryBuddy tile into your tiles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
