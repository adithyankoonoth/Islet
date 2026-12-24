package com.islet.app.service

import android.app.KeyguardManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.islet.app.IsletApp
import com.islet.app.data.ActivityPrioritizer
import com.islet.app.data.ActivityType
import com.islet.app.data.BatteryInfo
import com.islet.app.data.IslandSettings
import com.islet.app.data.MediaInfo
import com.islet.app.data.NotificationPreview
import com.islet.app.data.PetMood
import com.islet.app.overlay.IslandOverlayView
import com.islet.app.pet.PetView
import com.islet.app.ui.MainActivity
import com.islet.app.ui.theme.ViewBuilders
import com.islet.app.util.NotificationHelper
import com.islet.app.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class IsletOverlayService : Service(), IslandOverlayView.Listener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var windowManager: WindowManager
    private lateinit var batteryMonitor: BatteryMonitor
    private lateinit var mediaMonitor: MediaSessionMonitor
    private lateinit var timerController: TimerController
    private lateinit var keyguardManager: KeyguardManager

    private var islandView: IslandOverlayView? = null
    private var islandParams: WindowManager.LayoutParams? = null
    private var petView: PetView? = null
    private var petParams: WindowManager.LayoutParams? = null

    private var latestMedia: MediaInfo? = null
    private var latestBattery: BatteryInfo? = null
    private var latestNotification: NotificationPreview? = null
    private var isExpanded = false
    private var userSelectedActivity: ActivityType? = null
    private var autoCollapseRunnable: Runnable? = null
    private var tickerActive = false

    private val tickerRunnable = object : Runnable {
        override fun run() {
            val timer = IsletApp.instance.timerRepository.currentTimer
            val stopwatch = IsletApp.instance.timerRepository.currentStopwatch
            if (timer.isRunning || stopwatch.isRunning) {
                renderAll()
                handler.postDelayed(this, if (stopwatch.isRunning) 250L else 1000L)
            } else {
                tickerActive = false
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        timerController = TimerController(this, IsletApp.instance.timerRepository)

        NotificationHelper.createChannels(this)
        startForeground(
            NotificationHelper.NOTIF_OVERLAY_ID,
            NotificationHelper.buildOverlayNotification(this)
        )

        if (!PermissionHelper.hasOverlayPermission(this)) {
            stopSelf()
            return
        }

        setupOverlays()
        setupMonitors()
        observeState()
        renderAll()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!PermissionHelper.hasOverlayPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> {
                IsletApp.instance.timerRepository.reloadFromDisk()
                mediaMonitor.refresh()
                updateWindowPositions(IsletApp.instance.settingsRepository.current)
                renderAll()
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateWindowPositions(IsletApp.instance.settingsRepository.current)
        renderAll()
    }

    override fun onDestroy() {
        stopTicker()
        autoCollapseRunnable?.let { handler.removeCallbacks(it) }
        IsletNotificationListener.onNotificationCallback = null
        IsletNotificationListener.onNotificationRemovedCallback = null
        IsletNotificationListener.onConnectionChanged = null
        if (::batteryMonitor.isInitialized) batteryMonitor.stop()
        if (::mediaMonitor.isInitialized) mediaMonitor.stop()
        removeOverlays()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun setupOverlays() {
        val settings = IsletApp.instance.settingsRepository.current

        val island = IslandOverlayView(this).also { it.listener = this }
        val iParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = ViewBuilders.dp(this@IsletOverlayService, settings.islandHorizontalOffsetDp.toFloat())
            y = ViewBuilders.dp(this@IsletOverlayService, settings.islandTopOffsetDp.toFloat()) + cutoutTopInset()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        islandView = island
        islandParams = iParams
        safeAddView(island, iParams)

        val pet = PetView(this).apply {
            onPetTapped = {
                triggerTapReaction(currentPetMood())
            }
            onPetDragged = { dx, dy ->
                val p = petParams
                if (p != null && petView != null) {
                    p.x += dx
                    p.y = (p.y + dy).coerceAtLeast(0)
                    safeUpdateLayout(this, p)
                }
            }
            onPetDragFinished = {
                petParams?.let { p ->
                    IsletApp.instance.settingsRepository.update {
                        it.copy(petOffsetX = p.x, petOffsetY = p.y)
                    }
                }
            }
        }
        val sizePx = ViewBuilders.dp(this, settings.petSizeDp)
        val pParams = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = settings.petOffsetX
            y = settings.petOffsetY + cutoutTopInset()
        }
        petView = pet
        petParams = pParams
        if (settings.petEnabled) {
            safeAddView(pet, pParams)
        }
    }

    private fun setupMonitors() {
        batteryMonitor = BatteryMonitor(this) { info ->
            latestBattery = info
            renderAll()
        }.also { it.start() }

        mediaMonitor = MediaSessionMonitor(this) { info ->
            latestMedia = info
            renderAll()
        }.also { it.start() }

        IsletNotificationListener.onNotificationCallback = { preview ->
            handler.post {
                latestNotification = preview
                renderAll()
                scheduleAutoCollapse()
            }
        }
        IsletNotificationListener.onNotificationRemovedCallback = { key ->
            handler.post {
                if (latestNotification?.key == key) {
                    latestNotification = null
                    renderAll()
                }
            }
        }
        IsletNotificationListener.onConnectionChanged = {
            handler.post { mediaMonitor.refresh() }
        }
    }

    private fun observeState() {
        val app = IsletApp.instance
        serviceScope.launch {
            app.settingsRepository.settings.collectLatest { settings ->
                updateWindowPositions(settings)
                syncPetVisibility(settings)
                renderAll()
            }
        }
        serviceScope.launch {
            app.timerRepository.timer.collectLatest { timer ->
                if (timer.isRunning) startTickerIfNeeded()
                renderAll()
            }
        }
        serviceScope.launch {
            app.timerRepository.stopwatch.collectLatest { stopwatch ->
                if (stopwatch.isRunning) startTickerIfNeeded()
                renderAll()
            }
        }
    }

    private fun updateWindowPositions(settings: IslandSettings) {
        islandParams?.let { p ->
            p.x = ViewBuilders.dp(this, settings.islandHorizontalOffsetDp.toFloat())
            p.y = ViewBuilders.dp(this, settings.islandTopOffsetDp.toFloat()) + cutoutTopInset()
            islandView?.let { safeUpdateLayout(it, p) }
        }
        petParams?.let { p ->
            val sizePx = ViewBuilders.dp(this, settings.petSizeDp)
            p.width = sizePx
            p.height = sizePx
            p.x = settings.petOffsetX
            p.y = settings.petOffsetY + cutoutTopInset()
            petView?.let { if (it.isAttachedToWindow) safeUpdateLayout(it, p) }
        }
    }

    private fun syncPetVisibility(settings: IslandSettings) {
        val pv = petView ?: return
        val pp = petParams ?: return
        if (settings.petEnabled && !pv.isAttachedToWindow) {
            safeAddView(pv, pp)
        } else if (!settings.petEnabled && pv.isAttachedToWindow) {
            safeRemoveView(pv)
        }
    }

    private fun renderAll() {
        val settings = IsletApp.instance.settingsRepository.current
        val locked = keyguardManager.isKeyguardLocked
        val hideForLock = locked && !settings.showOnLockScreen

        islandView?.visibility = if (hideForLock) android.view.View.GONE else android.view.View.VISIBLE
        petView?.visibility = if (hideForLock || !settings.petEnabled) android.view.View.GONE else android.view.View.VISIBLE
        if (hideForLock) return

        val now = System.currentTimeMillis()
        val timer = IsletApp.instance.timerRepository.currentTimer
        val stopwatch = IsletApp.instance.timerRepository.currentStopwatch
        val activities = ActivityPrioritizer.buildRankedActivities(
            settings = settings,
            notification = latestNotification,
            timer = timer,
            stopwatch = stopwatch,
            media = latestMedia,
            battery = latestBattery,
            nowEpochMs = now
        )
        val active = ActivityPrioritizer.selectActiveActivity(activities, userSelectedActivity)

        islandView?.render(
            IslandOverlayView.RenderState(
                settings = settings,
                activities = activities,
                activeActivity = active,
                media = latestMedia,
                timer = timer,
                stopwatch = stopwatch,
                battery = latestBattery,
                notification = latestNotification,
                isExpanded = isExpanded,
                nowEpochMs = now
            )
        )

        petView?.configure(
            petType = settings.selectedPet,
            themeMode = settings.themeMode,
            mood = currentPetMood(),
            animationsEnabled = settings.animationsEnabled,
            hapticsEnabled = settings.hapticsEnabled
        )
    }

    private fun currentPetMood(): PetMood {
        return when {
            latestBattery?.isCharging == true -> PetMood.CHARGING
            latestNotification != null &&
                (System.currentTimeMillis() - (latestNotification?.postedAtEpochMs ?: 0L)) < 8000L -> PetMood.HAPPY
            latestMedia?.isPlaying == true ||
                IsletApp.instance.timerRepository.currentTimer.isRunning ||
                IsletApp.instance.timerRepository.currentStopwatch.isRunning -> PetMood.ACTIVITY
            latestBattery?.isLow == true -> PetMood.SLEEPING
            else -> PetMood.IDLE
        }
    }

    private fun scheduleAutoCollapse() {
        autoCollapseRunnable?.let { handler.removeCallbacks(it) }
        val seconds = IsletApp.instance.settingsRepository.current.autoCollapseSeconds
        val r = Runnable {
            if (isExpanded) {
                isExpanded = false
                renderAll()
            }
        }
        autoCollapseRunnable = r
        handler.postDelayed(r, seconds * 1000L)
    }

    private fun startTickerIfNeeded() {
        if (tickerActive) return
        tickerActive = true
        handler.post(tickerRunnable)
    }

    private fun stopTicker() {
        tickerActive = false
        handler.removeCallbacks(tickerRunnable)
    }

    private fun cutoutTopInset(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.windowInsets.displayCutout?.safeInsetTop ?: 0
        } else {
            0
        }
    }

    private fun safeAddView(view: android.view.View, params: WindowManager.LayoutParams) {
        try {
            windowManager.addView(view, params)
        } catch (_: Exception) {
        }
    }

    private fun safeUpdateLayout(view: android.view.View, params: WindowManager.LayoutParams) {
        try {
            if (view.isAttachedToWindow) {
                windowManager.updateViewLayout(view, params)
            }
        } catch (_: Exception) {
        }
    }

    private fun safeRemoveView(view: android.view.View) {
        try {
            if (view.isAttachedToWindow) {
                windowManager.removeView(view)
            }
        } catch (_: Exception) {
        }
    }

    private fun removeOverlays() {
        islandView?.let { safeRemoveView(it) }
        petView?.let { safeRemoveView(it) }
        islandView = null
        petView = null
    }

    // IslandOverlayView.Listener
    override fun onToggleExpand() {
        isExpanded = !isExpanded
        if (isExpanded) scheduleAutoCollapse()
        renderAll()
    }

    override fun onSelectActivity(type: ActivityType) {
        userSelectedActivity = type
        scheduleAutoCollapse()
        renderAll()
    }

    override fun onMediaPlayPause() {
        mediaMonitor.togglePlayPause()
        scheduleAutoCollapse()
    }

    override fun onMediaPrev() {
        mediaMonitor.skipPrevious()
        scheduleAutoCollapse()
    }

    override fun onMediaNext() {
        mediaMonitor.skipNext()
        scheduleAutoCollapse()
    }

    override fun onTimerPauseResume() {
        val current = IsletApp.instance.timerRepository.currentTimer
        if (current.isRunning) timerController.pauseTimer() else timerController.resumeTimer()
        scheduleAutoCollapse()
        renderAll()
    }

    override fun onTimerCancel() {
        timerController.cancelTimer()
        userSelectedActivity = null
        isExpanded = false
        renderAll()
    }

    override fun onStopwatchPauseResume() {
        val current = IsletApp.instance.timerRepository.currentStopwatch
        if (current.isRunning) timerController.pauseStopwatch() else timerController.startStopwatch()
        scheduleAutoCollapse()
        renderAll()
    }

    override fun onStopwatchReset() {
        timerController.resetStopwatch()
        userSelectedActivity = null
        renderAll()
    }

    override fun onDismissNotification(key: String) {
        IsletNotificationListener.dismiss(key)
        if (latestNotification?.key == key) latestNotification = null
        isExpanded = false
        renderAll()
    }

    override fun onOpenApp() {
        isExpanded = false
        renderAll()
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    companion object {
        const val ACTION_STOP = "com.islet.app.ACTION_STOP_OVERLAY"
        const val ACTION_REFRESH = "com.islet.app.ACTION_REFRESH_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, IsletOverlayService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, IsletOverlayService::class.java))
        }

        fun refresh(context: Context) {
            try {
                context.startService(
                    Intent(context, IsletOverlayService::class.java).apply { action = ACTION_REFRESH }
                )
            } catch (_: Exception) {
            }
        }
    }
}
