package com.munish.batterybuddy.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.View
import com.munish.batterybuddy.battery.BatteryState
import com.munish.batterybuddy.data.BadgeStyle
import com.munish.batterybuddy.pet.SpriteSheet

/** Small pass-through overlay showing a face and the battery percentage. */
@SuppressLint("ViewConstructor")
class BadgeView(context: Context) : View(context) {
    var style = BadgeStyle.CLASSIC
    var battery = BatteryState()
    var sheet: SpriteSheet? = null
    var unit = 1f
    /** Vertical offset of the pill inside a taller window (status bar mode). */
    var offsetY = 0f

    val widthPx: Int get() = Math.ceil((BadgeRenderer.width(style, battery) * unit).toDouble()).toInt()
    val heightPx: Int get() = Math.ceil((BadgeRenderer.height(style) * unit).toDouble()).toInt()

    override fun onDraw(canvas: Canvas) {
        canvas.save()
        canvas.translate(0f, offsetY)
        BadgeRenderer.draw(canvas, style, battery, sheet, unit)
        canvas.restore()
    }
}
