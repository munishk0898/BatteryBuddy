package com.munish.batterybuddy.overlay

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.munish.batterybuddy.MainActivity
import com.munish.batterybuddy.R
import com.munish.batterybuddy.battery.BatteryState
import com.munish.batterybuddy.data.BadgePosition
import com.munish.batterybuddy.data.PetSettings
import com.munish.batterybuddy.data.Prefs
import com.munish.batterybuddy.pet.PetBrain
import com.munish.batterybuddy.pet.PetKind
import com.munish.batterybuddy.pet.PetRenderer
import com.munish.batterybuddy.pet.SpriteCache
import com.munish.batterybuddy.pet.SpriteSheet
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Foreground service that owns the overlay windows, the battery listener and the animation tick.
 * It reads settings from SharedPreferences and applies changes live.
 */
class PetOverlayService : Service(), SharedPreferences.OnSharedPreferenceChangeListener, PetView.Listener {

    private class Actor(val brain: PetBrain, val view: PetView, val lp: WindowManager.LayoutParams) {
        var attached = false
        var lastX = Int.MIN_VALUE
        var lastY = Int.MIN_VALUE
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowCtx: Context
    private lateinit var wm: WindowManager
    private lateinit var sp: SharedPreferences
    private var settings = PetSettings()

    private val actors = ArrayList<Actor>()
    private var badge: BadgeView? = null
    private var badgeLp: WindowManager.LayoutParams? = null
    private var badgeAttached = false
    private var probe: View? = null
    private var statusBarVisible = true

    private val bounds = ScreenBounds()
    private var battery = BatteryState()
    private var sheet: SpriteSheet? = null
    private var unit = 1f
    private var cellPx = 32

    private var started = false
    private var screenOn = true
    private var hidden = false
    private var ticking = false
    private var nextTick = 0L
    private var pendingBatch = 1
    private var lastPermissionCheck = 0L
    private var density = 0f
    private val tickRunnable = Runnable { onTick() }

