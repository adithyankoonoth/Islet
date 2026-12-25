package com.islet.app.pet

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import com.islet.app.data.PetMood
import com.islet.app.data.PetType
import com.islet.app.data.ThemeMode
import kotlin.math.abs

class PetView(context: Context) : View(context) {

    private val drawable = PetDrawable()
    private var animator: ValueAnimator? = null
    private var animationsEnabled: Boolean = true
    private var hapticsEnabled: Boolean = true
    private var resetMoodRunnable: Runnable? = null

    var onPetTapped: (() -> Unit)? = null
    var onPetDragged: ((dxPx: Int, dyPx: Int) -> Unit)? = null
    var onPetDragFinished: (() -> Unit)? = null

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false

    init {
        isClickable = true
    }

    fun configure(
        petType: PetType,
        themeMode: ThemeMode,
        mood: PetMood,
        animationsEnabled: Boolean,
        hapticsEnabled: Boolean,
        isWalking: Boolean = false
    ) {
        drawable.petType = petType
        drawable.themeMode = themeMode
        drawable.mood = mood
        drawable.isWalking = isWalking
        this.animationsEnabled = animationsEnabled
        this.hapticsEnabled = hapticsEnabled
        if (animationsEnabled && isAttachedToWindow) {
            startAnimationIfNeeded()
        } else {
            stopAnimation()
        }
        invalidate()
    }

    fun setMood(mood: PetMood) {
        drawable.mood = mood
        invalidate()
    }

    fun triggerTapReaction(fallbackMood: PetMood = PetMood.IDLE) {
        if (hapticsEnabled) {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        resetMoodRunnable?.let { removeCallbacks(it) }
        drawable.mood = PetMood.TAPPED
        invalidate()
        val r = Runnable {
            drawable.mood = fallbackMood
            invalidate()
        }
        resetMoodRunnable = r
        postDelayed(r, 1100L)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawable.setBounds(paddingLeft, paddingTop, width - paddingRight, height - paddingBottom)
        drawable.draw(canvas)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animationsEnabled) startAnimationIfNeeded()
    }

    override fun onDetachedFromWindow() {
        stopAnimation()
        resetMoodRunnable?.let { removeCallbacks(it) }
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                isDragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val totalDx = event.rawX - downRawX
                val totalDy = event.rawY - downRawY
                if (!isDragging && (abs(totalDx) > 10f || abs(totalDy) > 10f)) {
                    isDragging = true
                }
                if (isDragging) {
                    val dx = (event.rawX - lastRawX).toInt()
                    val dy = (event.rawY - lastRawY).toInt()
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    onPetDragged?.invoke(dx, dy)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (isDragging) {
                    onPetDragFinished?.invoke()
                } else {
                    onPetTapped?.invoke()
                    performClick()
                }
                isDragging = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }

    private fun startAnimationIfNeeded() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                drawable.phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopAnimation() {
        animator?.cancel()
        animator = null
    }
}
