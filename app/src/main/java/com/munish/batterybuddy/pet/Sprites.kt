package com.munish.batterybuddy.pet

import android.graphics.Bitmap
import com.munish.batterybuddy.pet.Pal.BODY
import com.munish.batterybuddy.pet.Pal.C5
import com.munish.batterybuddy.pet.Pal.C6
import com.munish.batterybuddy.pet.Pal.C7
import com.munish.batterybuddy.pet.Pal.EYE
import com.munish.batterybuddy.pet.Pal.OUT
import com.munish.batterybuddy.pet.Pal.SHADE
import kotlin.math.roundToInt

enum class Eyes { OPEN, CLOSED, HAPPY, WIDE, SLEEPY }
enum class Mouth { SMILE, SMALL, FLAT, OPEN, WIDE, YAWN }
enum class Legs { STAND, SIT, DANGLE, TUCK }

/** Parameters for one procedurally drawn frame. */
class Pose(
    val eyes: Eyes = Eyes.OPEN,
    val mouth: Mouth = Mouth.SMILE,
    val legs: Legs = Legs.STAND,
    val dy: Int = 0,
    val sx: Float = 1f,
    val sy: Float = 1f,
    val lx: Int = 0,
    val rx: Int = 0,
    val liftL: Int = 0,
    val liftR: Int = 0,
)

enum class FrameId(val pose: Pose) {
    STAND(Pose()),
    BOB(Pose(dy = 1)),
    BLINK(Pose(eyes = Eyes.CLOSED)),
    WALK1(Pose(lx = -1, rx = 1, liftR = 1)),
    WALK2(Pose(dy = -1, liftL = 1)),
    WALK3(Pose(lx = 1, rx = -1, liftL = 1)),
    WALK4(Pose(dy = -1, liftR = 1)),
    RUN1(Pose(Eyes.HAPPY, Mouth.OPEN, lx = -2, rx = 2, liftR = 1, dy = -1)),
    RUN2(Pose(Eyes.HAPPY, Mouth.OPEN, dy = -2, lx = -1, rx = 1, liftL = 1, liftR = 1)),
    RUN3(Pose(Eyes.HAPPY, Mouth.OPEN, lx = 2, rx = -2, liftL = 1, dy = -1)),
    RUN4(Pose(Eyes.HAPPY, Mouth.OPEN, dy = -2, lx = 1, rx = -1, liftL = 1, liftR = 1)),
    SIT(Pose(legs = Legs.SIT)),
    SIT_BLINK(Pose(Eyes.CLOSED, legs = Legs.SIT)),
    SQUASH(Pose(Eyes.CLOSED, Mouth.SMALL, Legs.TUCK, sx = 1.2f, sy = 0.78f)),
    JUMP(Pose(Eyes.HAPPY, Mouth.OPEN, Legs.DANGLE, sx = 0.92f, sy = 1.06f, liftL = 1, liftR = 1)),
    FALL(Pose(Eyes.WIDE, Mouth.OPEN, Legs.DANGLE, lx = -1, rx = 1)),
    DANGLE1(Pose(Eyes.WIDE, Mouth.SMALL, Legs.DANGLE, sy = 1.05f, lx = -1, liftR = 1)),
    DANGLE2(Pose(Eyes.OPEN, Mouth.FLAT, Legs.DANGLE, sy = 1.05f, rx = 1, liftL = 1)),
    SLEEP1(Pose(Eyes.CLOSED, Mouth.SMALL, Legs.TUCK, sx = 1.1f, sy = 0.88f)),
    SLEEP2(Pose(Eyes.CLOSED, Mouth.SMALL, Legs.TUCK, sx = 1.12f, sy = 0.85f)),
    YAWN(Pose(Eyes.CLOSED, Mouth.YAWN, Legs.SIT)),
    LIE1(Pose(Eyes.SLEEPY, Mouth.FLAT, Legs.TUCK, sx = 1.2f, sy = 0.66f)),
    LIE2(Pose(Eyes.CLOSED, Mouth.FLAT, Legs.TUCK, sx = 1.2f, sy = 0.66f)),
    EAT1(Pose(Eyes.HAPPY, Mouth.WIDE, Legs.SIT)),
    EAT2(Pose(Eyes.HAPPY, Mouth.SMALL, Legs.SIT, sy = 0.96f)),
    HAPPY(Pose(Eyes.HAPPY, Mouth.OPEN));

    companion object {
        val WALK = arrayOf(WALK1, WALK2, WALK3, WALK4)
        val RUN = arrayOf(RUN1, RUN2, RUN3, RUN4)
    }
}

