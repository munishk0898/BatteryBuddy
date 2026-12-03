package com.munish.batterybuddy.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.pet.Mood
import com.munish.batterybuddy.pet.PetKind
import com.munish.batterybuddy.ui.PetPreview
import com.munish.batterybuddy.ui.SystemScreens

@Composable
fun OnboardingScreen(resumeCount: Int) {
    val context = LocalContext.current
    var canOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    fun notifGranted(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    var notifOk by remember { mutableStateOf(notifGranted()) }
    LaunchedEffect(resumeCount) {
        canOverlay = Settings.canDrawOverlays(context)
        notifOk = notifGranted()
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        notifOk = ok
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PetPreview(PetKind.VOLTY, Mood.PLAYFUL, Modifier.fillMaxWidth().height(160.dp))
            Text("Meet BatteryBuddy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("A pixel pet that lives on your screen. It snacks while charging, naps when the battery is low and parties at 100%.")

            SectionCard("1. Display over other apps") {
                Text("Needed so your pet can walk on top of other apps. You can drag it, throw it or tap it.")
                if (canOverlay) {
                    Text("Allowed", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                } else {
                    Button(onClick = { SystemScreens.overlayPermission(context) }) { Text("Open settings") }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SectionCard("2. Notification (optional)") {
                    Text("Android shows a quiet notification while the pet is out. It has a Hide button.")
                    if (notifOk) {
                        Text("Allowed", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    } else {
                        OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Allow notification")
                        }
                    }
                }
            }

            SectionCard("Tip: keep it running") {
                Text("Some phones stop background apps. If your pet disappears, set battery usage for BatteryBuddy to Unrestricted in App info.")
                OutlinedButton(onClick = { SystemScreens.appDetails(context) }) { Text("Open app info") }
            }

            SectionCard("Private by design") {
                Text("No internet permission. No data collected or shared. Everything stays on your phone.")
            }

            Button(
                onClick = { Prefs.edit(context) { putBoolean(Prefs.ONBOARDED, true) } },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (canOverlay) "Let's go" else "Continue without overlay for now") }
        }
    }
}
