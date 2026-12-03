package com.munish.batterybuddy.pet

import kotlin.random.Random

/**
 * Behaviour state machine with simple physics. Positions are the top-left of the pet window in
 * screen pixels. [update] is called once per animation tick and fills [render].
 */
class PetBrain(seed: Int) {
    enum class Act { IDLE, WALK, RUN, SIT, SLEEP, YAWN, LIE, EAT, AIR, LAND, DRAG, CLIMB, CEILING, PARKED }

    private val rnd = Random(seed)
    val render = RenderState()

    // Position and velocity (px, px/s)
    var x = 0f
        private set
    var y = 0f
        private set
    private var vx = 0f
    private var vy = 0f

    // Bounds for the window's top-left corner
    private var minX = 0f
    private var minY = 0f
    private var maxX = 0f
    private var maxY = 0f
    private var cell = 100f

    // Options
    var speed = 1f
    var allowThrow = true
    var wallClimb = true
        set(value) {
            field = value
            if (!value && act == Act.CLIMB) letGo()
        }
    var ceiling = true
        set(value) {
            field = value
            if (!value && act == Act.CEILING) letGo()
        }
    /** Small per-pet variation so several pets do not move in lockstep. */
    var personality = 1f

    // State
    var act = Act.AIR
        private set
    private var t = 0f
    private var dur = 0f
    private var tick = 0
    private var dir = 1
    private var happyAir = false
    private var bounces = 0
    private var hops = 0
    private var heartTime = 0f
    private var nextBlink = 2f
    private var blinkLeft = 0f

    var mood = Mood.NORMAL
        private set
    private var charging = false
    private var hot = false
    private var powerSave = false

    val onCeiling: Boolean get() = act == Act.CEILING

    fun setBounds(minX: Float, minY: Float, maxX: Float, maxY: Float, cell: Float) {
        this.minX = minX
        this.minY = minY
        this.maxX = maxOf(minX, maxX)
        this.maxY = maxOf(minY, maxY)
        this.cell = cell
        clampToBounds()
    }

    private fun clampToBounds() {
        x = x.coerceIn(minX, maxX)
        y = y.coerceIn(minY, maxY)
        when (act) {
            Act.CLIMB -> x = if (render.orient == Orient.LEFT_WALL) minX else maxX
            Act.CEILING -> y = minY
            Act.IDLE, Act.WALK, Act.RUN, Act.SIT, Act.SLEEP, Act.YAWN, Act.LIE, Act.EAT, Act.LAND -> y = maxY
            Act.PARKED -> {
                y = maxY
                x = if (dir > 0) minX else maxX
            }
            else -> Unit
        }
    }

    /** Drops the pet from the top of the screen at a horizontal fraction of the width. */
    fun spawn(fraction: Float) {
        x = minX + (maxX - minX) * fraction.coerceIn(0f, 1f)
        y = minY
        vx = 0f
        vy = 0f
        dir = if (rnd.nextBoolean()) 1 else -1
        render.orient = Orient.FLOOR
        startAir(false)
    }

    fun setBattery(newMood: Mood, charging: Boolean, hot: Boolean, powerSave: Boolean) {
        this.charging = charging
        this.hot = hot
        this.powerSave = powerSave
        if (newMood == mood) return
        val old = mood
        mood = newMood
        if (old == Mood.FULL) hops = 0
        if (act == Act.PARKED) return
        val urgent = newMood == Mood.HUNGRY || newMood == Mood.CHARGING || newMood == Mood.FULL ||
            old == Mood.HUNGRY || old == Mood.CHARGING
        if (!urgent) return
        when (act) {
            Act.IDLE, Act.WALK, Act.RUN, Act.SIT, Act.SLEEP, Act.YAWN, Act.LIE, Act.EAT -> chooseNext()
            Act.CLIMB, Act.CEILING -> if (newMood == Mood.HUNGRY) letGo()
            else -> Unit
        }
    }

    // ---- Touch -------------------------------------------------------------------------------

    fun startDrag() {
        act = Act.DRAG
        render.orient = Orient.FLOOR
        vx = 0f
        vy = 0f
        t = 0f
    }