    /** Snooze end time on the elapsedRealtime clock (counts deep sleep), or 0 when not snoozed. */
    private var snoozeUntil = 0L
    private val unsnoozeRunnable = Runnable { checkSnooze() }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Power saver changes arrive on their own broadcast, so reuse the tracked value here.
            onBattery(BatteryState.from(intent, battery.powerSave))
        }
    }

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            onBattery(battery.copy(powerSave = BatteryState.isPowerSave(context)))
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> { screenOn = false; stopTicking() }
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    checkSnooze()
                    startTicking()
                }
            }
        }
    }

    private val windowCallbacks = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) = scheduleBoundsUpdate()

        @Deprecated("Deprecated in Java")
        override fun onLowMemory() = Unit
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!goForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP) {
            Prefs.setEnabled(this, false)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this) || !Prefs.isEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!started) {
            if (!setUp()) {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        if (intent?.action == ACTION_SNOOZE) snooze()
        return START_STICKY
    }

    private fun goForeground(): Boolean {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        return try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
            true
        } catch (e: Exception) {
            // Still honour the startForegroundService contract with a bare notification before stopping.
            try {
                val minimal = NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_pet)
                    .setSilent(true)
                    .build()
                ServiceCompat.startForeground(this, NOTIFICATION_ID, minimal, type)
            } catch (e2: Exception) {
                // Nothing more can be done.
            }
            false
        }
    }

    private fun buildNotification(): Notification {
        val nm = NotificationManagerCompat.from(this)
        nm.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(getString(R.string.channel_name))
                .setDescription(getString(R.string.channel_desc))
                .setShowBadge(false)
                .build(),
        )
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, PetOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val snooze = PendingIntent.getService(
            this, 2,
            Intent(this, PetOverlayService::class.java).setAction(ACTION_SNOOZE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pet)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setContentIntent(open)
            .addAction(R.drawable.ic_stat_pet, getString(R.string.notif_snooze), snooze)
            .addAction(R.drawable.ic_stat_pet, getString(R.string.notif_hide), stop)
            .setOngoing(true)
            .setShowWhen(false)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun setUp(): Boolean {
        windowCtx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val dm = getSystemService(DisplayManager::class.java)
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                createDisplayContext(display)
                    .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
            } else {
                this
            }
        } else {
            this
        }
        wm = windowCtx.getSystemService(WindowManager::class.java) ?: return false
        if (windowCtx !== this) windowCtx.registerComponentCallbacks(windowCallbacks)

        Prefs.migrate(this)
        sp = Prefs.sp(this)
        settings = Prefs.read(sp)
        sp.registerOnSharedPreferenceChangeListener(this)

        val sticky = ContextCompat.registerReceiver(
            this, batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        battery = BatteryState.from(sticky, BatteryState.isPowerSave(this))
        ContextCompat.registerReceiver(
            this, powerReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, screenReceiver, screenFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        screenOn = pm?.isInteractive ?: true

        started = true
        running = true
        computeUnit()
        bounds.update(windowCtx, wm)
        loadSheet()
        rebuildPets()
        rebuildBadge()
        applyVisibility()
        startTicking()
        return true
    }

    override fun onDestroy() {
        running = false
        stopTicking()
        handler.removeCallbacksAndMessages(null)
        if (started) {
            started = false
            sp.unregisterOnSharedPreferenceChangeListener(this)
            safeUnregister(batteryReceiver)
            safeUnregister(powerReceiver)
            safeUnregister(screenReceiver)
            if (windowCtx !== this) {
                try { windowCtx.unregisterComponentCallbacks(windowCallbacks) } catch (e: Exception) { }
            }
            removeAllPets()
            removeBadge()
        }
        super.onDestroy()
    }

    private fun safeUnregister(r: BroadcastReceiver) {
        try { unregisterReceiver(r) } catch (e: Exception) { }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scheduleBoundsUpdate()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            // App screens are gone: keep only the sheet the overlay is drawing.
            val keep = sheet
            SpriteCache.retainOnly(if (keep != null) listOf(keep) else emptyList())
        }
    }

    private val boundsRunnable = Runnable { refreshBounds() }

    private fun scheduleBoundsUpdate() {
        if (!started) return
        handler.removeCallbacks(boundsRunnable)
        handler.post(boundsRunnable)
        handler.postDelayed(boundsRunnable, 400)
    }

    private fun refreshBounds() {
        if (!started) return
        bounds.update(windowCtx, wm)
        if (windowCtx.resources.displayMetrics.density != density) {
            applySize()
        } else {
            applyBounds()
            // Status bar height can change with rotation.
            resizeBadge()
            positionBadge()
        }
        applyVisibility()
    }

    // ---- Pets --------------------------------------------------------------------------------

    private fun computeUnit() {
        density = windowCtx.resources.displayMetrics.density
        unit = settings.dpPerPixel * density
        cellPx = ceil(PetRenderer.CELL * unit).toInt()
    }

    private fun loadSheet() {
        sheet = SpriteCache.get(settings.pet, battery.bucket)
        for (i in actors.indices) {
            val v = actors[i].view
            v.sheet = sheet
            v.forceRedraw()
        }
        badge?.sheet = sheet
        badge?.invalidate()
    }

    private fun overlayFlags(): Int {
        var f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (settings.ghost) f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return f
    }

    /**
     * Android 12+ blocks touches when the combined opacity of untouchable overlays above the touch
     * point is over 0.8. Ghost pets and the (always untouchable) badge can overlap, so keep each
     * low enough that any overlap stays under that limit.
     */
    private fun petAlpha(): Float {
        if (!settings.ghost) return settings.opacity
        val cap = if (settings.count > 1) 0.35f else 0.5f
        return min(settings.opacity, cap)
    }

    /**
     * Status bar mode uses full opacity: it only covers the status bar row, where touches go to the
     * system status bar window above it. Elsewhere the badge may overlap app content, so cap it.
     */
    private fun badgeAlpha(): Float = if (isStatusBarMode()) 1f else min(settings.opacity, 0.5f)

    private fun newLayoutParams(w: Int, h: Int, flags: Int, alpha: Float): WindowManager.LayoutParams {
        val lp = WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.alpha = alpha
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        lp.title = "BatteryBuddy"
        return lp
    }

    private fun rebuildPets() {
        removeAllPets()
        actors.clear()
        val n = settings.count
        for (i in 0 until n) {
            val brain = PetBrain(SystemClock.uptimeMillis().toInt() + i * 7919)
            brain.personality = 1f - 0.12f * i
            applyBrainOptions(brain)
            val view = PetView(windowCtx, brain, this)
            view.sheet = sheet
            view.unit = unit
            val lp = newLayoutParams(cellPx, cellPx, overlayFlags(), petAlpha())
            val actor = Actor(brain, view, lp)
            actors.add(actor)
            setBrainBounds(brain)
            brain.setBattery(battery.mood, battery.charging, battery.hot, battery.powerSave)
            brain.spawn((i + 1f) / (n + 1f))
            lp.x = brain.x.roundToInt()
            lp.y = brain.y.roundToInt()
            view.winX = lp.x
            view.winY = lp.y
        }
    }

    private fun applyBrainOptions(b: PetBrain) {
        b.speed = settings.speed
        b.allowThrow = settings.allowThrow
        b.wallClimb = settings.wallClimb
        b.ceiling = settings.ceiling
    }

    private fun setBrainBounds(b: PetBrain) {
        val minX = bounds.insetLeft.toFloat()
        val maxX = (bounds.width - bounds.insetRight - cellPx).toFloat()
        val maxY = (bounds.height - bounds.insetBottom - cellPx).toFloat()
        b.setBounds(minX, 0f, maxX, maxY, cellPx.toFloat())
    }

    private fun applyBounds() {
        for (a in actors) setBrainBounds(a.brain)
        positionAll()
    }

    private fun attachPets() {
        for (a in actors) {
            if (a.attached) continue
            try {
                wm.addView(a.view, a.lp)
                a.attached = true
                a.lastX = a.lp.x
                a.lastY = a.lp.y
            } catch (e: Exception) {
                // BadTokenException or permission revoked
                a.attached = false
            }
        }
        if (actors.isNotEmpty() && actors.none { it.attached } && !Settings.canDrawOverlays(this)) {
            Prefs.setEnabled(this, false)
            stopSelf()
        }
    }

    private fun detachPets() {
        for (a in actors) {
            if (!a.attached) continue
            try { wm.removeViewImmediate(a.view) } catch (e: Exception) { }
            a.attached = false
        }
    }

    private fun removeAllPets() {
        detachPets()
    }

    private fun updateLayout(view: View, lp: WindowManager.LayoutParams) {
        try { wm.updateViewLayout(view, lp) } catch (e: Exception) { }
    }

    private fun positionAll() {
        for (i in actors.indices) {
            val a = actors[i]
            val nx = a.brain.x.roundToInt()
            val ny = a.brain.y.roundToInt()
            if (nx != a.lastX || ny != a.lastY) {
                a.lp.x = nx
                a.lp.y = ny
                a.view.winX = nx
                a.view.winY = ny
                a.lastX = nx
                a.lastY = ny
                if (a.attached) updateLayout(a.view, a.lp)
            }
        }
        positionBadge()
    }

    private fun applyWindowStyle() {
        val flags = overlayFlags()
        val alpha = petAlpha()
        for (a in actors) {
            a.lp.flags = flags
            a.lp.alpha = alpha
            if (a.attached) updateLayout(a.view, a.lp)
        }
        badgeLp?.let { lp ->
            lp.alpha = badgeAlpha()
            if (badgeAttached) badge?.let { updateLayout(it, lp) }
        }
    }

    private fun applySize() {
        computeUnit()
        for (a in actors) {
            a.view.unit = unit
            a.lp.width = cellPx
            a.lp.height = cellPx
            setBrainBounds(a.brain)
            a.lastX = Int.MIN_VALUE
            if (a.attached) updateLayout(a.view, a.lp)
            a.view.forceRedraw()
        }
        resizeBadge()
        positionAll()
    }

    private fun applyVisibility() {
        val shouldHide = (settings.hideLandscape && bounds.isLandscape) || snoozeUntil != 0L
        hidden = shouldHide
        if (shouldHide) {
            detachPets()
            stopTicking()
        } else {
            attachPets()
            startTicking()
        }
        syncBadge()
    }

    // ---- Badge -------------------------------------------------------------------------------

    private fun isStatusBarMode(): Boolean = settings.badgePos == BadgePosition.STATUS_BAR

    /**
     * Size of one badge pixel. In status bar mode the badge is scaled to a fraction of the status
     * bar height, using a whole-pixel scale where it is big enough to matter.
     */
    private fun badgeUnit(): Float {
        if (!isStatusBarMode()) return 1.6f * windowCtx.resources.displayMetrics.density
        val target = bounds.statusBarHeight * settings.badgeSize
        val raw = target / BadgeRenderer.height(settings.badgeStyle)
        return if (raw >= 2f) floor(raw) else raw
    }

    private fun rebuildBadge() {
        removeBadge()
        if (!settings.badgeOn) return
        val v = BadgeView(windowCtx)
        v.style = settings.badgeStyle
        v.battery = battery
        v.sheet = sheet
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        val lp = newLayoutParams(1, 1, flags, badgeAlpha())
        if (isStatusBarMode()) lp.gravity = Gravity.TOP or Gravity.END
        badge = v
        badgeLp = lp
        resizeBadge()
        positionBadge()
        if (isStatusBarMode()) attachProbe()
        syncBadge()
    }

    /** Shows the badge unless everything is hidden or, in status bar mode, the status bar is hidden. */
    private fun syncBadge() {
        val want = badge != null && !hidden && (!isStatusBarMode() || statusBarVisible)
        if (want) attachBadge() else detachBadge()
    }

    private fun attachBadge() {
        val v = badge ?: return
        val lp = badgeLp ?: return
        if (badgeAttached) return
        try {
            wm.addView(v, lp)
            badgeAttached = true
        } catch (e: Exception) {
            badgeAttached = false
        }
    }

    private fun detachBadge() {
        val v = badge ?: return
        if (!badgeAttached) return
        try { wm.removeViewImmediate(v) } catch (e: Exception) { }
        badgeAttached = false
    }

    private fun removeBadge() {
        detachBadge()
        detachProbe()
        badge = null
        badgeLp = null
    }

    private fun resizeBadge() {
        val v = badge ?: return
        val lp = badgeLp ?: return
        v.unit = badgeUnit()
        val w = v.widthPx
        val h: Int
        if (isStatusBarMode()) {
            // The window spans the status bar height; the pill is centred inside it.
            h = maxOf(1, bounds.statusBarHeight)
            v.offsetY = floor((h - BadgeRenderer.height(v.style) * v.unit) / 2f).coerceAtLeast(0f)
        } else {
            h = v.heightPx
            v.offsetY = 0f
        }
        if (w != lp.width || h != lp.height) {
            lp.width = w
            lp.height = h
            if (badgeAttached) updateLayout(v, lp)
        }
        v.invalidate()
    }

    private fun positionBadge() {
        val v = badge ?: return
        val lp = badgeLp ?: return
        val density = windowCtx.resources.displayMetrics.density
        if (isStatusBarMode()) {
            // Gravity is TOP|END, so x is the gap between the badge and the right edge.
            val nx = (settings.badgeOffsetDp * density).roundToInt()
            if (nx != lp.x || lp.y != 0) {
                lp.x = nx
                lp.y = 0
                if (badgeAttached) updateLayout(v, lp)
            }
            return
        }
        val margin = (8 * density).roundToInt()
        val w = lp.width
        val h = lp.height
        var nx: Int
        var ny: Int
        when (settings.badgePos) {
            BadgePosition.STATUS_BAR -> return
            BadgePosition.FOLLOW -> {
                val a = actors.firstOrNull() ?: return
                nx = a.lp.x + cellPx / 2 - w / 2
                ny = if (a.brain.onCeiling) a.lp.y + cellPx else a.lp.y + (6 * unit).roundToInt() - h
            }
            BadgePosition.TOP_LEFT -> {
                nx = bounds.insetLeft + margin
                ny = bounds.insetTop + margin
            }
            BadgePosition.TOP_RIGHT -> {
                nx = bounds.width - bounds.insetRight - margin - w
                ny = bounds.insetTop + margin
            }
            BadgePosition.BOTTOM_LEFT -> {
                nx = bounds.insetLeft + margin
                ny = bounds.height - bounds.insetBottom - margin - h
            }
            BadgePosition.BOTTOM_RIGHT -> {
                nx = bounds.width - bounds.insetRight - margin - w
                ny = bounds.height - bounds.insetBottom - margin - h
            }
        }
        nx = nx.coerceIn(0, maxOf(0, bounds.width - w))
        ny = ny.coerceIn(0, maxOf(0, bounds.height - h))
        if (nx != lp.x || ny != lp.y) {
            lp.x = nx
            lp.y = ny
            if (badgeAttached) updateLayout(v, lp)
        }
    }

    // ---- Status bar visibility probe ----------------------------------------------------------

    /**
     * A 1px wide, fully transparent, untouchable window whose only job is to hear whether the
     * status bar is showing, so the status bar badge can hide during fullscreen video and games.
     * Alpha 0 keeps it out of Android 12's touch occlusion checks.
     */
    private fun attachProbe() {
        if (probe != null) return
        val v = View(windowCtx)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            v.setOnApplyWindowInsetsListener { _, insets ->
                onStatusBarVisibility(insets.isVisible(WindowInsets.Type.statusBars()))
                insets
            }
        } else {
            @Suppress("DEPRECATION")
            v.setOnSystemUiVisibilityChangeListener { vis ->
                onStatusBarVisibility((vis and View.SYSTEM_UI_FLAG_FULLSCREEN) == 0)
            }
        }
        val lp = WindowManager.LayoutParams(
            1,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.alpha = 0f
        lp.title = "BatteryBuddy probe"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) lp.fitInsetsTypes = 0
        try {
            wm.addView(v, lp)
            probe = v
        } catch (e: Exception) {
            probe = null
        }
    }

    private fun detachProbe() {
        val v = probe ?: return
        try { wm.removeViewImmediate(v) } catch (e: Exception) { }
        probe = null
        statusBarVisible = true
    }

    private fun onStatusBarVisibility(visible: Boolean) {
        if (visible == statusBarVisible) return
        statusBarVisible = visible
        syncBadge()
    }

    // ---- Battery -----------------------------------------------------------------------------

    private fun onBattery(b: BatteryState) {
        val old = battery
        battery = b
        if (!started) return
        if (b.level == old.level && b.charging == old.charging && b.full == old.full && b.hot == old.hot &&
            b.powerSave == old.powerSave && b.bucket == old.bucket
        ) {
            return
        }
        if (old.bucket != b.bucket && settings.pet == PetKind.BOLTBOT) loadSheet()
        for (i in actors.indices) actors[i].brain.setBattery(b.mood, b.charging, b.hot, b.powerSave)
        val bv = badge
        if (bv != null && (b.level != old.level || b.charging != old.charging || b.bucket != old.bucket)) {
            bv.battery = b
            bv.sheet = sheet
            resizeBadge()
            positionBadge()
        }
    }

    // ---- Tick --------------------------------------------------------------------------------

    private fun interval(): Long = (1000L / settings.fps).coerceAtLeast(16L)

    private fun startTicking() {
        if (ticking || !started || !screenOn || hidden) return
        ticking = true
        pendingBatch = 1
        nextTick = SystemClock.uptimeMillis() + interval()
        handler.postAtTime(tickRunnable, nextTick)
    }

    /** Ends a batched idle wait early so a touch gets an immediate response. */
    private fun kick() {
        if (!ticking || pendingBatch <= 1) return
        handler.removeCallbacks(tickRunnable)
        pendingBatch = 1
        nextTick = SystemClock.uptimeMillis() + interval()
        handler.postAtTime(tickRunnable, nextTick)
    }

    private fun stopTicking() {
        ticking = false
        handler.removeCallbacks(tickRunnable)
    }

    private fun onTick() {
        if (!ticking) return
        val now = SystemClock.uptimeMillis()
        if (now - lastPermissionCheck >= PERMISSION_CHECK_MS) {
            lastPermissionCheck = now
            if (!Settings.canDrawOverlays(this)) {
                // Permission was revoked: stop gracefully.
                Prefs.setEnabled(this, false)
                stopSelf()
                return
            }
        }
        val dt = 1f / settings.fps
        val n = actors.size
        for (i in 0 until n) {
            val a = actors[i]
            for (k in 0 until pendingBatch) a.brain.update(dt)
            if (a.attached) a.view.invalidateIfChanged()
        }
        positionAll()

        // When every pet is resting, wake up less often and catch up in one go.
        var batch = if (n == 0) 1 else Int.MAX_VALUE
        for (i in 0 until n) {
            val b = actors[i].brain
            batch = if (b.isDragging) 1 else minOf(batch, b.idleBatch)
        }
        pendingBatch = batch.coerceIn(1, 5)
        val step = interval() * pendingBatch
        nextTick += step
        val after = SystemClock.uptimeMillis()
        if (nextTick <= after) nextTick = after + step
        handler.postAtTime(tickRunnable, nextTick)
    }

    // ---- Snooze ------------------------------------------------------------------------------

    private fun snooze() {
        snoozeUntil = SystemClock.elapsedRealtime() + SNOOZE_MS
        handler.removeCallbacks(unsnoozeRunnable)
        handler.postDelayed(unsnoozeRunnable, SNOOZE_MS)
        applyVisibility()
    }

    /** Called by a timer and on screen-on, since the timer pauses during deep sleep. */
    private fun checkSnooze() {
        if (snoozeUntil == 0L || !started) return
        val left = snoozeUntil - SystemClock.elapsedRealtime()
        if (left > 0L) {
            handler.removeCallbacks(unsnoozeRunnable)
            handler.postDelayed(unsnoozeRunnable, left)
            return
        }
        snoozeUntil = 0L
        applyVisibility()
    }

    // ---- Drag and tap from PetView ------------------------------------------------------------

    private fun actorFor(view: PetView): Actor? {
        for (i in actors.indices) if (actors[i].view === view) return actors[i]
        return null
    }

    override fun onDragStart(view: PetView) {
        actorFor(view)?.brain?.startDrag()
        kick()
    }

    override fun onDragMove(view: PetView, x: Float, y: Float) {
        val a = actorFor(view) ?: return
        a.brain.dragTo(x, y)
        positionAll()
    }

    override fun onDragEnd(view: PetView, vx: Float, vy: Float) {
        actorFor(view)?.brain?.release(vx, vy)
    }

    override fun onTap(view: PetView) {
        actorFor(view)?.brain?.tap()
        kick()
    }

    override fun onDoubleTap(view: PetView) {
        actorFor(view)?.brain?.tuck(TUCK_SECONDS)
        positionAll()
        kick()
    }

    // ---- Settings ----------------------------------------------------------------------------

    override fun onSharedPreferenceChanged(prefs: SharedPreferences?, key: String?) {
        if (!started) return
        val old = settings
        val s = Prefs.read(sp)
        settings = s
        if (!s.enabled) {
            stopSelf()
            return
        }
        if (s.pet != old.pet) loadSheet()
        if (s.count != old.count) {
            rebuildPets()
            if (!hidden) attachPets()
        }
        if (s.size != old.size) applySize()
        if (s.speed != old.speed || s.allowThrow != old.allowThrow || s.wallClimb != old.wallClimb ||
            s.ceiling != old.ceiling
        ) {
            for (a in actors) applyBrainOptions(a.brain)
        }
        if (s.ghost != old.ghost || s.opacity != old.opacity || s.count != old.count) applyWindowStyle()
        if (s.fps != old.fps && ticking) {
            stopTicking()
            startTicking()
        }
        if (s.badgeOn != old.badgeOn || s.badgeStyle != old.badgeStyle || s.badgePos != old.badgePos) {
            rebuildBadge()
        } else if (s.badgeOffsetDp != old.badgeOffsetDp || s.badgeSize != old.badgeSize) {
            resizeBadge()
            positionBadge()
        }
        if (s.hideLandscape != old.hideLandscape) applyVisibility()
        if (s.recallToken != old.recallToken) {
            val n = actors.size
            actors.forEachIndexed { i, a -> a.brain.recall((i + 1f) / (n + 1f)) }
            positionAll()
        }
    }

    companion object {
        const val ACTION_STOP = "com.munish.batterybuddy.action.STOP"
        const val ACTION_SNOOZE = "com.munish.batterybuddy.action.SNOOZE"
        private const val SNOOZE_MS = 15 * 60 * 1000L
        private const val PERMISSION_CHECK_MS = 30_000L
        private const val TUCK_SECONDS = 600f

        /** True while the service has its overlay set up. Only read on the main thread. */
        @Volatile
        var running = false
            private set
        private const val CHANNEL_ID = "pet"
        private const val NOTIFICATION_ID = 7

        /** Starts the overlay. Returns false if the system refused (for example from background). */
        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            return try {
                ContextCompat.startForegroundService(context, Intent(context, PetOverlayService::class.java))
                true
            } catch (e: Exception) {
                false
            }
        }

        /**
         * Turns the pet off. The running service sees the preference change and stops itself, which
         * avoids racing a pending startForegroundService call.
         */
        fun stop(context: Context) {
            Prefs.setEnabled(context, false)
        }
    }
}
