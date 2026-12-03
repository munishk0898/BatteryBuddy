package com.munish.batterybuddy.pet

/** The four pets. All of them are free. */
enum class PetKind(val displayName: String, val blurb: String) {
    VOLTY("Volty", "A round electric blob with a plug for a tail."),
    MOCHI("Mochi Cat", "A cream loaf cat with a blue collar."),
    SPROUT("Sprout", "A little seed that grew two leaves."),
    BOLTBOT("Bolt Bot", "A boxy robot. Its chest light shows your battery."),
}

/**
 * Palette indices used by the sprite grids. 0 is transparent.
 * Every pet uses at most 7 visible colours plus transparency.
 */
object Pal {
    const val CLEAR = 0
    const val OUT = 1
    const val BODY = 2
    const val SHADE = 3
    const val EYE = 4
    const val C5 = 5
    const val C6 = 6
    const val C7 = 7
}

object PetPalette {
    const val GREEN = 0xFF51CF66.toInt()
    const val YELLOW = 0xFFFCC419.toInt()
    const val RED = 0xFFFF6B6B.toInt()

    /** Battery colour bucket: 0 = green (above 50), 1 = yellow (20 to 50), 2 = red (below 20). */
    fun levelBucket(level: Int): Int = when {
        level > 50 -> 0
        level >= 20 -> 1
        else -> 2
    }

    fun bucketColor(bucket: Int): Int = when (bucket) {
        0 -> GREEN
        1 -> YELLOW
        else -> RED
    }

    fun levelColor(level: Int): Int = bucketColor(levelBucket(level))

    /** ARGB colours indexed by [Pal] constants. */
    fun colors(kind: PetKind, ledColor: Int): IntArray = when (kind) {
        PetKind.VOLTY -> intArrayOf(
            0, 0xFF3B2F00.toInt(), 0xFFFFD43B.toInt(), 0xFFF59F00.toInt(),
            0xFF1A1A1A.toInt(), 0xFFFF8787.toInt(), 0xFFFFFFFF.toInt(), 0,
        )
        PetKind.MOCHI -> intArrayOf(
            0, 0xFF5C4033.toInt(), 0xFFFFF4E0.toInt(), 0xFFE8CFA8.toInt(),
            0xFF2B2B2B.toInt(), 0xFFFFB3C1.toInt(), 0xFF4DABF7.toInt(), 0xFFFCC419.toInt(),
        )
        PetKind.SPROUT -> intArrayOf(
            0, 0xFF1B4332.toInt(), 0xFF8CE99A.toInt(), 0xFF40C057.toInt(),
            0xFF102A1C.toInt(), 0xFFFFA8A8.toInt(), 0xFF2F9E44.toInt(), 0,
        )
        PetKind.BOLTBOT -> intArrayOf(
            0, 0xFF212529.toInt(), 0xFFADB5BD.toInt(), 0xFF6C757D.toInt(),
            0xFFE7F5FF.toInt(), 0xFF22B8CF.toInt(), ledColor, 0xFFFF8787.toInt(),
        )
    }
}
