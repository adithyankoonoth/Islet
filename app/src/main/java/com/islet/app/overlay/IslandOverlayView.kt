package com.islet.app.overlay

import android.animation.LayoutTransition
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.islet.app.data.ActivityType
import com.islet.app.data.BatteryInfo
import com.islet.app.data.IslandSettings
import com.islet.app.data.LiveActivity
import com.islet.app.data.MediaInfo
import com.islet.app.data.NotificationPreview
import com.islet.app.data.PetMood
import com.islet.app.data.StopwatchState
import com.islet.app.data.TimerEngine
import com.islet.app.data.TimerState
import com.islet.app.pet.PetView
import com.islet.app.ui.theme.IsletPalette
import com.islet.app.ui.theme.IsletTheme
import com.islet.app.ui.theme.ViewBuilders
import com.islet.app.util.FormatUtils

class IslandOverlayView(context: Context) : FrameLayout(context) {

    data class RenderState(
        val settings: IslandSettings,
        val activities: List<LiveActivity>,
        val activeActivity: LiveActivity?,
        val media: MediaInfo?,
        val timer: TimerState,
        val stopwatch: StopwatchState,
        val battery: BatteryInfo?,
        val notification: NotificationPreview?,
        val isExpanded: Boolean,
        val nowEpochMs: Long
    )

    interface Listener {
        fun onToggleExpand()
        fun onSelectActivity(type: ActivityType)
        fun onMediaPlayPause()
        fun onMediaPrev()
        fun onMediaNext()
        fun onTimerPauseResume()
        fun onTimerCancel()
        fun onStopwatchPauseResume()
        fun onStopwatchReset()
        fun onDismissNotification(key: String)
        fun onOpenApp()
    }

    var listener: Listener? = null

    private var petMood: PetMood = PetMood.IDLE
    private var walkAnimator: ValueAnimator? = null
    private var walkProgress: Float = 0.5f
    private var walkMovingRight: Boolean = true
    private var activeWalkPet: PetView? = null
    private var activeWalkTrackPx: Int = 0

