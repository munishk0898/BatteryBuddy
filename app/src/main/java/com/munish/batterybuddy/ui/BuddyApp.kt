@file:OptIn(ExperimentalMaterial3Api::class)

package com.munish.batterybuddy.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.net.toUri
import com.munish.batterybuddy.R
import com.munish.batterybuddy.data.PetSettings
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.overlay.PetOverlayService
import com.munish.batterybuddy.ui.screens.AboutScreen
import com.munish.batterybuddy.ui.screens.BadgeScreen
import com.munish.batterybuddy.ui.screens.HomeScreen
import com.munish.batterybuddy.ui.screens.OnboardingScreen
import com.munish.batterybuddy.ui.screens.PetsScreen
import com.munish.batterybuddy.ui.screens.SettingsScreen
import com.munish.batterybuddy.ui.theme.BuddyTheme

enum class Screen(val title: String, @DrawableRes val icon: Int) {
    HOME("Home", R.drawable.ic_nav_home),
    PETS("Pets", R.drawable.ic_nav_pets),
    BADGE("Badge", R.drawable.ic_nav_badge),
    SETTINGS("Settings", R.drawable.ic_nav_settings),
    ABOUT("About", R.drawable.ic_nav_settings),
}

private val TABS = listOf(Screen.HOME, Screen.PETS, Screen.BADGE, Screen.SETTINGS)

/** Helpers that open system screens. Nothing here touches the network. */
object SystemScreens {
    fun overlayPermission(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())
        if (!launch(context, intent)) launch(context, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
    }

    fun appDetails(context: Context) {
        launch(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
    }

    private fun launch(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}

/** Switches the pet on or off. Returns false if the overlay permission is missing. */
fun setPetEnabled(context: Context, on: Boolean): Boolean {
    if (on && !Settings.canDrawOverlays(context)) {
        SystemScreens.overlayPermission(context)
        return false
    }
    Prefs.setEnabled(context, on)
    if (on) PetOverlayService.start(context) else PetOverlayService.stop(context)
    return true
}

@Composable
fun rememberSettings(): PetSettings {
    val context = LocalContext.current
    val sp = remember { Prefs.sp(context) }
    var settings by remember { mutableStateOf(Prefs.read(sp)) }
    DisposableEffect(sp) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, _ -> settings = Prefs.read(p) }
        sp.registerOnSharedPreferenceChangeListener(listener)
        settings = Prefs.read(sp)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return settings
}

@Composable
fun BuddyApp(resumeCount: Int) {
    val settings = rememberSettings()
    BuddyTheme(settings.theme, settings.dynamicColor) {
        if (!settings.onboarded) {
            OnboardingScreen(resumeCount)
        } else {
            MainScaffold(settings, resumeCount)
        }
    }
}

@Composable
private fun MainScaffold(settings: PetSettings, resumeCount: Int) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    BackHandler(enabled = screen != Screen.HOME) {
        screen = if (screen == Screen.ABOUT) Screen.SETTINGS else Screen.HOME
    }
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(if (screen == Screen.HOME) "BatteryBuddy" else screen.title) }) },
        bottomBar = {
            NavigationBar {
                for (tab in TABS) {
                    val selected = screen == tab || (tab == Screen.SETTINGS && screen == Screen.ABOUT)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { screen = tab },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(tab.title) },
                    )
                }
            }
        },
    ) { padding ->
        val m = Modifier.padding(padding)
        when (screen) {
            Screen.HOME -> HomeScreen(settings, resumeCount, m)
            Screen.PETS -> PetsScreen(settings, m)
            Screen.BADGE -> BadgeScreen(settings, m)
            Screen.SETTINGS -> SettingsScreen(settings, resumeCount, m, onAbout = { screen = Screen.ABOUT })
            Screen.ABOUT -> AboutScreen(m)
        }
    }
}