/** Pre-rendered native-size (24x24) frames for one pet. Drawn scaled with nearest neighbour. */
class SpriteSheet(val kind: PetKind, val frames: Array<Bitmap>, val headTop: IntArray) {
    fun frame(id: FrameId): Bitmap = frames[id.ordinal]
}

object Sprites {
    private interface PetArt {
        /** Draws the pet facing right and returns the top row of its body. */
        fun draw(g: Grid, p: Pose): Int
    }

    const val SIZE = 24
    private const val GROUND = 22

    fun build(kind: PetKind, ledColor: Int): SpriteSheet {
        val palette = PetPalette.colors(kind, ledColor)
        val art: PetArt = when (kind) {
            PetKind.VOLTY -> VoltyArt
            PetKind.MOCHI -> MochiArt
            PetKind.SPROUT -> SproutArt
            PetKind.BOLTBOT -> BotArt
        }
        val ids = FrameId.entries
        val heads = IntArray(ids.size)
        val frames = Array(ids.size) { i ->
            val g = Grid(SIZE, SIZE)
            heads[i] = art.draw(g, ids[i].pose)
            g.outline(OUT)
            g.toBitmap(palette)
        }
        return SpriteSheet(kind, frames, heads)
    }

    private fun bodyBottom(p: Pose): Int = when (p.legs) {
        Legs.STAND -> GROUND - 2
        Legs.SIT -> GROUND - 1
        Legs.DANGLE -> GROUND - 3
        Legs.TUCK -> GROUND
    } + p.dy

    private fun legs(g: Grid, p: Pose, by: Int, xl: Int, xr: Int, c: Int) {
        if (p.legs == Legs.TUCK) return
        val ground = if (p.legs == Legs.DANGLE) by + 3 else GROUND
        g.rect(xl + p.lx, by + 1, xl + p.lx + 1, ground - p.liftL, c)
        g.rect(xr + p.rx, by + 1, xr + p.rx + 1, ground - p.liftR, c)
    }

    private fun eyes(g: Grid, fx: Int, ey: Int, e: Eyes, c: Int) {
        val l = fx - 4
        val r = fx + 3
        when (e) {
            Eyes.OPEN -> {
                g[l, ey - 1] = c; g[l, ey] = c; g[r, ey - 1] = c; g[r, ey] = c
            }
            Eyes.CLOSED -> {
                g[l - 1, ey] = c; g[l, ey] = c; g[r, ey] = c; g[r + 1, ey] = c
            }
            Eyes.HAPPY -> {
                g[l - 1, ey] = c; g[l, ey - 1] = c; g[l + 1, ey] = c
                g[r - 1, ey] = c; g[r, ey - 1] = c; g[r + 1, ey] = c
            }
            Eyes.WIDE -> {
                g.rect(l - 1, ey - 1, l, ey, c); g.rect(r, ey - 1, r + 1, ey, c)
            }
            Eyes.SLEEPY -> {
                g[l - 1, ey - 1] = c; g[l, ey - 1] = c; g[l, ey] = c
                g[r, ey - 1] = c; g[r + 1, ey - 1] = c; g[r, ey] = c
            }
        }
    }

    private fun mouth(g: Grid, fx: Int, my: Int, m: Mouth, c: Int, t: Int) {
        when (m) {
            Mouth.SMILE -> {
                g[fx - 2, my] = c; g[fx - 1, my + 1] = c; g[fx, my + 1] = c; g[fx + 1, my] = c
            }
            Mouth.SMALL -> {
                g[fx - 1, my] = c; g[fx, my] = c
            }
            Mouth.FLAT -> g.rect(fx - 2, my, fx + 1, my, c)
            Mouth.OPEN -> {
                g.rect(fx - 2, my, fx + 1, my, c); g.rect(fx - 1, my + 1, fx, my + 1, t)
            }
            Mouth.WIDE -> {
                g.rect(fx - 2, my, fx + 1, my, c)
                g[fx - 2, my + 1] = c; g[fx + 1, my + 1] = c
                g.rect(fx - 1, my + 1, fx, my + 1, t)
                g.rect(fx - 1, my + 2, fx, my + 2, c)
            }
            Mouth.YAWN -> {
                g.rect(fx - 1, my, fx, my, c)
                g[fx - 2, my + 1] = c; g[fx + 1, my + 1] = c
                g[fx - 2, my + 2] = c; g[fx + 1, my + 2] = c
                g.rect(fx - 1, my + 1, fx, my + 2, t)
                g.rect(fx - 1, my + 3, fx, my + 3, c)
            }
        }
    }

