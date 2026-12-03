package com.munish.batterybuddy.pet

import com.munish.batterybuddy.battery.BatteryState

enum class Mood(val label: String, val line: String) {
    CHARGING("Snacking", "Charging, munching happily"),
    FULL("Party time", "Fully charged, celebrating"),
    PLAYFUL("Playful", "Lots of energy, running around"),
    NORMAL("Content", "Strolling about"),
    TIRED("Tired", "Slowing down, sitting more"),
    SLEEPY("Sleepy", "Yawning and napping"),
    HUNGRY("Hungry", "Lying down, please feed me");

    companion object {
        fun of(b: BatteryState): Mood = when {
            b.level >= 100 -> FULL
            b.charging && b.full -> FULL
            b.charging -> CHARGING
            b.level > 80 -> PLAYFUL
            b.level >= 50 -> NORMAL
            b.level >= 20 -> TIRED
            b.level >= 10 -> SLEEPY
            else -> HUNGRY
        }
    }
}
