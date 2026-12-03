package com.munish.batterybuddy.pet

import android.graphics.Canvas
import android.graphics.Paint

enum class Orient { FLOOR, CEILING, LEFT_WALL, RIGHT_WALL }

/** Accessory flags. */
object Acc {
    const val HEART = 1
    const val ZZZ = 2
    const val SIGN = 4
    const val FOOD = 8
    const val BOLT = 16
    const val SWEAT = 32
    const val CAP = 64
    const val SPARKLE = 128
}

/** Everything needed to draw one pet frame. Mutated in place to avoid allocations. */
class RenderState {
    var frame: FrameId = FrameId.STAND
    var facingLeft = false
    var orient = Orient.FLOOR
    var acc = 0
    var tick = 0
    var foodStage = 0
    /** Remaining heart bubble time, 1 to 0. */
    var heart = 0f
    /** Extra upward offset in sprite pixels (used by previews only). */
    var lift = 0f

    fun has(flag: Int): Boolean = (acc and flag) != 0
}

/**
 * Draws a pet inside a 32x32 logical cell. The 24x24 pet sits at (4, 8) so there is room above
 * for bubbles and signs. Bitmaps are drawn without filtering for crisp pixels.
 */
object PetRenderer {
    const val CELL = 32
    private const val OX = 4f
    private const val OY = 8f
    private const val MID = CELL / 2f

    private val paint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
        isDither = false
    }

    fun draw(canvas: Canvas, sheet: SpriteSheet, s: RenderState, unit: Float) {
        canvas.save()
        canvas.scale(unit, unit)

        canvas.save()
        when (s.orient) {
            Orient.FLOOR -> Unit
            Orient.CEILING -> canvas.scale(1f, -1f, MID, MID)
            Orient.LEFT_WALL -> canvas.rotate(90f, MID, MID)
            Orient.RIGHT_WALL -> canvas.rotate(-90f, MID, MID)
        }
        if (s.facingLeft) canvas.scale(-1f, 1f, MID, MID)
        if (s.lift != 0f) canvas.translate(0f, -s.lift)
        val idx = s.frame.ordinal
        canvas.drawBitmap(sheet.frames[idx], OX, OY, paint)
        val head = sheet.headTop[idx].toFloat()
        if (s.has(Acc.FOOD)) {
            canvas.drawBitmap(Accessories.food[s.foodStage.coerceIn(0, 2)], 21f, 22f, paint)
        }
        if (s.has(Acc.CAP)) {
            // Bolt Bot wears the cap on its antenna so the visor stays visible.
            val capDy = if (sheet.kind == PetKind.BOLTBOT) -6f else -4f
            canvas.drawBitmap(Accessories.nightcap, OX + 8f, OY + head + capDy, paint)
        }
        if (s.has(Acc.SWEAT)) {
            val drop = (s.tick / 2) % 6
            canvas.drawBitmap(Accessories.sweat, OX + 19f, OY + head + 2f + drop, paint)
        }
        canvas.restore()

        // Unrotated, unmirrored layer: bubbles and signs stay readable.
        if (s.has(Acc.SIGN)) canvas.drawBitmap(Accessories.sign, 11f, 0f, paint)
        if (s.has(Acc.HEART)) canvas.drawBitmap(Accessories.heart, 12f, 6f * s.heart, paint)
        if (s.has(Acc.ZZZ)) {
            val phase = (s.tick / 5) % 4
            if (phase > 0) canvas.drawBitmap(Accessories.zee, 18f, 12f, paint)
            if (phase > 1) canvas.drawBitmap(Accessories.zee, 22f, 6f, paint)
            if (phase > 2) canvas.drawBitmap(Accessories.zee, 26f, 0f, paint)
        }
        if (s.has(Acc.BOLT) && (s.tick / 5) % 2 == 0) canvas.drawBitmap(Accessories.bolt, 1f, 1f, paint)
        if (s.has(Acc.SPARKLE)) {
            if ((s.tick / 3) % 2 == 0) canvas.drawBitmap(Accessories.sparkle, 2f, 5f, paint)
            else canvas.drawBitmap(Accessories.sparkle, 25f, 2f, paint)
        }
        canvas.restore()
    }
}