    private fun face(g: Grid, fx: Int, ey: Int, p: Pose, eye: Int, mouthC: Int, tongue: Int, cheek: Int) {
        eyes(g, fx, ey, p.eyes, eye)
        mouth(g, fx, ey + 2, p.mouth, mouthC, tongue)
        if (cheek != 0) {
            cheekPixel(g, fx - 6, ey + 1, cheek); cheekPixel(g, fx - 5, ey + 1, cheek)
            cheekPixel(g, fx + 4, ey + 1, cheek); cheekPixel(g, fx + 5, ey + 1, cheek)
        }
    }

    /** Cheeks are only painted on the body so they never poke outside the outline. */
    private fun cheekPixel(g: Grid, x: Int, y: Int, c: Int) {
        val v = g[x, y]
        if (v == BODY || v == SHADE) g[x, y] = c
    }

    private object VoltyArt : PetArt {
        override fun draw(g: Grid, p: Pose): Int {
            val by = bodyBottom(p)
            val rx = 7.5f * p.sx
            val ry = 7.5f * p.sy
            val cy = by + 1 - ry
            g.ellipse(13f, cy, rx, ry, BODY)
            val top = minOf(g.firstRow(12), g.firstRow(13))
            // Lightning tuft
            g[12, top - 1] = BODY; g[13, top - 1] = BODY
            g[13, top - 2] = BODY; g[14, top - 2] = BODY; g[14, top - 3] = BODY
            g.shade(BODY, SHADE)
            if (g[8, top + 3] == BODY) g[8, top + 3] = C6
            if (g[8, top + 4] == BODY) g[8, top + 4] = C6
            if (g[9, top + 2] == BODY) g[9, top + 2] = C6
            face(g, 14, cy.toInt(), p, EYE, OUT, C5, C5)
            // Plug tail
            val ty = by - 2 - (if (p.liftL > 0) 1 else 0)
            val lx = g.leftEdge(ty)
            if (lx - 5 >= 1) {
                g[lx - 1, ty] = SHADE
                g[lx - 2, ty + 1] = SHADE
                g.rect(lx - 4, ty - 1, lx - 3, ty + 1, SHADE)
                g[lx - 5, ty - 1] = C6
                g[lx - 5, ty + 1] = C6
            }
            legs(g, p, by, 9, 15, SHADE)
            return top
        }
    }

    private object MochiArt : PetArt {
        override fun draw(g: Grid, p: Pose): Int {
            val by = bodyBottom(p)
            val wi = minOf(20, (18 * p.sx).roundToInt())
            val hi = maxOf(6, (13 * p.sy).roundToInt())
            val x0 = 13 - wi / 2
            val x1 = x0 + wi - 1
            val y0 = by - hi + 1
            g.roundRect(x0, y0, x1, by, 4, BODY)
            // Ears
            g.rect(x0 + 1, y0, x0 + 5, y0 + 1, BODY); g.rect(x0 + 1, y0 - 1, x0 + 4, y0 - 1, BODY)
            g.rect(x0 + 1, y0 - 2, x0 + 3, y0 - 2, BODY); g[x0 + 1, y0 - 3] = BODY
            g.rect(x1 - 5, y0, x1 - 1, y0 + 1, BODY); g.rect(x1 - 4, y0 - 1, x1 - 1, y0 - 1, BODY)
            g.rect(x1 - 3, y0 - 2, x1 - 1, y0 - 2, BODY); g[x1 - 1, y0 - 3] = BODY
            g.shade(BODY, SHADE)
            g[x0 + 2, y0 - 1] = C5; g[x0 + 2, y0] = C5; g[x0 + 3, y0] = C5
            g[x1 - 2, y0 - 1] = C5; g[x1 - 2, y0] = C5; g[x1 - 3, y0] = C5
            val ey = y0 + maxOf(3, (4 * p.sy).roundToInt()) + 1
            face(g, 14, ey, p, EYE, OUT, C5, C5)
            g[13, ey + 1] = C5; g[14, ey + 1] = C5 // nose
            val cr = ey + 5
            if (cr <= by - 2) {
                for (x in x0..x1) {
                    val v = g[x, cr]
                    if (v == BODY || v == SHADE) g[x, cr] = C6
                }
                g[13, cr + 1] = C7; g[14, cr + 1] = C7 // bell
            }
            if (x0 >= 3) { // curled tail
                g[x0 - 1, by - 1] = SHADE
                g.rect(x0 - 2, by - 2, x0 - 1, by - 2, SHADE)
                g[x0 - 2, by - 3] = SHADE; g[x0 - 2, by - 4] = SHADE
                g.rect(x0 - 2, by - 5, x0 - 1, by - 5, SHADE)
            }
            legs(g, p, by, 9, 15, SHADE)
            return y0
        }
    }

