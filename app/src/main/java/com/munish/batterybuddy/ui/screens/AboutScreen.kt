package com.munish.batterybuddy.ui.screens

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munish.batterybuddy.pet.Mood
import com.munish.batterybuddy.pet.PetKind
import com.munish.batterybuddy.ui.PetPreview

private fun versionName(context: Context): String = try {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, 0)
    }
    info.versionName ?: "1.0"
} catch (e: Exception) {
    "1.0"
}

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version = remember { versionName(context) }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PetPreview(PetKind.VOLTY, Mood.FULL, Modifier.fillMaxWidth().height(140.dp))
        SectionCard("Privacy") {
            Text(
                "No internet permission. No data collected or shared. Everything stays on your phone.",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "BatteryBuddy reads your battery level, charging state and temperature from the system, " +
                    "and stores its settings on this device only. There are no ads, no analytics and no accounts.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        SectionCard("Permissions") {
            Text("Display over other apps: lets your pet walk on top of other apps.")
            Text("Foreground service and notification: keeps the pet running and gives you Snooze and Turn off buttons.")
            Text("Run at startup: only used if you turn on Start on boot.")
        }
        SectionCard("About") {
            Text("BatteryBuddy $version")
            Text("A tiny pixel pet whose mood follows your battery.")
        }
    }
}
