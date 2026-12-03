package com.munish.batterybuddy.pet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

/** 3x5 pixel font for digits and the few letters we need. */
object PixelFont {
    private val glyphs: Map<Char, String> = mapOf(
        '0' to "111101101101111",
        '1' to "010110010010111",
        '2' to "111001111100111",
        '3' to "111001111001111",
        '4' to "101101111001001",
        '5' to "111100111001111",
        '6' to "111100111101111",
        '7' to "111001010010010",
        '8' to "111101111101111",
        '9' to "111101111001111",
        '%' to "100001010100001",
        'F' to "111100110100100",
        'E' to "111100110100111",
        'D' to "110101101101110",
        'M' to "101111111101101",
    )

    fun width(s: String): Int = if (s.isEmpty()) 0 else s.length * 4 - 1

    /** Draws into a sprite grid. */
    fun draw(g: Grid, s: String, x: Int, y: Int, c: Int) {
        for (i in s.indices) {
            val bits = glyphs[s[i]] ?: continue
            for (k in 0 until 15) if (bits[k] == '1') g[x + i * 4 + k % 3, y + k / 3] = c
        }
    }

    /** Draws onto a canvas in logical pixel units, each font pixel being [scale] units. */
    fun draw(canvas: Canvas, s: String, x: Float, y: Float, scale: Float, paint: Paint) {
        for (i in s.indices) {
            val bits = glyphs[s[i]] ?: continue
            val gx = x + i * 4 * scale
            for (k in 0 until 15) {
                if (bits[k] == '1') {
                    val px = gx + (k % 3) * scale
                    val py = y + (k / 3) * scale
                    canvas.drawRect(px, py, px + scale, py + scale, paint)
                }
            }
        }
    }
}

/** Small overlay sprites shared by all pets. Built lazily, once. */
object Accessories {
    private fun make(rows: Array<String>, keys: String, colors: IntArray): Bitmap {
        val g = Grid.fromRows(rows, keys)
        return g.toBitmap(intArrayOf(0) + colors)
    }

    private fun c(v: Long): Int = v.toInt()

    val heart: Bitmap by lazy {
        make(
            arrayOf(".RR.RR.", "RWRRRRR", "RRRRRRR", ".RRRRR.", "..RRR..", "...R..."),
            "RW", intArrayOf(c(0xFF5C1A2B), c(0xFFFF6B81), c(0xFFFFFFFF)),
        )
    }

    /** Bolt in dark ink without an outline, for use on bright backgrounds. */
    val boltInk: Bitmap by lazy {
        make(
            arrayOf("...YY", "..YY.", ".YYYY", "YYYY.", "..YY.", ".YY..", ".Y..."),
            "Y", intArrayOf(0, c(0xFF1A1A1A)),
        )
    }

    val zee: Bitmap by lazy {
        make(arrayOf("WWWW", "..W.", ".W..", "WWWW"), "W", intArrayOf(c(0xFF1A1A2E), c(0xFFFFFFFF)))
    }

    val bolt: Bitmap by lazy {
        make(
            arrayOf("...YY", "..YY.", ".YYYY", "YYYY.", "..YY.", ".YY..", ".Y..."),
            "Y", intArrayOf(c(0xFF3B2F00), c(0xFFFFD43B)),
        )
    }

    val food: Array<Bitmap> by lazy {
        val cols = intArrayOf(c(0xFF212529), c(0xFF51CF66), c(0xFFCED4DA))
        arrayOf(
            make(arrayOf("SSSSSSS.", "SGGGGGSS", "SGGGGGSS", "SSSSSSS."), "GS", cols),
            make(arrayOf("..SSSSS.", ".GGGGGSS", "..GGGGSS", "..SSSSS."), "GS", cols),
            make(arrayOf(".....SS.", "....GGSS", ".....GSS", ".....SS."), "GS", cols),
        )
    }

    val nightcap: Bitmap by lazy {
        make(
            arrayOf(".......WW", ".....BBWW", "...BBBBB.", ".BBBBBBB.", "WWWWWWWWW"),
            "BW", intArrayOf(c(0xFF1A1A2E), c(0xFF4C6EF5), c(0xFFFFFFFF)),
        )
    }

    val sweat: Bitmap by lazy {
        make(arrayOf(".B.", "BBB", "BWB", ".B."), "BW", intArrayOf(c(0xFF1864AB), c(0xFF74C0FC), c(0xFFFFFFFF)))
    }

    val sparkle: Bitmap by lazy {
        make(
            arrayOf("..Y..", "..Y..", "YYWYY", "..Y..", "..Y.."),
            "YW", intArrayOf(c(0xFF5C3D00), c(0xFFFFE066), c(0xFFFFFFFF)),
        )
    }

    /** "FEED ME" sign on a stick. */
    val sign: Bitmap by lazy {
        val g = Grid(21, 20)
        g.rect(1, 1, 19, 14, 2)
        g.rect(9, 15, 10, 18, 4)
        PixelFont.draw(g, "FEED", 3, 3, 3)
        PixelFont.draw(g, "ME", 7, 9, 3)
        g.outline(1)
        g.toBitmap(intArrayOf(0, c(0xFF3E2723), c(0xFFFFF4E0), c(0xFFC92A2A), c(0xFF8B5E3C)))
    }
}