    private object SproutArt : PetArt {
        override fun draw(g: Grid, p: Pose): Int {
            val by = bodyBottom(p)
            val rx = 6.5f * p.sx
            val ry = 7f * p.sy
            val cy = by + 1 - ry
            g.ellipse(13f, cy, rx, ry, BODY)
            val top = g.firstRow(13)
            g.shade(BODY, SHADE)
            // A 2px stem with two diagonal leaves, kept inside the frame.
            val b = maxOf(top, 6)
            g[13, b - 1] = C6; g[13, b - 2] = C6
            g[12, b - 3] = C6; g[11, b - 3] = C6
            g[11, b - 4] = C6; g[10, b - 4] = C6; g[9, b - 4] = C6
            g[9, b - 5] = C6; g[8, b - 5] = C6
            g[14, b - 3] = C6; g[15, b - 3] = C6
            g[15, b - 4] = C6; g[16, b - 4] = C6; g[17, b - 4] = C6
            g[17, b - 5] = C6; g[18, b - 5] = C6
            g[10, b - 4] = BODY; g[16, b - 4] = BODY
            face(g, 14, cy.toInt() + 1, p, EYE, OUT, C5, C5)
            legs(g, p, by, 9, 15, SHADE)
            return top
        }
    }

    private object BotArt : PetArt {
        override fun draw(g: Grid, p: Pose): Int {
            val by = bodyBottom(p)
            val th = maxOf(3, (6 * p.sy).roundToInt())
            val hh = maxOf(6, (9 * p.sy).roundToInt())
            val tw = (12 * p.sx).roundToInt()
            val hw = (16 * p.sx).roundToInt()
            val tx0 = 13 - tw / 2
            val tx1 = tx0 + tw - 1
            val ty0 = by - th + 1
            val hx0 = 13 - hw / 2
            val hx1 = hx0 + hw - 1
            val hy1 = ty0 - 1
            val hy0 = hy1 - hh + 1
            g.rect(tx0, ty0, tx1, by, BODY)
            g.roundRect(hx0, hy0, hx1, hy1, 2, BODY)
            g.shade(BODY, SHADE)
            // Antenna with a battery-coloured light
            g[13, hy0 - 1] = SHADE
            g.rect(13, hy0 - 3, 14, hy0 - 2, C6)
            val vh = maxOf(2, (4 * p.sy).roundToInt())
            g.rect(8, hy0 + 2, 19, hy0 + 1 + vh, C5)
            eyes(g, 14, hy0 + vh, p.eyes, EYE)
            mouth(g, 14, minOf(hy0 + vh + 3, hy1), p.mouth, OUT, C7)
            // Chest LED
            if (th >= 4) g.rect(12, ty0 + 1, 13, ty0 + 2, C6) else g.rect(12, ty0 + 1, 13, ty0 + 1, C6)
            val ad = if (p.lx < 0) -1 else if (p.lx > 0) 1 else 0
            val ay = ty0 + 1
            g.rect(tx0 - 2, ay + ad, tx0 - 1, ay + ad + 2, SHADE)
            g.rect(tx1 + 1, ay - ad, tx1 + 2, ay - ad + 2, SHADE)
            legs(g, p, by, 9, 15, SHADE)
            return hy0
        }
    }
}

/**
 * Shared cache of sprite sheets. Sheets are tiny (about 60 KB each), so references are simply
 * dropped when no longer wanted and the GC frees them. Bitmaps are not recycled explicitly because
 * the app preview and the overlay may draw the same sheet.
 */
object SpriteCache {
    private val sheets = HashMap<Int, SpriteSheet>()

    @Synchronized
    fun get(kind: PetKind, levelBucket: Int): SpriteSheet {
        val bucket = if (kind == PetKind.BOLTBOT) levelBucket.coerceIn(0, 2) else 0
        val key = kind.ordinal * 4 + bucket
        return sheets.getOrPut(key) { Sprites.build(kind, PetPalette.bucketColor(bucket)) }
    }

    /** Drops every cached sheet except [keep]. */
    @Synchronized
    fun retainOnly(keep: Collection<SpriteSheet>) {
        val it = sheets.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (keep.none { k -> k === e.value }) it.remove()
        }
    }
}
