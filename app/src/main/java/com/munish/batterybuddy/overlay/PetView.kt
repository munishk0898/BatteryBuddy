package com.munish.batterybuddy.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import com.munish.batterybuddy.pet.Acc
import com.munish.batterybuddy.pet.PetBrain
import com.munish.batterybuddy.pet.PetRenderer
import com.munish.batterybuddy.pet.SpriteSheet

/** Overlay view for one pet. Draws pre-rendered bitmaps; no Compose here to keep it light. */
@SuppressLint("ViewConstructor")
class PetView(context: Context, val brain: PetBrain, private val listener: Listener) : View(context) {

    interface Listener {
        fun onDragStart(view: PetView)
        fun onDragMove(view: PetView, x: Float, y: Float)
        fun onDragEnd(view: PetView, vx: Float, vy: Float)
        fun onTap(view: PetView)
        fun onDoubleTap(view: PetView)
    }

    var sheet: SpriteSheet? = null
    var unit = 1f

    /** Current window position, kept in sync by the service. */
    var winX = 0
    var winY = 0

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val doubleTapMs = ViewConfiguration.getDoubleTapTimeout().toLong()
    private var lastTapAt = 0L
    private var lastKey = Long.MIN_VALUE

    /**
     * Invalidates only when something visible changed. Accessory animation phases count only
     * while that accessory is shown.
     */
    fun invalidateIfChanged() {
        val r = brain.render
        var key = r.frame.ordinal.toLong()
        key = key * 2 + (if (r.facingLeft) 1 else 0)
        key = key * 4 + r.orient.ordinal
        key = key * 256 + (r.acc and 0xFF)
        key = key * 4 + r.foodStage.coerceIn(0, 3)
        key = key * 8 + (if (r.has(Acc.HEART)) (r.heart * 6f).toInt().coerceIn(0, 7) else 0)
        key = key * 4 + (if (r.has(Acc.ZZZ)) (r.tick / 5) % 4 else 0)
        key = key * 2 + (if (r.has(Acc.BOLT)) (r.tick / 5) % 2 else 0)
        key = key * 2 + (if (r.has(Acc.SPARKLE)) (r.tick / 3) % 2 else 0)
        key = key * 8 + (if (r.has(Acc.SWEAT)) (r.tick / 2) % 6 else 0)
        if (key != lastKey) {
            lastKey = key
            invalidate()
        }
    }

    /** Forces the next [invalidateIfChanged] to redraw (after a size or sheet change). */
    fun forceRedraw() {
        lastKey = Long.MIN_VALUE
        invalidate()
    }
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var dragging = false
    private var tracker: VelocityTracker? = null

    override fun onDraw(canvas: Canvas) {
        val s = sheet ?: return
        PetRenderer.draw(canvas, s, brain.render, unit)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                startX = winX
                startY = winY
                dragging = false
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { addRaw(it, event) }
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.let { addRaw(it, event) }
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && dx * dx + dy * dy > slop * slop) {
                    dragging = true
                    listener.onDragStart(this)
                }
                if (dragging) listener.onDragMove(this, startX + dx, startY + dy)
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    val t = tracker
                    var vx = 0f
                    var vy = 0f
                    if (t != null) {
                        addRaw(t, event)
                        t.computeCurrentVelocity(1000)
                        vx = t.xVelocity
                        vy = t.yVelocity
                    }
                    listener.onDragEnd(this, vx, vy)
                } else {
                    performClick()
                }
                dragging = false
                tracker?.recycle()
                tracker = null
            }
            MotionEvent.ACTION_CANCEL -> {
                if (dragging) listener.onDragEnd(this, 0f, 0f)
                dragging = false
                tracker?.recycle()
                tracker = null
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        val now = SystemClock.uptimeMillis()
        if (now - lastTapAt <= doubleTapMs) {
            lastTapAt = 0L
            listener.onDoubleTap(this)
        } else {
            lastTapAt = now
            listener.onTap(this)
        }
        return true
    }

    /** The window moves under the finger, so track velocity in screen coordinates. */
    private fun addRaw(t: VelocityTracker, e: MotionEvent) {
        val copy = MotionEvent.obtain(e)
        copy.offsetLocation(e.rawX - e.x, e.rawY - e.y)
        t.addMovement(copy)
        copy.recycle()
    }

    override fun onDetachedFromWindow() {
        if (dragging) {
            dragging = false
            listener.onDragEnd(this, 0f, 0f)
        }
        tracker?.recycle()
        tracker = null
        super.onDetachedFromWindow()
    }
}
