package com.munish.batterybuddy.pet

/** Stationary looping animation for in-app previews, chosen by mood. */
object PreviewAnimator {
    fun fill(s: RenderState, mood: Mood, tick: Int, charging: Boolean, hot: Boolean, powerSave: Boolean) {
        s.orient = Orient.FLOOR
        s.facingLeft = false
        s.tick = tick
        s.lift = 0f
        s.heart = 0f
        var acc = 0
        val blink = tick % 30 >= 28
        when (mood) {
            Mood.CHARGING -> {
                s.frame = if ((tick / 3) % 2 == 0) FrameId.EAT1 else FrameId.EAT2
                s.foodStage = (tick / 15) % 3
                acc = acc or Acc.FOOD
            }
            Mood.FULL -> {
                val p = tick % 12
                when {
                    p < 2 -> s.frame = FrameId.SQUASH
                    p < 10 -> {
                        s.frame = FrameId.JUMP
                        val k = (p - 2) / 7f
                        s.lift = 24f * k * (1f - k)
                        acc = acc or Acc.SPARKLE
                    }
                    else -> s.frame = FrameId.HAPPY
                }
            }
            Mood.PLAYFUL -> s.frame = FrameId.RUN[tick % 4]
            Mood.NORMAL -> s.frame = when {
                (tick / 40) % 2 == 0 -> FrameId.WALK[(tick / 2) % 4]
                blink -> FrameId.BLINK
                (tick / 5) % 2 == 0 -> FrameId.STAND
                else -> FrameId.BOB
            }
            Mood.TIRED -> s.frame = if (blink) FrameId.SIT_BLINK else FrameId.SIT
            Mood.SLEEPY -> {
                s.frame = if ((tick / 10) % 2 == 0) FrameId.SLEEP1 else FrameId.SLEEP2
                acc = acc or Acc.ZZZ
            }
            Mood.HUNGRY -> {
                s.frame = if (blink) FrameId.LIE2 else FrameId.LIE1
                acc = acc or Acc.SIGN
            }
        }
        if (charging) acc = acc or Acc.BOLT
        if (hot) acc = acc or Acc.SWEAT
        if (powerSave) acc = acc or Acc.CAP
        s.acc = acc
    }
}