    fun dragTo(nx: Float, ny: Float) {
        x = nx.coerceIn(minX, maxX)
        y = ny.coerceIn(minY, maxY)
    }

    fun release(velX: Float, velY: Float) {
        if (allowThrow) {
            val lim = cell * 40f
            vx = velX.coerceIn(-lim, lim)
            vy = velY.coerceIn(-lim, lim)
        } else {
            vx = 0f
            vy = 0f
        }
        startAir(false)
    }

    fun tap() {
        heartTime = 1.5f
        when (act) {
            Act.CLIMB, Act.CEILING -> letGo()
            Act.DRAG -> startAir(false)
            Act.LIE, Act.AIR, Act.PARKED -> Unit
            else -> {
                vy = -cell * 7f
                vx = 0f
                startAir(true)
            }
        }
    }

    /** Double tap: tuck the pet against the nearest side edge and keep it still for a while. */
    fun tuck(seconds: Float) {
        heartTime = 0f
        hops = 0
        val left = (x - minX) < (maxX - x)
        x = if (left) minX else maxX
        y = maxY
        vx = 0f
        vy = 0f
        // Face the middle of the screen.
        dir = if (left) 1 else -1
        render.orient = Orient.FLOOR
        act = Act.PARKED
        t = 0f
        dur = seconds
        happyIdle = false
    }

    /**
     * How many ticks can be batched together while the pet is resting.
     * 1 means animate every tick.
     */
    val idleBatch: Int
        get() = if (heartTime > 0f) 1 else when (act) {
            Act.SLEEP -> 5
            Act.SIT, Act.LIE, Act.PARKED -> 2
            else -> 1
        }

    val isDragging: Boolean get() = act == Act.DRAG

    fun recall(fraction: Float) {
        hops = 0
        spawn(fraction)
    }

    // ---- Update ------------------------------------------------------------------------------

    fun update(dt: Float) {
        tick++
        t += dt
        lastDt = dt
        if (heartTime > 0f) heartTime -= dt
        var frame = render.frame
        when (act) {
            Act.DRAG -> frame = if ((tick / 3) % 2 == 0) FrameId.DANGLE1 else FrameId.DANGLE2
            Act.AIR -> {
                physics(dt)
                frame = currentFrame()
            }
            else -> {
                stepGround(dt)
                frame = currentFrame()
            }
        }
        fillRender(frame)
    }

    private fun physics(dt: Float) {
        val g = cell * 28f
        vy += g * dt
        x += vx * dt
        y += vy * dt
        y = y.coerceIn(minY, maxY)
        val climbSpeed = cell * 6f
        if (x <= minX) {
            x = minX
            if (wallClimb && vx < -climbSpeed && mood != Mood.HUNGRY) { startClimb(left = true); return }
            vx = -vx * 0.5f
        } else if (x >= maxX) {
            x = maxX
            if (wallClimb && vx > climbSpeed && mood != Mood.HUNGRY) { startClimb(left = false); return }
            vx = -vx * 0.5f
        }
        if (y <= minY) {
            y = minY
            if (ceiling && vy < -climbSpeed && mood != Mood.HUNGRY) { startCeiling(); return }
            vy = -vy * 0.3f
        }
        if (y >= maxY) {
            y = maxY
            if (vy > cell * 8f && bounces < 2) {
                vy = -vy * 0.4f
                vx *= 0.7f
                bounces++
            } else {
                vx = 0f
                vy = 0f
                act = Act.LAND
                t = 0f
                dur = 0.25f
            }
        }
    }

