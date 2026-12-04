package com.munish.batterybuddy.data

import android.content.Context
import android.content.SharedPreferences
import com.munish.batterybuddy.pet.PetKind

enum class BadgeStyle(val label: String) {
    CLASSIC("Classic face"),
    FACE_FILL("Face fill"),
    PET_HEAD("Mini pet"),
    HEART("Heart"),
    DOT("Minimal dot"),
}

enum class BadgePosition(val label: String) {
    STATUS_BAR("Status bar (next to battery)"),
    FOLLOW("Follow first pet"),
    TOP_LEFT("Top left"),
    TOP_RIGHT("Top right"),
    BOTTOM_LEFT("Bottom left"),
    BOTTOM_RIGHT("Bottom right"),
}

enum class AppTheme(val label: String) {
    SYSTEM("System"),
    SUNNY("Sunny Charge"),
    MINT("Mint Pixel"),
    NIGHT("Night Arcade"),
}

data class PetSettings(
    val enabled: Boolean = false,
    val pet: PetKind = PetKind.VOLTY,
    val count: Int = 1,
    val size: Int = 1,
    val speed: Float = 1f,
    val opacity: Float = 1f,
    val fps: Int = 10,
    val allowThrow: Boolean = true,
    val wallClimb: Boolean = true,
    val ceiling: Boolean = true,
    val ghost: Boolean = false,
    val hideLandscape: Boolean = true,
    val startOnBoot: Boolean = true,
    val badgeOn: Boolean = false,
    val badgeStyle: BadgeStyle = BadgeStyle.CLASSIC,
    val badgePos: BadgePosition = BadgePosition.STATUS_BAR,
    /** Status bar mode: distance of the badge's right edge from the screen's right edge, in dp. */
    val badgeOffsetDp: Int = 66,
    /** Status bar mode: badge height as a fraction of the status bar height. */
    val badgeSize: Float = 0.7f,
    val theme: AppTheme = AppTheme.SYSTEM,
    val dynamicColor: Boolean = false,
    val onboarded: Boolean = false,
    val recallToken: Long = 0L,
) {
    /** Screen dp per sprite pixel. */
    val dpPerPixel: Float get() = SIZE_DP[size.coerceIn(0, SIZE_DP.size - 1)]

    companion object {
        val SIZE_DP = floatArrayOf(2f, 2.5f, 3f, 4f)
        val SIZE_LABELS = arrayOf("S", "M", "L", "XL")
        val FPS_OPTIONS = intArrayOf(8, 10, 12)
        val FPS_LABELS = arrayOf("Saver", "Normal", "Smooth")
    }
}

/** Plain SharedPreferences storage. Nothing leaves the device. */
object Prefs {
    private const val FILE = "batterybuddy"

    const val ENABLED = "enabled"
    const val PET = "pet"
    const val COUNT = "count"
    const val SIZE = "size"
    const val SPEED = "speed"
    const val OPACITY = "opacity"
    const val FPS = "fps"
    const val THROW = "allow_throw"
    const val WALL = "wall_climb"
    const val CEILING = "ceiling"
    const val GHOST = "ghost"
    const val HIDE_LAND = "hide_landscape"
    const val BOOT = "start_on_boot"
    const val BADGE_ON = "badge_on"
    const val BADGE_STYLE = "badge_style"
    const val BADGE_POS = "badge_pos"
    const val BADGE_OFFSET = "badge_offset_dp"
    const val BADGE_SIZE = "badge_size"
    private const val MIGRATED_STATUS_BAR = "migrated_status_bar"
    const val THEME = "theme"
    const val DYNAMIC = "dynamic_color"
    const val ONBOARDED = "onboarded"
    const val RECALL = "recall_token"
    /** User turned the pet on before granting the overlay permission. */
    const val PENDING_ON = "pending_on"
    /** The notification permission was requested at least once. */
    const val NOTIF_ASKED = "notif_asked"

    fun sp(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun read(context: Context): PetSettings = read(sp(context))

    fun read(p: SharedPreferences): PetSettings {
        val d = PetSettings()
        val fps = p.getInt(FPS, d.fps)
        return PetSettings(
            enabled = p.getBoolean(ENABLED, d.enabled),
            pet = enumOr(p.getString(PET, null), d.pet),
            count = p.getInt(COUNT, d.count).coerceIn(1, 3),
            size = p.getInt(SIZE, d.size).coerceIn(0, PetSettings.SIZE_DP.size - 1),
            speed = p.getFloat(SPEED, d.speed).coerceIn(0.5f, 2f),
            opacity = p.getFloat(OPACITY, d.opacity).coerceIn(0.3f, 1f),
            fps = if (fps in PetSettings.FPS_OPTIONS) fps else d.fps,
            allowThrow = p.getBoolean(THROW, d.allowThrow),
            wallClimb = p.getBoolean(WALL, d.wallClimb),
            ceiling = p.getBoolean(CEILING, d.ceiling),
            ghost = p.getBoolean(GHOST, d.ghost),
            hideLandscape = p.getBoolean(HIDE_LAND, d.hideLandscape),
            startOnBoot = p.getBoolean(BOOT, d.startOnBoot),
            badgeOn = p.getBoolean(BADGE_ON, d.badgeOn),
            badgeStyle = enumOr(p.getString(BADGE_STYLE, null), d.badgeStyle),
            badgePos = enumOr(p.getString(BADGE_POS, null), d.badgePos),
            badgeOffsetDp = p.getInt(BADGE_OFFSET, d.badgeOffsetDp).coerceIn(0, 200),
            badgeSize = p.getFloat(BADGE_SIZE, d.badgeSize).coerceIn(0.5f, 1f),
            theme = enumOr(p.getString(THEME, null), d.theme),
            dynamicColor = p.getBoolean(DYNAMIC, d.dynamicColor),
            onboarded = p.getBoolean(ONBOARDED, d.onboarded),
            recallToken = p.getLong(RECALL, d.recallToken),
        )
    }

    fun edit(context: Context, block: SharedPreferences.Editor.() -> Unit) {
        val e = sp(context).edit()
        e.block()
        e.apply()
    }

    /**
     * One-time move of users who had the badge following the pet to the new status bar position.
     * Safe to call often; it only acts once.
     */
    fun migrate(context: Context) {
        val p = sp(context)
        if (p.getBoolean(MIGRATED_STATUS_BAR, false)) return
        val e = p.edit()
        if (p.getString(BADGE_POS, null) == BadgePosition.FOLLOW.name) {
            e.putString(BADGE_POS, BadgePosition.STATUS_BAR.name)
        }
        e.putBoolean(MIGRATED_STATUS_BAR, true)
        e.apply()
    }

    fun isEnabled(context: Context): Boolean = sp(context).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, on: Boolean) = edit(context) { putBoolean(ENABLED, on) }

    fun recall(context: Context) = edit(context) { putLong(RECALL, System.currentTimeMillis()) }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, def: T): T =
        if (name == null) def else enumValues<T>().firstOrNull { it.name == name } ?: def
}
