package com.munish.batterybuddy.overlay

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.DisplayMetrics
import android.view.Surface
import android.view.WindowInsets
import android.view.WindowManager

/** Screen size and rough system bar insets, used to keep pets on screen. */
class ScreenBounds {
    var width = 1080
        private set
    var height = 1920
        private set
    var insetLeft = 0
        private set
    var insetTop = 0
        private set
    var insetRight = 0
        private set
    var insetBottom = 0
        private set
    /** Status bar height in px, even while the bar is hidden. Falls back to 24dp. */
    var statusBarHeight = 0
        private set

    val isLandscape: Boolean get() = width > height

    fun update(context: Context, wm: WindowManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = wm.currentWindowMetrics
            val b = metrics.bounds
            width = b.width()
            height = b.height()
            val nav = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout(),
            )
            val status = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            insetLeft = nav.left
            insetRight = nav.right
            insetBottom = nav.bottom
            insetTop = status.top
            statusBarHeight = status.top
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            width = dm.widthPixels
            height = dm.heightPixels
            val res = context.resources
            val navH = dimen(context, "navigation_bar_height")
            val statusH = dimen(context, "status_bar_height")
            insetTop = statusH
            statusBarHeight = statusH
            val landscape = res.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            @Suppress("DEPRECATION")
            val rotation = wm.defaultDisplay.rotation
            if (landscape) {
                // Phones keep the nav bar on the physical bottom, which is on the left at 270 degrees.
                insetBottom = 0
                if (rotation == Surface.ROTATION_270) {
                    insetLeft = navH
                    insetRight = 0
                } else {
                    insetRight = navH
                    insetLeft = 0
                }
            } else {
                insetBottom = navH
                insetRight = 0
                insetLeft = 0
            }
        }
        fallbackStatusBar(context)
    }

    private fun fallbackStatusBar(context: Context) {
        if (statusBarHeight <= 0) {
            statusBarHeight = (24f * context.resources.displayMetrics.density).toInt()
        }
    }

    @Suppress("DiscouragedApi", "InternalInsetResource")
    private fun dimen(context: Context, name: String): Int {
        val id = context.resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else 0
    }
}
