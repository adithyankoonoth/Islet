package com.islet.app.ui.theme

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.islet.app.data.ThemeMode

object ViewBuilders {

    fun dp(context: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        ).toInt()
    }

    fun glassIslandBg(
        palette: IsletPalette,
        radiusPx: Float,
        strokeWidthPx: Int
    ): GradientDrawable {
        return if (palette.mode == ThemeMode.NORMAL) {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.argb(214, 34, 38, 66),
                    Color.argb(186, 18, 20, 36)
                )
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusPx
                setStroke(strokeWidthPx, palette.islandBorder)
            }
        } else {
            roundedBg(
                color = palette.islandBg,
                radiusPx = radiusPx,
                strokeColor = palette.islandBorder,
                strokeWidthPx = strokeWidthPx
            )
        }
    }

    fun roundedBg(
        color: Int,
        radiusPx: Float,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidthPx: Int = 0
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(color)
            if (strokeWidthPx > 0) setStroke(strokeWidthPx, strokeColor)
        }
    }

    fun gradientBg(
        startColor: Int,
        endColor: Int,
        radiusPx: Float
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(startColor, endColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
        }
    }

    fun text(
        context: Context,
        value: String,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(context).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    }

    fun card(context: Context, palette: IsletPalette, paddingDp: Float = 16f): LinearLayout {
        val pad = dp(context, paddingDp)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = roundedBg(
                color = palette.surface,
                radiusPx = dp(context, 20f).toFloat(),
                strokeColor = palette.surfaceBorder,
                strokeWidthPx = dp(context, 1f).coerceAtLeast(1)
            )
        }
    }

    fun sectionLabel(context: Context, palette: IsletPalette, label: String): TextView {
        return text(context, label.uppercase(), 11f, palette.textMuted, bold = true).apply {
            letterSpacing = 0.08f
            setPadding(dp(context, 4f), dp(context, 16f), dp(context, 4f), dp(context, 8f))
        }
    }

    fun primaryButton(
        context: Context,
        palette: IsletPalette,
        label: String,
        onClick: () -> Unit
    ): TextView {
        val radius = dp(context, 16f).toFloat()
        return text(context, label, 15f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(context, 20f), dp(context, 14f), dp(context, 20f), dp(context, 14f))
            background = if (palette.accent != palette.accentGradientEnd) {
                gradientBg(palette.accent, palette.accentGradientEnd, radius)
            } else {
                roundedBg(palette.accent, radius)
            }
            setOnClickListener { onClick() }
        }
    }

    fun secondaryButton(
        context: Context,
        palette: IsletPalette,
        label: String,
        onClick: () -> Unit
    ): TextView {
        return text(context, label, 14f, palette.textPrimary, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(context, 16f), dp(context, 11f), dp(context, 16f), dp(context, 11f))
            background = roundedBg(
                color = palette.surfaceElevated,
                radiusPx = dp(context, 14f).toFloat(),
                strokeColor = palette.surfaceBorder,
                strokeWidthPx = dp(context, 1f).coerceAtLeast(1)
            )
            setOnClickListener { onClick() }
        }
    }

    fun badge(
        context: Context,
        label: String,
        textColor: Int,
        bgColor: Int
    ): TextView {
        return text(context, label, 11f, textColor, bold = true).apply {
            setPadding(dp(context, 10f), dp(context, 4f), dp(context, 10f), dp(context, 4f))
            background = roundedBg(bgColor, dp(context, 99f).toFloat())
        }
    }

    fun toggleRow(
        context: Context,
        palette: IsletPalette,
        title: String,
        subtitle: String,
        checked: Boolean,
        onToggle: (Boolean) -> Unit
    ): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(context, 10f), 0, dp(context, 10f))
        }
        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        textCol.addView(text(context, title, 15f, palette.textPrimary, bold = true))
        if (subtitle.isNotBlank()) {
            textCol.addView(text(context, subtitle, 12.5f, palette.textSecondary))
        }
        val toggle = Switch(context).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }
        row.addView(textCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(toggle)
        row.setOnClickListener { toggle.isChecked = !toggle.isChecked }
        return row
    }

    fun divider(context: Context, palette: IsletPalette): View {
        return View(context).apply {
            setBackgroundColor(palette.surfaceBorder)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 1f).coerceAtLeast(1)
            )
        }
    }
}
