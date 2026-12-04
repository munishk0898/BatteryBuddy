package com.munish.batterybuddy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.munish.batterybuddy.data.BadgePosition
import com.munish.batterybuddy.data.BadgeStyle
import com.munish.batterybuddy.data.PetSettings
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.ui.BadgePreview
import com.munish.batterybuddy.ui.rememberBatteryState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BadgeScreen(settings: PetSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val battery = rememberBatteryState()
    val narrow = LocalConfiguration.current.screenWidthDp < 360
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(null) {
            SwitchRow(
                "Battery badge",
                "A small battery indicator on screen. Touches pass through it.",
                settings.badgeOn,
            ) { on -> Prefs.edit(context) { putBoolean(Prefs.BADGE_ON, on) } }
        }
        SectionCard("Style") {
            for (style in BadgeStyle.entries) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = style == settings.badgeStyle,
                            role = Role.RadioButton,
                            onClick = { Prefs.edit(context) { putString(Prefs.BADGE_STYLE, style.name) } },
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = style == settings.badgeStyle, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    if (narrow) {
                        // Small screens: label above the preview.
                        Column(Modifier.weight(1f)) {
                            Text(style.label)
                            BadgePreview(style, battery, settings.pet, Modifier.width(110.dp).height(30.dp))
                        }
                    } else {
                        Text(style.label, modifier = Modifier.weight(1f))
                        BadgePreview(style, battery, settings.pet, Modifier.width(110.dp).height(30.dp))
                    }
                }
            }
        }
        SectionCard("Position") {
            ChipGroup(BadgePosition.entries.toList(), settings.badgePos, { it.label }) { pos ->
                Prefs.edit(context) { putString(Prefs.BADGE_POS, pos.name) }
            }
            if (settings.badgePos == BadgePosition.STATUS_BAR) {
                Text(
                    "Android doesn't let apps replace the real battery icon, so the badge sits beside it. " +
                        "Slide it to line up with your battery icon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CommitSlider(
                    "Distance from right edge", settings.badgeOffsetDp.toFloat(), 0f..200f, 99,
                    { "${it.roundToInt()} dp" }, live = true,
                ) { v ->
                    val dp = (v / 2f).roundToInt() * 2
                    if (dp != settings.badgeOffsetDp) Prefs.edit(context) { putInt(Prefs.BADGE_OFFSET, dp) }
                }
                CommitSlider(
                    "Size", settings.badgeSize, 0.5f..1f, 9,
                    { "${(it * 100).roundToInt()}% of status bar" }, live = true,
                ) { v ->
                    if (abs(v - settings.badgeSize) > 0.001f) Prefs.edit(context) { putFloat(Prefs.BADGE_SIZE, v) }
                }
                Text(
                    "It hides on its own when an app goes fullscreen. The previews above show the style; " +
                        "on screen the badge is scaled to your status bar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "Green above 50%, yellow from 20% to 50%, red below 20%.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
