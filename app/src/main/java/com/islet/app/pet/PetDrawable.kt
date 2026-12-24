package com.islet.app.pet

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.islet.app.data.PetMood
import com.islet.app.data.PetType
import com.islet.app.data.ThemeMode
import kotlin.math.PI
import kotlin.math.sin

class PetDrawable(
    var petType: PetType = PetType.CAT,
    var themeMode: ThemeMode = ThemeMode.NORMAL,
    var mood: PetMood = PetMood.IDLE
) : Drawable() {

    var phase: Float = 0f
        set(value) {
            field = value
            invalidateSelf()
        }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val rect = RectF()
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return

        val size = minOf(b.width(), b.height()).toFloat()
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val unit = size / 100f

        val wave = sin(phase * 2f * PI).toFloat()
        val bounceY = when (mood) {
            PetMood.TAPPED -> -6f * unit * kotlin.math.abs(wave)
            PetMood.HAPPY -> -4.5f * unit * kotlin.math.abs(wave)
            PetMood.ACTIVITY -> -3f * unit * kotlin.math.abs(wave)
            PetMood.CHARGING -> -2f * unit * wave
            PetMood.SLEEPING -> 1.5f * unit * wave
            PetMood.IDLE -> -2f * unit * wave
        }
        val squashX = when (mood) {
            PetMood.TAPPED -> 1f + 0.08f * wave
            PetMood.HAPPY -> 1f + 0.04f * wave
            else -> 1f - 0.02f * wave
        }
        val squashY = 1f / squashX

        canvas.save()
        canvas.translate(cx, cy + bounceY)
        canvas.scale(squashX, squashY)

        // Subtle soft shadow underneath
        fill.color = Color.argb(38, 0, 0, 0)
        rect.set(-28f * unit, 32f * unit, 28f * unit, 41f * unit)
        canvas.drawOval(rect, fill)

        val mono = themeMode == ThemeMode.MINIMAL
        when (petType) {
            PetType.CAT -> drawCat(canvas, unit, mono, wave)
            PetType.CAPYBARA -> drawCapybara(canvas, unit, mono, wave)
            PetType.PENGUIN -> drawPenguin(canvas, unit, mono, wave)
            PetType.FOX -> drawFox(canvas, unit, mono, wave)
        }

        drawMoodOverlay(canvas, unit, mono, wave)
        canvas.restore()
    }

    private fun drawCat(canvas: Canvas, u: Float, mono: Boolean, wave: Float) {
        val fur = if (mono) Color.rgb(42, 42, 42) else Color.rgb(245, 166, 102)
        val innerEar = if (mono) Color.rgb(185, 185, 185) else Color.rgb(255, 200, 205)
        val belly = if (mono) Color.rgb(235, 235, 235) else Color.rgb(255, 240, 224)
        val eyeColor = if (mono) Color.WHITE else Color.rgb(34, 30, 36)

        // Tail
        stroke.color = fur
        stroke.strokeWidth = 8f * u
        path.reset()
        path.moveTo(22f * u, 22f * u)
        path.quadTo(40f * u, (14f + 8f * wave) * u, 36f * u, (-2f + 5f * wave) * u)
        canvas.drawPath(path, stroke)

        // Body
        fill.color = fur
        rect.set(-24f * u, -2f * u, 24f * u, 34f * u)
        canvas.drawRoundRect(rect, 18f * u, 18f * u, fill)
        fill.color = belly
        rect.set(-14f * u, 10f * u, 14f * u, 32f * u)
        canvas.drawOval(rect, fill)

        // Ears
        fill.color = fur
        drawTri(canvas, -22f * u, -14f * u, -26f * u, -38f * u, -6f * u, -26f * u)
        drawTri(canvas, 22f * u, -14f * u, 26f * u, -38f * u, 6f * u, -26f * u)
        fill.color = innerEar
        drawTri(canvas, -19f * u, -18f * u, -22f * u, -32f * u, -10f * u, -24f * u)
        drawTri(canvas, 19f * u, -18f * u, 22f * u, -32f * u, 10f * u, -24f * u)

        // Head
        fill.color = fur
        rect.set(-26f * u, -30f * u, 26f * u, 10f * u)
        canvas.drawRoundRect(rect, 22f * u, 20f * u, fill)

        // Eyes
        drawEyes(canvas, u, -10f * u, 10f * u, -10f * u, eyeColor)

        // Nose & mouth
        fill.color = innerEar
        canvas.drawCircle(0f, -2f * u, 2.8f * u, fill)
        stroke.color = eyeColor
        stroke.strokeWidth = 2f * u
        canvas.drawLine(0f, 1f * u, -4f * u, 4f * u, stroke)
        canvas.drawLine(0f, 1f * u, 4f * u, 4f * u, stroke)
    }

    private fun drawCapybara(canvas: Canvas, u: Float, mono: Boolean, wave: Float) {
        val fur = if (mono) Color.rgb(66, 66, 66) else Color.rgb(174, 128, 86)
        val snout = if (mono) Color.rgb(120, 120, 120) else Color.rgb(138, 96, 64)
        val dark = if (mono) Color.rgb(22, 22, 22) else Color.rgb(44, 34, 28)

        // Ears
        fill.color = snout
        canvas.drawCircle(-19f * u, -24f * u, 6.5f * u, fill)
        canvas.drawCircle(19f * u, -24f * u, 6.5f * u, fill)

        // Round cozy body
        fill.color = fur
        rect.set(-28f * u, -2f * u, 28f * u, 34f * u)
        canvas.drawRoundRect(rect, 22f * u, 20f * u, fill)

        // Head
        rect.set(-25f * u, -26f * u, 25f * u, 12f * u)
        canvas.drawRoundRect(rect, 18f * u, 18f * u, fill)

        // Snout
        fill.color = snout
        rect.set(-14f * u, -8f * u, 14f * u, 8f * u)
        canvas.drawRoundRect(rect, 8f * u, 8f * u, fill)

        // Eyes (always calm/sleepy vibe)
        drawEyes(canvas, u, -12f * u, 12f * u, -13f * u, dark, forceCalm = mood == PetMood.IDLE)

        // Nose nostrils
        fill.color = dark
        canvas.drawCircle(-5f * u, -2f * u, 2f * u, fill)
        canvas.drawCircle(5f * u, -2f * u, 2f * u, fill)

        // Cute tiny orange on head when Normal theme & happy/charging
        if (!mono && (mood == PetMood.HAPPY || mood == PetMood.CHARGING || mood == PetMood.IDLE)) {
            fill.color = Color.rgb(255, 148, 36)
            canvas.drawCircle(0f, (-30f + 1.2f * wave) * u, 5.5f * u, fill)
            fill.color = Color.rgb(74, 168, 76)
            canvas.drawCircle(3f * u, (-36f + 1.2f * wave) * u, 2.2f * u, fill)
        }
    }

    private fun drawPenguin(canvas: Canvas, u: Float, mono: Boolean, wave: Float) {
        val body = if (mono) Color.rgb(24, 24, 24) else Color.rgb(42, 54, 78)
        val belly = Color.WHITE
        val beak = if (mono) Color.rgb(180, 180, 180) else Color.rgb(250, 182, 56)
        val eyeColor = if (mono) Color.rgb(24, 24, 24) else Color.rgb(26, 30, 42)

        // Feet
        fill.color = beak
        rect.set(-18f * u, 28f * u, -4f * u, 36f * u)
        canvas.drawRoundRect(rect, 5f * u, 5f * u, fill)
        rect.set(4f * u, 28f * u, 18f * u, 36f * u)
        canvas.drawRoundRect(rect, 5f * u, 5f * u, fill)

        // Wings
        fill.color = body
        canvas.save()
        canvas.rotate(-14f + 10f * wave, -22f * u, 2f * u)
        rect.set(-34f * u, -2f * u, -20f * u, 22f * u)
        canvas.drawOval(rect, fill)
        canvas.restore()

        canvas.save()
        canvas.rotate(14f - 10f * wave, 22f * u, 2f * u)
        rect.set(20f * u, -2f * u, 34f * u, 22f * u)
        canvas.drawOval(rect, fill)
        canvas.restore()

        // Main oval body
        rect.set(-25f * u, -28f * u, 25f * u, 32f * u)
        canvas.drawRoundRect(rect, 25f * u, 26f * u, fill)

        // Belly + face patch
        fill.color = belly
        rect.set(-18f * u, -14f * u, 18f * u, 27f * u)
        canvas.drawOval(rect, fill)

        // Eyes
        drawEyes(canvas, u, -9f * u, 9f * u, -9f * u, eyeColor)

        // Beak
        fill.color = beak
        drawTri(canvas, -6f * u, -2f * u, 6f * u, -2f * u, 0f, 6f * u)
    }

    private fun drawFox(canvas: Canvas, u: Float, mono: Boolean, wave: Float) {
        val fur = if (mono) Color.rgb(52, 52, 52) else Color.rgb(236, 114, 52)
        val tip = Color.WHITE
        val dark = if (mono) Color.rgb(16, 16, 16) else Color.rgb(38, 28, 28)

        // Fluffy tail
        fill.color = fur
        canvas.save()
        canvas.rotate(10f * wave, 20f * u, 20f * u)
        rect.set(14f * u, 6f * u, 38f * u, 30f * u)
        canvas.drawOval(rect, fill)
        fill.color = tip
        canvas.drawCircle(34f * u, 12f * u, 6f * u, fill)
        canvas.restore()

        // Body
        fill.color = fur
        rect.set(-22f * u, 0f, 22f * u, 34f * u)
        canvas.drawRoundRect(rect, 18f * u, 18f * u, fill)
        fill.color = tip
        rect.set(-11f * u, 10f * u, 11f * u, 32f * u)
        canvas.drawOval(rect, fill)

        // Ears
        fill.color = fur
        drawTri(canvas, -23f * u, -14f * u, -29f * u, -40f * u, -6f * u, -25f * u)
        drawTri(canvas, 23f * u, -14f * u, 29f * u, -40f * u, 6f * u, -25f * u)
        fill.color = dark
        drawTri(canvas, -22f * u, -22f * u, -27f * u, -36f * u, -14f * u, -26f * u)
        drawTri(canvas, 22f * u, -22f * u, 27f * u, -36f * u, 14f * u, -26f * u)

        // Head + white cheeks
        fill.color = fur
        rect.set(-27f * u, -29f * u, 27f * u, 9f * u)
        canvas.drawRoundRect(rect, 22f * u, 20f * u, fill)
        fill.color = tip
        rect.set(-24f * u, -8f * u, 24f * u, 9f * u)
        canvas.drawRoundRect(rect, 12f * u, 10f * u, fill)

        // Eyes & nose
        drawEyes(canvas, u, -10f * u, 10f * u, -10f * u, dark)
        fill.color = dark
        canvas.drawCircle(0f, -1f * u, 3.2f * u, fill)
    }

    private fun drawEyes(
        canvas: Canvas,
        u: Float,
        leftX: Float,
        rightX: Float,
        y: Float,
        color: Int,
        forceCalm: Boolean = false
    ) {
        fill.color = color
        stroke.color = color
        stroke.strokeWidth = 2.6f * u
        when {
            mood == PetMood.SLEEPING || forceCalm -> {
                canvas.drawLine(leftX - 4f * u, y, leftX + 4f * u, y, stroke)
                canvas.drawLine(rightX - 4f * u, y, rightX + 4f * u, y, stroke)
            }
            mood == PetMood.HAPPY || mood == PetMood.TAPPED -> {
                rect.set(leftX - 4.5f * u, y - 3f * u, leftX + 4.5f * u, y + 4f * u)
                canvas.drawArc(rect, 190f, 160f, false, stroke)
                rect.set(rightX - 4.5f * u, y - 3f * u, rightX + 4.5f * u, y + 4f * u)
                canvas.drawArc(rect, 190f, 160f, false, stroke)
            }
            else -> {
                canvas.drawCircle(leftX, y, 3.6f * u, fill)
                canvas.drawCircle(rightX, y, 3.6f * u, fill)
            }
        }
    }

    private fun drawMoodOverlay(canvas: Canvas, u: Float, mono: Boolean, wave: Float) {
        val badgeColor = when {
            mono -> Color.rgb(30, 30, 30)
            mood == PetMood.CHARGING -> Color.rgb(34, 197, 94)
            mood == PetMood.HAPPY || mood == PetMood.TAPPED -> Color.rgb(244, 114, 182)
            mood == PetMood.ACTIVITY -> Color.rgb(93, 95, 239)
            else -> Color.rgb(120, 128, 160)
        }
        stroke.color = badgeColor
        stroke.strokeWidth = 2.6f * u
        when (mood) {
            PetMood.SLEEPING -> {
                fill.color = badgeColor
                fill.textSize = 11f * u
                canvas.drawText("z", 22f * u, (-26f - 4f * wave) * u, fill)
                fill.textSize = 8f * u
                canvas.drawText("z", 30f * u, (-34f - 3f * wave) * u, fill)
            }
            PetMood.CHARGING -> {
                fill.color = badgeColor
                path.reset()
                path.moveTo(28f * u, -36f * u)
                path.lineTo(22f * u, -24f * u)
                path.lineTo(27f * u, -24f * u)
                path.lineTo(24f * u, -14f * u)
                path.lineTo(34f * u, -27f * u)
                path.lineTo(28f * u, -27f * u)
                path.close()
                canvas.drawPath(path, fill)
            }
            PetMood.HAPPY, PetMood.TAPPED -> {
                fill.color = badgeColor
                canvas.drawCircle(26f * u, (-30f - 4f * wave) * u, 3.5f * u, fill)
                canvas.drawCircle(-26f * u, (-28f + 3f * wave) * u, 2.8f * u, fill)
            }
            PetMood.ACTIVITY -> {
                fill.color = badgeColor
                canvas.drawCircle(28f * u, (-28f - 4f * wave) * u, 3.2f * u, fill)
                canvas.drawLine(31f * u, (-28f - 4f * wave) * u, 31f * u, (-38f - 4f * wave) * u, stroke)
            }
            PetMood.IDLE -> Unit
        }
    }

    private fun drawTri(
        canvas: Canvas,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float
    ) {
        path.reset()
        path.moveTo(x1, y1)
        path.lineTo(x2, y2)
        path.lineTo(x3, y3)
        path.close()
        canvas.drawPath(path, fill)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        stroke.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
        stroke.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