    private val rootContainer = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }

    init {
        addView(
            rootContainer,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL)
        )
    }

    override fun onDetachedFromWindow() {
        stopWalking()
        super.onDetachedFromWindow()
    }

    fun render(state: RenderState, mood: PetMood = PetMood.IDLE) {
        petMood = mood
        val palette = IsletTheme.of(state.settings.themeMode)
        val animations = state.settings.animationsEnabled
        rootContainer.layoutTransition = if (animations) {
            LayoutTransition().apply {
                setDuration(220L)
                enableTransitionType(LayoutTransition.CHANGING)
            }
        } else {
            null
        }

        activeWalkPet = null
        rootContainer.removeAllViews()
        if (state.isExpanded) {
            stopWalking()
            rootContainer.addView(buildExpandedCard(state, palette))
        } else {
            rootContainer.addView(buildCollapsedPill(state, palette))
        }
    }

    private fun buildCollapsedPill(state: RenderState, palette: IsletPalette): View {
        val scale = state.settings.islandWidthScale.coerceIn(0.8f, 1.25f)
        val pillWidth = dp((168f * scale).coerceIn(132f, 250f))
        val petSizePx = dp(state.settings.petSizeDp.coerceIn(18f, 34f))
        val pillHeight = maxOf(dp(34f), petSizePx + dp(8f))
        val active = state.activeActivity
        val s = state.settings
        val shouldWalk = s.petEnabled && s.petMovementEnabled && s.animationsEnabled

        val pillFrame = FrameLayout(context).apply {
            background = ViewBuilders.glassIslandBg(
                palette = palette,
                radiusPx = dp(99f).toFloat(),
                strokeWidthPx = dp(1f).coerceAtLeast(1)
            )
            elevation = if (palette.mode == com.islet.app.data.ThemeMode.NORMAL) dp(10f).toFloat() else dp(4f).toFloat()
            clipChildren = true
            clipToPadding = true
            clipToOutline = true
            setOnClickListener { listener?.onToggleExpand() }
            layoutParams = LinearLayout.LayoutParams(pillWidth, pillHeight)
        }

        if (active == null && s.petEnabled) {
            // Idle notch mode: tiny pet lives right inside the island pill!
            val horizPad = dp(8f)
            val usableTrack = (pillWidth - horizPad * 2 - petSizePx).coerceAtLeast(0)
            val petView = createInlinePet(s, isWalking = shouldWalk)
            val lp = LayoutParams(petSizePx, petSizePx, Gravity.CENTER_VERTICAL or Gravity.START).apply {
                marginStart = horizPad
            }
            pillFrame.addView(petView, lp)

            if (shouldWalk && usableTrack > 0) {
                activeWalkPet = petView
                activeWalkTrackPx = usableTrack
                applyWalkTransform(petView, usableTrack)
                startWalking()
            } else {
                stopWalking()
                petView.translationX = usableTrack / 2f
                petView.scaleX = 1f
            }
            return pillFrame
        }

        if (active?.type == ActivityType.MEDIA) {
            // Music playing mode in collapsed pill: tiny pet + animated waveform (tap to reveal music info)
            val waveColor = if (palette.mode == com.islet.app.data.ThemeMode.MINIMAL) {
                Color.WHITE
            } else {
                Color.rgb(165, 180, 252)
            }
            val wave = MusicWaveView(context).apply {
                barColor = waveColor
                isPlaying = state.media?.isPlaying == true && s.animationsEnabled
            }
            val waveContainer = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12f), dp(3f), dp(14f), dp(3f))
            }
            if (s.petEnabled) {
                val petView = createInlinePet(s, isWalking = false)
                waveContainer.addView(petView, LinearLayout.LayoutParams(petSizePx, petSizePx))
            }
            waveContainer.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            waveContainer.addView(wave, LinearLayout.LayoutParams(dp(22f), dp(15f)))
            pillFrame.addView(waveContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            return pillFrame
        }

        // Active live activity mode: tiny pet + status dot + label
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10f), dp(3f), dp(12f), dp(3f))
        }

        if (s.petEnabled) {
            val petView = createInlinePet(s, isWalking = shouldWalk)
            row.addView(
                petView,
                LinearLayout.LayoutParams(petSizePx, petSizePx).apply { marginEnd = dp(6f) }
            )
            if (shouldWalk) {
                activeWalkPet = petView
                activeWalkTrackPx = dp(10f)
                applyWalkTransform(petView, activeWalkTrackPx)
                startWalking()
            } else {
                stopWalking()
            }
        } else {
            stopWalking()
            val dotColor = when (active?.type) {
                ActivityType.TIMER -> if (palette.mode == com.islet.app.data.ThemeMode.MINIMAL) Color.WHITE else Color.rgb(251, 146, 60)
                ActivityType.MEDIA -> if (palette.mode == com.islet.app.data.ThemeMode.MINIMAL) Color.WHITE else Color.rgb(129, 140, 248)
                ActivityType.STOPWATCH -> if (palette.mode == com.islet.app.data.ThemeMode.MINIMAL) Color.WHITE else Color.rgb(56, 189, 248)
                ActivityType.BATTERY -> when {
                    palette.mode == com.islet.app.data.ThemeMode.MINIMAL -> Color.WHITE
                    state.battery?.isLow == true -> Color.rgb(248, 113, 113)
                    else -> Color.rgb(74, 222, 128)
                }
                ActivityType.NOTIFICATION -> if (palette.mode == com.islet.app.data.ThemeMode.MINIMAL) Color.WHITE else Color.rgb(244, 114, 182)
                else -> palette.islandSubtext
            }
            val dot = View(context).apply {
                background = ViewBuilders.roundedBg(dotColor, dp(99f).toFloat())
            }
            val dotSize = dp(8f)
            row.addView(dot, LinearLayout.LayoutParams(dotSize, dotSize).apply { marginEnd = dp(8f) })
        }

        val labelText = when (active?.type) {
            ActivityType.TIMER -> {
                val rem = TimerEngine.computeRemainingMs(state.timer, state.nowEpochMs)
                if (state.timer.isCompleted) "Done!" else FormatUtils.formatDuration(rem)
            }
            ActivityType.STOPWATCH -> {
                val elapsed = TimerEngine.computeStopwatchElapsedMs(state.stopwatch, state.nowEpochMs)
                FormatUtils.formatStopwatch(elapsed)
            }
            ActivityType.MEDIA -> state.media?.title ?: "Music"
            ActivityType.BATTERY -> "${state.battery?.level ?: 100}% ${if (state.battery?.isCharging == true) "⚡" else ""}"
            ActivityType.NOTIFICATION -> state.notification?.title ?: "Notification"
            else -> "Islet"
        }

        val title = TextView(context).apply {
            text = labelText
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(palette.islandText)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        row.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        if (state.activities.size > 1) {
            val count = TextView(context).apply {
                text = "+${state.activities.size - 1}"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setTextColor(palette.islandSubtext)
                setPadding(dp(6f), 0, 0, 0)
            }
            row.addView(count)
        }

        pillFrame.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        return pillFrame
    }

    private fun createInlinePet(settings: IslandSettings, isWalking: Boolean): PetView {
        return PetView(context).apply {
            configure(
                petType = settings.selectedPet,
                themeMode = settings.themeMode,
                mood = petMood,
                animationsEnabled = settings.animationsEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                isWalking = isWalking
            )
            onPetTapped = {
                triggerTapReaction(petMood)
                listener?.onToggleExpand()
            }
        }
    }

    private fun startWalking() {
        if (walkAnimator?.isRunning == true) return
        walkAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3800L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()
            var lastValue = 0f
            addUpdateListener { anim ->
                val v = anim.animatedValue as Float
                if (v > lastValue + 0.0001f) {
                    walkMovingRight = true
                } else if (v < lastValue - 0.0001f) {
                    walkMovingRight = false
                }
                lastValue = v
                walkProgress = v
                activeWalkPet?.let { pet ->
                    applyWalkTransform(pet, activeWalkTrackPx)
                }
            }
            start()
        }
    }

    private fun applyWalkTransform(pet: PetView, trackPx: Int) {
        pet.translationX = trackPx * walkProgress
        pet.scaleX = if (walkMovingRight) 1f else -1f
    }

    private fun stopWalking() {
        walkAnimator?.cancel()
        walkAnimator = null
    }

    private fun buildExpandedCard(state: RenderState, palette: IsletPalette): View {
        val cardWidth = dp(312f)
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
            background = ViewBuilders.glassIslandBg(
                palette = palette,
                radiusPx = dp(26f).toFloat(),
                strokeWidthPx = dp(1f).coerceAtLeast(1)
            )
            elevation = if (palette.mode == com.islet.app.data.ThemeMode.NORMAL) dp(12f).toFloat() else dp(6f).toFloat()
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(cardWidth, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // Top header with tiny pet, activity switcher chips & collapse button
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        if (state.settings.petEnabled) {
            val tinySize = dp(24f)
            val headerPet = createInlinePet(state.settings, isWalking = false).apply {
                onPetTapped = { triggerTapReaction(petMood) }
            }
            header.addView(headerPet, LinearLayout.LayoutParams(tinySize, tinySize).apply { marginEnd = dp(8f) })
        }

        val chips = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (state.activities.isEmpty()) {
            chips.addView(
                chip(
                    label = "Islet",
                    selected = true,
                    palette = palette,
                    onClick = { listener?.onOpenApp() }
                )
            )
        } else {
            state.activities.take(3).forEach { act ->
                val isSelected = act.type == state.activeActivity?.type
                chips.addView(
                    chip(
                        label = act.type.label,
                        selected = isSelected,
                        palette = palette,
                        onClick = { listener?.onSelectActivity(act.type) }
                    ),
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(6f) }
                )
            }
        }
        header.addView(chips, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val collapseBtn = TextView(context).apply {
            text = "✕"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(palette.islandSubtext)
            setPadding(dp(8f), dp(4f), dp(4f), dp(4f))
            setOnClickListener { listener?.onToggleExpand() }
        }
        header.addView(collapseBtn)
        card.addView(header)

        val spacer = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10f))
        }
        card.addView(spacer)

        when (state.activeActivity?.type) {
            ActivityType.MEDIA -> card.addView(buildMediaSection(state.media, palette))
            ActivityType.TIMER -> card.addView(buildTimerSection(state.timer, state.nowEpochMs, palette))
            ActivityType.STOPWATCH -> card.addView(buildStopwatchSection(state.stopwatch, state.nowEpochMs, palette))
            ActivityType.BATTERY -> card.addView(buildBatterySection(state.battery, palette))
            ActivityType.NOTIFICATION -> card.addView(buildNotificationSection(state, palette))
            else -> card.addView(buildIdleSection(state, palette))
        }

        return card
    }

    private fun buildMediaSection(media: MediaInfo?, palette: IsletPalette): View {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        if (media?.albumArt != null) {
            val art = ImageView(context).apply {
                setImageBitmap(media.albumArt)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = ViewBuilders.roundedBg(Color.DKGRAY, dp(10f).toFloat())
                clipToOutline = true
            }
            row.addView(art, LinearLayout.LayoutParams(dp(44f), dp(44f)).apply { marginEnd = dp(12f) })
        } else {
            val artPlaceholder = TextView(context).apply {
                text = "♪"
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                setTextColor(palette.islandText)
                background = ViewBuilders.roundedBg(Color.argb(40, 255, 255, 255), dp(10f).toFloat())
            }
            row.addView(artPlaceholder, LinearLayout.LayoutParams(dp(44f), dp(44f)).apply { marginEnd = dp(12f) })
        }

        val info = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        info.addView(TextView(context).apply {
            text = media?.title?.ifBlank { "No track" } ?: "No track"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTextColor(palette.islandText)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        info.addView(TextView(context).apply {
            text = media?.artist?.ifBlank { if (media.isPlaying) "Playing" else "Paused" } ?: "Tap play to resume"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.islandSubtext)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        row.addView(info, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(row)

        val controls = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12f), 0, 0)
        }
        controls.addView(actionButton("‹ Prev", palette) { listener?.onMediaPrev() }, btnParams())
        controls.addView(
            actionButton(if (media?.isPlaying == true) "Pause" else "Play", palette, primary = true) {
                listener?.onMediaPlayPause()
            },
            btnParams(weight = 1.2f)
        )
        controls.addView(actionButton("Next ›", palette) { listener?.onMediaNext() }, btnParams(last = true))
        box.addView(controls)
        return box
    }

    private fun buildTimerSection(timer: TimerState, nowEpochMs: Long, palette: IsletPalette): View {
        val remaining = TimerEngine.computeRemainingMs(timer, nowEpochMs)
        val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        box.addView(TextView(context).apply {
            text = timer.label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.islandSubtext)
        })
        box.addView(TextView(context).apply {
            text = if (timer.isCompleted) "Time's up!" else FormatUtils.formatDuration(remaining)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            setTextColor(palette.islandText)
            setTypeface(typeface, Typeface.BOLD)
        })
        val controls = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10f), 0, 0)
        }
        if (!timer.isCompleted) {
            controls.addView(
                actionButton(if (timer.isRunning) "Pause" else "Resume", palette, primary = true) {
                    listener?.onTimerPauseResume()
                },
                btnParams()
            )
        }
        controls.addView(
            actionButton(if (timer.isCompleted) "Dismiss" else "Cancel", palette) {
                listener?.onTimerCancel()
            },
            btnParams(last = true)
        )
        box.addView(controls)
        return box
    }

    private fun buildStopwatchSection(stopwatch: StopwatchState, nowEpochMs: Long, palette: IsletPalette): View {
        val elapsed = TimerEngine.computeStopwatchElapsedMs(stopwatch, nowEpochMs)
        val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        box.addView(TextView(context).apply {
            text = "Stopwatch"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.islandSubtext)
        })
        box.addView(TextView(context).apply {
            text = FormatUtils.formatStopwatch(elapsed)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            setTextColor(palette.islandText)
            setTypeface(typeface, Typeface.BOLD)
        })
        val controls = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10f), 0, 0)
        }
        controls.addView(
            actionButton(if (stopwatch.isRunning) "Pause" else "Resume", palette, primary = true) {
                listener?.onStopwatchPauseResume()
            },
            btnParams()
        )
        controls.addView(
            actionButton("Reset", palette) { listener?.onStopwatchReset() },
            btnParams(last = true)
        )
        box.addView(controls)
        return box
    }

    private fun buildBatterySection(battery: BatteryInfo?, palette: IsletPalette): View {
        val info = battery ?: BatteryInfo()
        val statusText = when {
            info.isFull -> "Fully charged"
            info.isCharging -> "Charging"
            info.isLow -> "Low battery · consider charging"
            else -> "On battery"
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = "${info.level}%"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
                    setTextColor(palette.islandText)
                    setTypeface(typeface, Typeface.BOLD)
                })
                addView(TextView(context).apply {
                    text = statusText
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    setTextColor(palette.islandSubtext)
                })
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(actionButton("Open", palette) { listener?.onOpenApp() })
        }
    }

    private fun buildNotificationSection(state: RenderState, palette: IsletPalette): View {
        val notif = state.notification ?: return buildIdleSection(state, palette)
        val hideBody = state.settings.hideSensitiveContent && notif.isSensitive
        val body = if (hideBody) "Sensitive content hidden" else notif.text

        val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (notif.appIcon != null) {
            val icon = ImageView(context).apply { setImageDrawable(notif.appIcon) }
            row.addView(icon, LinearLayout.LayoutParams(dp(34f), dp(34f)).apply { marginEnd = dp(10f) })
        }
        val textCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(TextView(context).apply {
            text = notif.appName
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setTextColor(palette.islandSubtext)
        })
        textCol.addView(TextView(context).apply {
            text = notif.title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.islandText)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        if (body.isNotBlank()) {
            textCol.addView(TextView(context).apply {
                text = body
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(palette.islandSubtext)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
        }
        row.addView(textCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(row)

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10f), 0, 0)
        }
        actions.addView(
            actionButton("Dismiss", palette) { listener?.onDismissNotification(notif.key) },
            btnParams(last = true)
        )
        box.addView(actions)
        return box
    }

    private fun buildIdleSection(state: RenderState, palette: IsletPalette): View {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    text = "${state.settings.selectedPet.displayName} is resting"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(palette.islandText)
                    setTypeface(typeface, Typeface.BOLD)
                })
                val batteryNote = state.battery?.let { "Battery ${it.level}%" } ?: "All quiet"
                addView(TextView(context).apply {
                    text = batteryNote
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setTextColor(palette.islandSubtext)
                })
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(actionButton("Open Islet", palette, primary = true) { listener?.onOpenApp() })
        }
    }

    private fun chip(
        label: String,
        selected: Boolean,
        palette: IsletPalette,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(if (selected) palette.islandBg else palette.islandSubtext)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(10f), dp(4f), dp(10f), dp(4f))
            background = ViewBuilders.roundedBg(
                color = if (selected) palette.islandText else Color.argb(38, 255, 255, 255),
                radiusPx = dp(99f).toFloat()
            )
            setOnClickListener { onClick() }
        }
    }

    private fun actionButton(
        label: String,
        palette: IsletPalette,
        primary: Boolean = false,
        onClick: () -> Unit
    ): TextView {
        val bg = if (primary) {
            if (palette.mode == com.islet.app.data.ThemeMode.MINIMAL) Color.WHITE else palette.accent
        } else {
            Color.argb(42, 255, 255, 255)
        }
        val fg = if (primary && palette.mode == com.islet.app.data.ThemeMode.MINIMAL) {
            Color.BLACK
        } else {
            Color.WHITE
        }
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(fg)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(12f), dp(8f), dp(12f), dp(8f))
            background = ViewBuilders.roundedBg(bg, dp(12f).toFloat())
            setOnClickListener { onClick() }
        }
    }

    private fun btnParams(weight: Float = 1f, last: Boolean = false): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight).apply {
            if (!last) marginEnd = dp(8f)
        }
    }

    private fun dp(value: Float): Int = ViewBuilders.dp(context, value)
}
