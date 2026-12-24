package com.islet.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.islet.app.IsletApp
import com.islet.app.data.PetMood
import com.islet.app.data.PetType
import com.islet.app.data.ThemeMode
import com.islet.app.pet.PetView
import com.islet.app.ui.theme.IsletTheme
import com.islet.app.ui.theme.ViewBuilders
import com.islet.app.util.PermissionHelper

class OnboardingActivity : AppCompatActivity() {

    private var step = 0
    private val totalSteps = 4

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (step == 3) render()
    }

    private fun render() {
        val settings = IsletApp.instance.settingsRepository.current
        val palette = IsletTheme.of(settings.themeMode)
        window.statusBarColor = palette.background
        window.navigationBarColor = palette.background
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
            setPadding(dp(24f), dp(40f), dp(24f), dp(24f))
        }

        // Progress dots
        val dots = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        repeat(totalSteps) { idx ->
            val dot = View(this).apply {
                background = ViewBuilders.roundedBg(
                    color = if (idx == step) palette.accent else palette.surfaceBorder,
                    radiusPx = dp(99f).toFloat()
                )
            }
            val w = if (idx == step) dp(24f) else dp(8f)
            dots.addView(dot, LinearLayout.LayoutParams(w, dp(8f)).apply { marginEnd = dp(6f) })
        }
        root.addView(dots)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(28f), 0, dp(24f))
        }

        when (step) {
            0 -> buildWelcome(content, palette)
            1 -> buildPetStep(content, palette, settings.selectedPet, settings.themeMode)
            2 -> buildThemeStep(content, palette, settings.themeMode)
            3 -> buildPermissionsStep(content, palette)
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom buttons
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (step > 0) {
            nav.addView(
                ViewBuilders.secondaryButton(this, palette, "Back") {
                    step--
                    render()
                },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginEnd = dp(10f)
                }
            )
        }
        val nextLabel = if (step == totalSteps - 1) "Start using Islet" else "Continue"
        nav.addView(
            ViewBuilders.primaryButton(this, palette, nextLabel) {
                if (step < totalSteps - 1) {
                    step++
                    render()
                } else {
                    finishOnboarding()
                }
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        root.addView(nav)
        setContentView(root)
    }

    private fun buildWelcome(container: LinearLayout, palette: com.islet.app.ui.theme.IsletPalette) {
        container.addView(ViewBuilders.text(this, "Meet Islet", 32f, palette.textPrimary, bold = true))
        container.addView(
            ViewBuilders.text(
                this,
                "A calm, compact floating island built for Android 10 and newer — no root required.",
                15.5f,
                palette.textSecondary
            ).apply { setPadding(0, dp(8f), 0, dp(24f)) }
        )

        val previewCard = ViewBuilders.card(this, palette, paddingDp = 24f).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val pill = ViewBuilders.text(this, "●  Islet  ·  Live Activities", 13.5f, palette.islandText, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(18f), dp(10f), dp(18f), dp(10f))
            background = ViewBuilders.roundedBg(palette.islandBg, dp(99f).toFloat(), palette.islandBorder, dp(1f))
        }
        previewCard.addView(pill)
        container.addView(previewCard)

        val list = listOf(
            "Music controls" to "Track info, album art, play/pause, and skip right from the island.",
            "Timers & stopwatch" to "Wall-clock accurate countdowns that survive app restarts and reboots.",
            "Battery & notifications" to "Instant charging alerts and private local notification previews."
        )
        list.forEach { (title, desc) ->
            val card = ViewBuilders.card(this, palette, 14f)
            card.addView(ViewBuilders.text(this, title, 15f, palette.textPrimary, bold = true))
            card.addView(ViewBuilders.text(this, desc, 13f, palette.textSecondary))
            container.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12f)
            })
        }
    }

    private fun buildPetStep(
        container: LinearLayout,
        palette: com.islet.app.ui.theme.IsletPalette,
        selected: PetType,
        themeMode: ThemeMode
    ) {
        container.addView(ViewBuilders.text(this, "Pick your companion", 28f, palette.textPrimary, bold = true))
        container.addView(
            ViewBuilders.text(
                this,
                "Your tiny pet sits beside the island, reacts to music and charging, and can be dragged anywhere.",
                15f,
                palette.textSecondary
            ).apply { setPadding(0, dp(8f), 0, dp(20f)) }
        )

        val petPreview = PetView(this).apply {
            configure(selected, themeMode, PetMood.HAPPY, animationsEnabled = true, hapticsEnabled = true)
            onPetTapped = { triggerTapReaction(PetMood.HAPPY) }
        }
        val previewBox = ViewBuilders.card(this, palette, 16f).apply { gravity = Gravity.CENTER }
        previewBox.addView(petPreview, LinearLayout.LayoutParams(dp(112f), dp(112f)))
        previewBox.addView(ViewBuilders.text(this, "${selected.displayName} · ${selected.personality}", 14f, palette.textSecondary))
        container.addView(previewBox)

        PetType.entries.forEach { pet ->
            val isSelected = pet == selected
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
                background = ViewBuilders.roundedBg(
                    color = if (isSelected) palette.accentSoft else palette.surface,
                    radiusPx = dp(16f).toFloat(),
                    strokeColor = if (isSelected) palette.accent else palette.surfaceBorder,
                    strokeWidthPx = dp(if (isSelected) 1.5f else 1f).coerceAtLeast(1)
                )
                setOnClickListener {
                    IsletApp.instance.settingsRepository.update { it.copy(selectedPet = pet) }
                    render()
                }
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(ViewBuilders.text(this, pet.displayName, 15f, palette.textPrimary, bold = true))
            col.addView(ViewBuilders.text(this, pet.personality, 12.5f, palette.textSecondary))
            row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (isSelected) {
                row.addView(ViewBuilders.badge(this, "Selected", palette.accent, palette.surface))
            }
            container.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(10f)
            })
        }
    }

    private fun buildThemeStep(
        container: LinearLayout,
        palette: com.islet.app.ui.theme.IsletPalette,
        current: ThemeMode
    ) {
        container.addView(ViewBuilders.text(this, "Choose your style", 28f, palette.textPrimary, bold = true))
        container.addView(
            ViewBuilders.text(
                this,
                "Switch anytime between playful accents and restrained monochrome.",
                15f,
                palette.textSecondary
            ).apply { setPadding(0, dp(8f), 0, dp(20f)) }
        )

        val themes = listOf(
            ThemeMode.NORMAL to "Colorful, expressive pets, soft accent gradients, and vibrant activity dots.",
            ThemeMode.MINIMAL to "Black, white, and gray. Clean borders, monochrome pets, and distraction-free focus."
        )
        themes.forEach { (mode, desc) ->
            val selected = mode == current
            val p = IsletTheme.of(mode)
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18f), dp(18f), dp(18f), dp(18f))
                background = ViewBuilders.roundedBg(
                    color = p.surface,
                    radiusPx = dp(20f).toFloat(),
                    strokeColor = if (selected) p.accent else p.surfaceBorder,
                    strokeWidthPx = dp(if (selected) 2f else 1f).coerceAtLeast(1)
                )
                setOnClickListener {
                    IsletApp.instance.settingsRepository.update { it.copy(themeMode = mode) }
                    render()
                }
            }
            val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            head.addView(ViewBuilders.text(this, mode.label, 18f, p.textPrimary, bold = true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (selected) head.addView(ViewBuilders.badge(this, "Active", p.accent, p.accentSoft))
            card.addView(head)
            card.addView(ViewBuilders.text(this, desc, 13.5f, p.textSecondary).apply { setPadding(0, dp(6f), 0, dp(12f)) })
            card.addView(ViewBuilders.text(this, "●  ${mode.label} Island Preview", 12.5f, p.islandText, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(14f), dp(8f), dp(14f), dp(8f))
                background = ViewBuilders.roundedBg(p.islandBg, dp(99f).toFloat(), p.islandBorder, dp(1f))
            })
            container.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12f)
            })
        }
    }

    private fun buildPermissionsStep(container: LinearLayout, palette: com.islet.app.ui.theme.IsletPalette) {
        container.addView(ViewBuilders.text(this, "Permissions", 28f, palette.textPrimary, bold = true))
        container.addView(
            ViewBuilders.text(
                this,
                "Islet processes everything strictly on your device and has zero internet permission.",
                15f,
                palette.textSecondary
            ).apply { setPadding(0, dp(8f), 0, dp(20f)) }
        )

        addPermissionCard(
            container, palette,
            title = "Display over other apps",
            description = "Needed to render the floating island and virtual pet above other apps.",
            granted = PermissionHelper.hasOverlayPermission(this),
            onAction = { startActivity(PermissionHelper.overlaySettingsIntent(this)) }
        )

        addPermissionCard(
            container, palette,
            title = "Notification access",
            description = "Lets Islet show local notification previews and detect active music sessions.",
            granted = PermissionHelper.hasNotificationListenerPermission(this),
            onAction = { startActivity(PermissionHelper.notificationListenerSettingsIntent()) }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            addPermissionCard(
                container, palette,
                title = "Post notifications",
                description = "Required on Android 13+ for the foreground service and timer completion alerts.",
                granted = PermissionHelper.hasPostNotificationPermission(this),
                onAction = {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
                }
            )
        }
    }

    private fun addPermissionCard(
        container: LinearLayout,
        palette: com.islet.app.ui.theme.IsletPalette,
        title: String,
        description: String,
        granted: Boolean,
        onAction: () -> Unit
    ) {
        val card = ViewBuilders.card(this, palette, 16f)
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(ViewBuilders.text(this, title, 15.5f, palette.textPrimary, bold = true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(
            ViewBuilders.badge(
                this,
                if (granted) "Enabled" else "Required",
                if (granted) palette.success else palette.warning,
                palette.surfaceElevated
            )
        )
        card.addView(top)
        card.addView(ViewBuilders.text(this, description, 13f, palette.textSecondary).apply { setPadding(0, dp(6f), 0, dp(10f)) })
        if (!granted) {
            card.addView(ViewBuilders.secondaryButton(this, palette, "Grant access", onAction))
        }
        container.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12f)
        })
    }

    private fun finishOnboarding() {
        IsletApp.instance.settingsRepository.update { it.copy(onboardingCompleted = true) }
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun dp(value: Float): Int = ViewBuilders.dp(this, value)
}
