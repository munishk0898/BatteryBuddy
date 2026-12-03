package com.munish.batterybuddy.overlay

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.munish.batterybuddy.battery.BatteryState
import com.munish.batterybuddy.data.BadgeStyle
import com.munish.batterybuddy.pet.Accessories
import com.munish.batterybuddy.pet.FrameId
import com.munish.batterybuddy.pet.Mood
import com.munish.batterybuddy.pet.PixelFont
import com.munish.batterybuddy.pet.SpriteSheet

/** Draws the battery badge pill in logical pixel units. Shared by the overlay and app previews. */
object BadgeRenderer {
    private const val DARK = 0xE6212529.toInt()
    private const val INK = 0xFF1A1A1A.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val FACE_LIGHT = 0xFFFFF9DB.toInt()
    private const val EMPTY = 0xFF495057.toInt()
    /** Outline and feature colour on the dark pill. */
    private const val GREY = 0xFF868E96.toInt()

    private val FACE = arrayOf(
        "...#####...",
        ".##ooooo##.",
        ".#ooooooo#.",
        "#ooooooooo#",
        "#ooooooooo#",
        "#ooooooooo#",
        "#ooooooooo#",
        "#ooooooooo#",
        ".#ooooooo#.",
        ".##ooooo##.",
        "...#####...",
    )

    private val HEART = arrayOf(
        ".###...###.",
        "#ooo#.#ooo#",
        "#oooo#oooo#",
        "#ooooooooo#",
        "#ooooooooo#",
        ".#ooooooo#.",
        "..#ooooo#..",
        "...#ooo#...",
        "....#o#....",
        ".....#.....",
    )

    // Feature pixel lists (x, y pairs) for the 11x11 face
    private val EYES_OPEN = intArrayOf(3, 4, 3, 5, 7, 4, 7, 5)
    private val EYES_HAPPY = intArrayOf(2, 5, 3, 4, 4, 5, 6, 5, 7, 4, 8, 5)
    private val EYES_CLOSED = intArrayOf(2, 5, 3, 5, 7, 5, 8, 5)
    private val MOUTH_SMILE = intArrayOf(3, 7, 4, 8, 5, 8, 6, 8, 7, 7)
    private val MOUTH_BIG = intArrayOf(3, 7, 4, 7, 5, 7, 6, 7, 7, 7, 4, 8, 5, 8, 6, 8)
    private val MOUTH_FLAT = intArrayOf(4, 8, 5, 8, 6, 8)
    private val MOUTH_FROWN = intArrayOf(3, 8, 4, 7, 5, 7, 6, 7, 7, 8)
    private val MOUTH_DOT = intArrayOf(5, 8)

    private val paint = Paint().apply { isAntiAlias = false; isFilterBitmap = false }
    private val pillPaint = Paint().apply { isAntiAlias = true }
    private val rectF = RectF()
    private val src = Rect()

    private var lastLevel = -1
    private var lastText = ""

    private fun text(level: Int): String {
        if (level != lastLevel) {
            lastLevel = level
            lastText = "$level%"
        }
        return lastText
    }

    fun height(style: BadgeStyle): Float = when (style) {
        BadgeStyle.PET_HEAD -> 17f
        BadgeStyle.DOT -> 9f
        else -> 15f
    }

    private fun textX(style: BadgeStyle): Float = when (style) {
        BadgeStyle.PET_HEAD -> 25f
        BadgeStyle.DOT -> 9f
        else -> 15f
    }

    private fun textScale(style: BadgeStyle): Float = if (style == BadgeStyle.DOT) 1f else 2f

    fun width(style: BadgeStyle, b: BatteryState): Float {
        val tw = PixelFont.width(text(b.level)) * textScale(style)
        val bolt = if (b.charging && style != BadgeStyle.DOT) 8f else 0f
        return textX(style) + tw + bolt + 5f
    }

