package com.islet.app.ui.theme

import android.graphics.Color
import com.islet.app.data.ThemeMode

data class IsletPalette(
    val mode: ThemeMode,
    val background: Int,
    val surface: Int,
    val surfaceElevated: Int,
    val surfaceBorder: Int,
    val islandBg: Int,
    val islandBorder: Int,
    val islandText: Int,
    val islandSubtext: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val accentSoft: Int,
    val accentGradientEnd: Int,
    val success: Int,
    val warning: Int,
    val danger: Int,
    val isDark: Boolean
)

object IsletTheme {

    val Normal = IsletPalette(
        mode = ThemeMode.NORMAL,
        background = Color.rgb(245, 246, 252),
        surface = Color.argb(232, 255, 255, 255),
        surfaceElevated = Color.argb(220, 236, 239, 255),
        surfaceBorder = Color.argb(120, 255, 255, 255),
        islandBg = Color.argb(198, 22, 24, 42),
        islandBorder = Color.argb(115, 255, 255, 255),
        islandText = Color.WHITE,
        islandSubtext = Color.rgb(206, 212, 236),
        textPrimary = Color.rgb(22, 25, 38),
        textSecondary = Color.rgb(92, 98, 118),
        textMuted = Color.rgb(138, 144, 162),
        accent = Color.rgb(93, 95, 239),
        accentSoft = Color.rgb(234, 235, 255),
        accentGradientEnd = Color.rgb(139, 92, 246),
        success = Color.rgb(22, 163, 74),
        warning = Color.rgb(217, 119, 6),
        danger = Color.rgb(220, 38, 38),
        isDark = false
    )

    val Minimal = IsletPalette(
        mode = ThemeMode.MINIMAL,
        background = Color.rgb(248, 248, 248),
        surface = Color.WHITE,
        surfaceElevated = Color.rgb(240, 240, 240),
        surfaceBorder = Color.rgb(224, 224, 224),
        islandBg = Color.rgb(12, 12, 12),
        islandBorder = Color.argb(90, 255, 255, 255),
        islandText = Color.WHITE,
        islandSubtext = Color.rgb(180, 180, 180),
        textPrimary = Color.rgb(16, 16, 16),
        textSecondary = Color.rgb(88, 88, 88),
        textMuted = Color.rgb(140, 140, 140),
        accent = Color.rgb(24, 24, 24),
        accentSoft = Color.rgb(236, 236, 236),
        accentGradientEnd = Color.rgb(52, 52, 52),
        success = Color.rgb(38, 38, 38),
        warning = Color.rgb(96, 96, 96),
        danger = Color.rgb(64, 64, 64),
        isDark = false
    )

    fun of(mode: ThemeMode): IsletPalette = when (mode) {
        ThemeMode.NORMAL -> Normal
        ThemeMode.MINIMAL -> Minimal
    }
}
