package com.munish.batterybuddy.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.munish.batterybuddy.data.AppTheme

private fun scheme(
    dark: Boolean,
    primary: Color,
    onPrimary: Color,
    secondary: Color,
    surface: Color,
    surfaceVariant: Color? = null,
    primaryContainer: Color? = null,
    onPrimaryContainer: Color? = null,
): ColorScheme {
    val onSurface = if (dark) Color(0xFFECE6DA) else Color(0xFF1F1B13)
    val sv = surfaceVariant ?: lerp(surface, primary, if (dark) 0.14f else 0.12f)
    val onSv = lerp(onSurface, surface, 0.25f)
    fun tint(f: Float) = lerp(surface, primary, f)
    val onSecondary = Color(0xFF111111)
    return if (dark) {
        darkColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = lerp(surface, primary, 0.35f), onPrimaryContainer = onSurface,
            secondary = secondary, onSecondary = onSecondary,
            secondaryContainer = lerp(surface, secondary, 0.30f), onSecondaryContainer = onSurface,
            tertiary = secondary, onTertiary = onSecondary,
            background = surface, onBackground = onSurface,
            surface = surface, onSurface = onSurface,
            surfaceVariant = sv, onSurfaceVariant = onSv,
            surfaceTint = primary,
            outline = lerp(onSurface, surface, 0.5f), outlineVariant = lerp(onSurface, surface, 0.8f),
            surfaceContainerLowest = lerp(surface, Color.Black, 0.3f),
            surfaceContainerLow = tint(0.04f),
            surfaceContainer = tint(0.07f),
            surfaceContainerHigh = tint(0.10f),
            surfaceContainerHighest = tint(0.13f),
            surfaceBright = tint(0.16f),
            surfaceDim = surface,
        )
    } else {
        lightColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = primaryContainer ?: lerp(surface, primary, 0.30f),
            onPrimaryContainer = onPrimaryContainer ?: onSurface,
            secondary = secondary, onSecondary = onSecondary,
            secondaryContainer = lerp(surface, secondary, 0.28f), onSecondaryContainer = onSurface,
            tertiary = secondary, onTertiary = onSecondary,
            background = surface, onBackground = onSurface,
            surface = surface, onSurface = onSurface,
            surfaceVariant = sv, onSurfaceVariant = onSv,
            surfaceTint = primary,
            outline = lerp(onSurface, surface, 0.5f), outlineVariant = lerp(onSurface, surface, 0.8f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tint(0.03f),
            surfaceContainer = tint(0.06f),
            surfaceContainerHigh = tint(0.09f),
            surfaceContainerHighest = tint(0.12f),
            surfaceBright = surface,
            surfaceDim = tint(0.10f),
        )
    }
}

// Light schemes use darker primaries for readable text and buttons; the bright brand colour
// becomes the primary container.
private val SunnyLight = scheme(
    false, Color(0xFFA15C00), Color.White, Color(0xFF4DABF7), Color(0xFFFFF9EC),
    primaryContainer = Color(0xFFF59F00), onPrimaryContainer = Color(0xFF2B1D00),
)
private val SunnyDark = scheme(true, Color(0xFFF59F00), Color(0xFF2B1D00), Color(0xFF4DABF7), Color(0xFF1E1A12))
private val MintLight = scheme(
    false, Color(0xFF237032), Color.White, Color(0xFFFF8787), Color(0xFFF3FBF4),
    primaryContainer = Color(0xFF2F9E44), onPrimaryContainer = Color.White,
)
private val MintDark = scheme(true, Color(0xFF2F9E44), Color.White, Color(0xFFFF8787), Color(0xFF121A14))
private val NightArcade = scheme(
    true, Color(0xFF22B8CF), Color(0xFF00222A), Color(0xFFFCC419), Color(0xFF121418), Color(0xFF1F232A),
)

@Composable
fun BuddyTheme(theme: AppTheme, dynamicColor: Boolean, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when (theme) {
        AppTheme.SYSTEM ->
            if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (dark) SunnyDark else SunnyLight
            }
        AppTheme.SUNNY -> if (dark) SunnyDark else SunnyLight
        AppTheme.MINT -> if (dark) MintDark else MintLight
        AppTheme.NIGHT -> NightArcade
    }
    MaterialTheme(colorScheme = colors, content = content)
}

/** Whether the app draws dark, which decides the status bar icon colour. */
fun AppTheme.isDark(systemDark: Boolean): Boolean = this == AppTheme.NIGHT || systemDark