    private fun stepGround(dt: Float) {
        when (act) {
            Act.LAND -> if (t >= dur) {
                if (hops > 0) hop() else chooseNext()
            }
            Act.WALK, Act.RUN -> {
                val v = walkSpeed() * (if (act == Act.RUN) 2.4f else 1f)
                x += dir * v * dt
                if (x <= minX || x >= maxX) {
                    x = x.coerceIn(minX, maxX)
                    val climbChance = if (mood == Mood.PLAYFUL || mood == Mood.FULL) 0.6f else 0.3f
                    if (wallClimb && mood != Mood.HUNGRY && mood != Mood.SLEEPY && rnd.nextFloat() < climbChance) {
                        startClimb(left = x <= minX)
                    } else {
                        dir = -dir
                    }
                }
                if (t >= dur && (act == Act.WALK || act == Act.RUN)) chooseNext()
            }
            Act.CLIMB -> {
                y -= walkSpeed() * 0.8f * dt
                if (y <= minY) {
                    y = minY
                    if (ceiling) startCeiling() else letGo()
                } else if (rnd.nextFloat() < 0.04f * dt) {
                    letGo()
                }
            }
            Act.CEILING -> {
                x += dir * walkSpeed() * 0.8f * dt
                if (x <= minX || x >= maxX) {
                    x = x.coerceIn(minX, maxX)
                    letGo()
                } else if (t >= dur) {
                    letGo()
                }
            }
            Act.EAT -> {
                render.foodStage = minOf(2, (t / 1.5f).toInt())
                if (t >= 4.5f) {
                    act = Act.IDLE
                    t = 0f
                    dur = 1.5f
                    happyIdle = true
                }
            }
            else -> if (t >= dur) chooseNext()
        }
    }

    private var happyIdle = false
    private var lastDt = 0.1f

    private fun walkSpeed(): Float {
        val moodFactor = when (mood) {
            Mood.TIRED -> 0.6f
            Mood.SLEEPY -> 0.4f
            Mood.HUNGRY -> 0.3f
            else -> 1f
        }
        return cell * 0.8f * speed * moodFactor * personality
    }

    private fun currentFrame(): FrameId {
        val blink = updateBlink()
        return when (act) {
            Act.IDLE -> when {
                happyIdle -> FrameId.HAPPY
                blink -> FrameId.BLINK
                (tick / 5) % 2 == 0 -> FrameId.STAND
                else -> FrameId.BOB
            }
            Act.WALK -> FrameId.WALK[(tick / 2) % 4]
            Act.RUN -> FrameId.RUN[tick % 4]
            Act.CLIMB, Act.CEILING -> FrameId.WALK[(tick / 2) % 4]
            Act.SIT, Act.PARKED -> if (blink) FrameId.SIT_BLINK else FrameId.SIT
            Act.SLEEP -> if ((tick / 10) % 2 == 0) FrameId.SLEEP1 else FrameId.SLEEP2
            Act.YAWN -> FrameId.YAWN
            Act.LIE -> if (blink) FrameId.LIE2 else FrameId.LIE1
            Act.EAT -> if ((tick / 3) % 2 == 0) FrameId.EAT1 else FrameId.EAT2
            Act.LAND -> FrameId.SQUASH
            Act.AIR -> if (happyAir) FrameId.JUMP else FrameId.FALL
            Act.DRAG -> FrameId.DANGLE1
        }
    }

    private fun updateBlink(): Boolean {
        if (blinkLeft > 0f) {
            blinkLeft -= lastDt
            return true
        }
        nextBlink -= lastDt
        if (nextBlink <= 0f) {
            blinkLeft = 0.2f
            nextBlink = 2f + rnd.nextFloat() * 3f
        }
        return false
    }

    private fun fillRender(frame: FrameId) {
        val r = render
        r.frame = frame
        r.tick = tick
        r.heart = (heartTime / 1.5f).coerceIn(0f, 1f)
        if (act == Act.CLIMB) {
            // On the left wall the sprite is rotated clockwise, so it faces left to move up.
            r.facingLeft = r.orient == Orient.LEFT_WALL
        } else if (act != Act.DRAG && act != Act.AIR && act != Act.LAND) {
            r.facingLeft = dir < 0
        }
        var a = 0
        if (heartTime > 0f) a = a or Acc.HEART
        if (act == Act.SLEEP) a = a or Acc.ZZZ
        if (act == Act.LIE) a = a or Acc.SIGN
        if (act == Act.EAT) a = a or Acc.FOOD
        if (charging) a = a or Acc.BOLT
        if (hot) a = a or Acc.SWEAT
        if (powerSave) a = a or Acc.CAP
        if (mood == Mood.FULL && (act == Act.AIR || act == Act.LAND) && happyAir) a = a or Acc.SPARKLE
        r.acc = a
    }