    fun draw(canvas: Canvas, style: BadgeStyle, b: BatteryState, sheet: SpriteSheet?, unit: Float) {
        val w = width(style, b)
        val h = height(style)
        val str = text(b.level)
        val levelColor = b.levelColor
        canvas.save()
        canvas.scale(unit, unit)

        pillPaint.color = if (style == BadgeStyle.CLASSIC) levelColor else DARK
        rectF.set(0f, 0f, w, h)
        canvas.drawRoundRect(rectF, h / 2f, h / 2f, pillPaint)

        val mood = b.mood
        when (style) {
            BadgeStyle.CLASSIC -> drawFace(canvas, 2f, 2f, mood, FACE_LIGHT, -1f, levelColor, INK)
            BadgeStyle.FACE_FILL -> drawFace(canvas, 2f, 2f, mood, levelColor, b.level / 100f, EMPTY, GREY)
            BadgeStyle.HEART -> drawMask(canvas, HEART, 2f, 2.5f, levelColor, b.level / 100f, EMPTY, GREY)
            BadgeStyle.PET_HEAD -> if (sheet != null) {
                src.set(2, 1, 24, 17)
                rectF.set(1f, 0.5f, 23f, 16.5f)
                canvas.drawBitmap(sheet.frame(FrameId.STAND), src, rectF, paint)
            }
            BadgeStyle.DOT -> {
                pillPaint.color = levelColor
                canvas.drawCircle(4.5f, 4.5f, 2.5f, pillPaint)
            }
        }

        val scale = textScale(style)
        paint.color = when (style) {
            BadgeStyle.CLASSIC -> INK
            BadgeStyle.PET_HEAD -> levelColor
            else -> WHITE
        }
        val ty = (h - 5f * scale) / 2f
        val tx = textX(style)
        PixelFont.draw(canvas, str, tx, ty, scale, paint)
        if (b.charging && style != BadgeStyle.DOT) {
            val boltBmp = if (style == BadgeStyle.CLASSIC) Accessories.boltInk else Accessories.bolt
            canvas.drawBitmap(boltBmp, tx + PixelFont.width(str) * scale + 1f, (h - 9f) / 2f, paint)
        }
        canvas.restore()
    }

    private fun drawFace(
        canvas: Canvas, x: Float, y: Float, mood: Mood, fill: Int, level: Float, empty: Int, ink: Int,
    ) {
        drawMask(canvas, FACE, x, y, fill, level, empty, ink)
        val eyes = when (mood) {
            Mood.CHARGING, Mood.FULL -> EYES_HAPPY
            Mood.SLEEPY -> EYES_CLOSED
            else -> EYES_OPEN
        }
        val mouth = when (mood) {
            Mood.CHARGING, Mood.FULL, Mood.PLAYFUL -> MOUTH_BIG
            Mood.NORMAL -> MOUTH_SMILE
            Mood.TIRED -> MOUTH_FLAT
            Mood.SLEEPY -> MOUTH_DOT
            Mood.HUNGRY -> MOUTH_FROWN
        }
        paint.color = ink
        drawPixels(canvas, eyes, x, y)
        drawPixels(canvas, mouth, x, y)
    }

    private fun drawPixels(canvas: Canvas, pts: IntArray, x: Float, y: Float) {
        var i = 0
        while (i + 1 < pts.size) {
            val px = x + pts[i]
            val py = y + pts[i + 1]
            canvas.drawRect(px, py, px + 1f, py + 1f, paint)
            i += 2
        }
    }

    /**
     * Draws a mask: '#' is outline, 'o' is fill. When [level] is 0..1 the fill rises from the
     * bottom and the rest uses [empty]; a negative level fills everything.
     */
    private fun drawMask(
        canvas: Canvas, mask: Array<String>, x: Float, y: Float, fill: Int, level: Float, empty: Int, ink: Int,
    ) {
        val rows = mask.size
        val cut = if (level < 0f) -1 else (rows - 1) - Math.round(level.coerceIn(0f, 1f) * (rows - 2))
        for (r in 0 until rows) {
            val line = mask[r]
            for (c in line.indices) {
                val ch = line[c]
                if (ch == '.') continue
                paint.color = when {
                    ch == '#' -> ink
                    cut < 0 || r >= cut -> fill
                    else -> empty
                }
                canvas.drawRect(x + c, y + r, x + c + 1f, y + r + 1f, paint)
            }
        }
    }
}
