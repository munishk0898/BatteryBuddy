package com.munish.batterybuddy.pet

import android.graphics.Bitmap

/** Tiny palette-indexed raster used to build sprites once at load time. */
class Grid(val w: Int, val h: Int) {
    val px = IntArray(w * h)
    private val snap = IntArray(w * h)

    operator fun get(x: Int, y: Int): Int =
        if (x in 0 until w && y in 0 until h) px[y * w + x] else 0

    operator fun set(x: Int, y: Int, c: Int) {
        if (x in 0 until w && y in 0 until h) px[y * w + x] = c
    }

    private fun snapAt(x: Int, y: Int): Int =
        if (x in 0 until w && y in 0 until h) snap[y * w + x] else 0

    fun rect(x0: Int, y0: Int, x1: Int, y1: Int, c: Int) {
        for (y in y0..y1) for (x in x0..x1) set(x, y, c)
    }

    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Int) {
        if (rx <= 0f || ry <= 0f) return
        for (y in 0 until h) {
            val dy = (y + 0.5f - cy) / ry
            if (dy * dy > 1f) continue
            for (x in 0 until w) {
                val dx = (x + 0.5f - cx) / rx
                if (dx * dx + dy * dy <= 1f) px[y * w + x] = c
            }
        }
    }

    fun roundRect(x0: Int, y0: Int, x1: Int, y1: Int, r: Int, c: Int) {
        for (y in y0..y1) for (x in x0..x1) {
            val dx = maxOf(x0 + r - x, 0, x - (x1 - r))
            val dy = maxOf(y0 + r - y, 0, y - (y1 - r))
            if (dx * dx + dy * dy <= r * r) set(x, y, c)
        }
    }

    /** Darkens the bottom rim and right edge of [body] pixels. */
    fun shade(body: Int, shade: Int) {
        System.arraycopy(px, 0, snap, 0, px.size)
        for (y in 0 until h) for (x in 0 until w) {
            if (snap[y * w + x] == body && (snapAt(x, y + 2) == 0 || snapAt(x + 1, y) == 0)) {
                px[y * w + x] = shade
            }
        }
    }

    /** Adds a 1px outline around everything that is not transparent. */
    fun outline(c: Int) {
        System.arraycopy(px, 0, snap, 0, px.size)
        for (y in 0 until h) for (x in 0 until w) {
            if (snap[y * w + x] == 0 &&
                (snapAt(x - 1, y) != 0 || snapAt(x + 1, y) != 0 || snapAt(x, y - 1) != 0 || snapAt(x, y + 1) != 0)
            ) {
                px[y * w + x] = c
            }
        }
    }

    fun firstRow(x: Int): Int {
        for (y in 0 until h) if (get(x, y) != 0) return y
        return h
    }

    fun leftEdge(y: Int): Int {
        for (x in 0 until w) if (get(x, y) != 0) return x
        return w
    }

    fun toBitmap(palette: IntArray): Bitmap {
        val out = IntArray(w * h)
        for (i in px.indices) {
            val v = px[i]
            out[i] = if (v == 0 || v >= palette.size) 0 else palette[v]
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    companion object {
        /**
         * Builds a grid from character rows. '.' is transparent, other characters map to
         * palette indices through [keys] (index = position in keys + 2). Index 1 is the outline.
         * When [pad] is true a 1px border is added and outlined.
         */
        fun fromRows(rows: Array<String>, keys: String, pad: Boolean = true): Grid {
            val p = if (pad) 1 else 0
            val gw = rows.maxOf { it.length } + p * 2
            val g = Grid(gw, rows.size + p * 2)
            for (y in rows.indices) {
                val row = rows[y]
                for (x in row.indices) {
                    val k = keys.indexOf(row[x])
                    if (k >= 0) g[x + p, y + p] = k + 2
                    else if (row[x] == '#') g[x + p, y + p] = 1
                }
            }
            if (pad) g.outline(1)
            return g
        }
    }
}
