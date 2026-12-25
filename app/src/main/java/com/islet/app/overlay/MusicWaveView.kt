package com.islet.app.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class MusicWaveView(context: Context) : View(context) {

    var barColor: Int = android.graphics.Color.WHITE
        set(value) {
            field = value
            paint.color = value
            invalidate()
        }

    var isPlaying: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (value && isAttachedToWindow) startAnim() else stopAnim()
                invalidate()
            }
        }

    private var phase: Float = 0f
    private var animator: ValueAnimator? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = barColor
    }
    private val rect = RectF()
    private val phases = floatArrayOf(0f, 0.35f, 0.7f, 0.18f)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val count = phases.size
        val gap = w * 0.12f
        val barW = (w - gap * (count - 1)) / count
        val radius = barW / 2f
        val minH = h * 0.24f

        for (i in 0 until count) {
            val amp = if (isPlaying) {
                val s = abs(sin((phase + phases[i]) * 2.0 * PI)).toFloat()
                minH + (h - minH) * (0.2f + 0.8f * s)
            } else {
                minH + (h * 0.12f) * (if (i % 2 == 0) 1f else 0.35f)
            }
            val left = i * (barW + gap)
            val top = (h - amp) / 2f
            rect.set(left, top, left + barW, top + amp)
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isPlaying) startAnim()
    }

    override fun onDetachedFromWindow() {
        stopAnim()
        super.onDetachedFromWindow()
    }

    private fun startAnim() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1100L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun stopAnim() {
        animator?.cancel()
        animator = null
    }
}