    // ---- Transitions -------------------------------------------------------------------------

    private fun startAir(happy: Boolean) {
        act = Act.AIR
        render.orient = Orient.FLOOR
        happyAir = happy
        bounces = 0
        t = 0f
    }

    private fun hop() {
        hops--
        vy = -cell * 5.5f
        vx = 0f
        startAir(true)
    }

    private fun letGo() {
        val o = render.orient
        render.orient = Orient.FLOOR
        vx = when (o) {
            Orient.LEFT_WALL -> cell * 2f
            Orient.RIGHT_WALL -> -cell * 2f
            else -> 0f
        }
        vy = 0f
        startAir(false)
    }

    private fun startClimb(left: Boolean) {
        act = Act.CLIMB
        render.orient = if (left) Orient.LEFT_WALL else Orient.RIGHT_WALL
        x = if (left) minX else maxX
        y = y.coerceIn(minY, maxY)
        vx = 0f
        vy = 0f
        t = 0f
    }

    private fun startCeiling() {
        val from = render.orient
        act = Act.CEILING
        render.orient = Orient.CEILING
        y = minY
        dir = when (from) {
            Orient.LEFT_WALL -> 1
            Orient.RIGHT_WALL -> -1
            else -> if (vx >= 0f) 1 else -1
        }
        vx = 0f
        vy = 0f
        t = 0f
        dur = 3f + rnd.nextFloat() * 6f
    }

    private fun begin(a: Act, minDur: Float, maxDur: Float) {
        act = a
        render.orient = Orient.FLOOR
        y = maxY
        t = 0f
        dur = minDur + rnd.nextFloat() * (maxDur - minDur)
        happyIdle = false
        if (a == Act.WALK || a == Act.RUN) {
            if (rnd.nextFloat() < 0.35f) dir = -dir
            if (x <= minX + 1f) dir = 1
            if (x >= maxX - 1f) dir = -1
        }
    }

    private fun chooseNext() {
        happyIdle = false
        val r = rnd.nextFloat()
        when (mood) {
            Mood.HUNGRY -> begin(Act.LIE, 5f, 10f)
            Mood.CHARGING -> when {
                r < 0.6f -> { begin(Act.EAT, 5f, 5f); render.foodStage = 0 }
                r < 0.8f -> { begin(Act.IDLE, 1.5f, 3f); happyIdle = true }
                else -> begin(Act.WALK, 2f, 4f)
            }
            Mood.FULL -> when {
                r < 0.5f -> { hops = 3; hop() }
                r < 0.8f -> begin(Act.RUN, 2f, 4f)
                else -> { begin(Act.IDLE, 1.5f, 3f); happyIdle = true }
            }
            Mood.PLAYFUL -> when {
                r < 0.45f -> begin(Act.RUN, 2f, 5f)
                r < 0.65f -> begin(Act.WALK, 2f, 5f)
                r < 0.75f -> { hops = 1; hop() }
                else -> begin(Act.IDLE, 1f, 3f)
            }
            Mood.NORMAL -> when {
                r < 0.5f -> begin(Act.WALK, 3f, 7f)
                r < 0.8f -> begin(Act.IDLE, 2f, 4f)
                else -> begin(Act.SIT, 3f, 6f)
            }
            Mood.TIRED -> when {
                r < 0.3f -> begin(Act.WALK, 2f, 5f)
                r < 0.7f -> begin(Act.SIT, 4f, 8f)
                else -> begin(Act.IDLE, 2f, 4f)
            }
            Mood.SLEEPY -> when {
                r < 0.55f -> begin(Act.SLEEP, 6f, 12f)
                r < 0.75f -> begin(Act.YAWN, 1.2f, 1.2f)
                r < 0.9f -> begin(Act.SIT, 3f, 6f)
                else -> begin(Act.WALK, 2f, 4f)
            }
        }
    }
}
