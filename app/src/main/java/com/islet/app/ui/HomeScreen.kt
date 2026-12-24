package com.islet.app.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import com.islet.app.IsletApp
import com.islet.app.data.PetMood
import com.islet.app.pet.PetView
import com.islet.app.service.IsletOverlayService
import com.islet.app.ui.theme.IsletPalette
import com.islet.app.ui.theme.ViewBuilders
import com.islet.app.util.FormatUtils
import com.islet.app.util.PermissionHelper

object HomeScreen {

    fun build(
        context: Context,
        palette: IsletPalette,
        onNavigate: (Int) -> Unit,
        onOpenTimerDialog: () -> Unit,
        onRequestOverlayPermission: () -> Unit,
        onRequestNotificationListener: () -> Unit,
        onRefresh: () -> Unit
    ): View {
        val app = IsletApp.instance
        val settings = app.settingsRepository.current
        val timer = app.timerRepository.currentTimer
        val stopwatch = app.timerRepository.currentStopwatch
        val overlayAllowed = PermissionHelper.hasOverlayPermission(context)
        val notifAllowed = PermissionHelper.hasNotificationListenerPermission(context)
        val postAllowed = PermissionHelper.hasPostNotificationPermission(context)
        val isActive = settings.overlayEnabled && overlayAllowed

        val scroll = ScrollView(context)
        val page = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20f), dp(context, 20f), dp(context, 20f), dp(context, 24f))
        }

        // Header
        page.addView(ViewBuilders.text(context, "Islet", 30f, palette.textPrimary, bold = true))
        page.addView(
            ViewBuilders.text(
                context,
                "Floating island & ${settings.selectedPet.displayName} companion",
                14.5f,
                palette.textSecondary
            ).apply { setPadding(0, dp(context, 2f), 0, dp(context, 18f)) }
        )

        // Hero status card
        val hero = ViewBuilders.card(context, palette, 18f)
        val statusRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statusCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        statusCol.addView(
            ViewBuilders.badge(
                context,
                if (isActive) "● RUNNING" else "○ PAUSED",
                if (isActive) palette.success else palette.textMuted,
                palette.surfaceElevated
            )
        )
        statusCol.addView(
            ViewBuilders.text(
                context,
                if (isActive) "Island is active" else "Island is off",
                20f,
                palette.textPrimary,
                bold = true
            ).apply { setPadding(0, dp(context, 8f), 0, dp(context, 2f)) }
        )
        statusCol.addView(
            ViewBuilders.text(
                context,
                "${settings.themeMode.label} theme · ${settings.selectedPet.displayName}",
                13f,
                palette.textSecondary
            )
        )

        val petPreview = PetView(context).apply {
            configure(
                petType = settings.selectedPet,
                themeMode = settings.themeMode,
                mood = if (isActive) PetMood.HAPPY else PetMood.SLEEPING,
                animationsEnabled = settings.animationsEnabled,
                hapticsEnabled = settings.hapticsEnabled
            )
            onPetTapped = { triggerTapReaction(if (isActive) PetMood.HAPPY else PetMood.IDLE) }
        }
        statusRow.addView(statusCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        statusRow.addView(petPreview, LinearLayout.LayoutParams(dp(context, 72f), dp(context, 72f)))
        hero.addView(statusRow)

        hero.addView(View(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 14f))
        })

        hero.addView(
            ViewBuilders.primaryButton(
                context,
                palette,
                when {
                    !overlayAllowed -> "Allow overlay permission"
                    isActive -> "Turn off floating island"
                    else -> "Enable floating island"
                }
            ) {
                if (!overlayAllowed) {
                    onRequestOverlayPermission()
                } else {
                    val enable = !settings.overlayEnabled
                    app.settingsRepository.update { it.copy(overlayEnabled = enable) }
                    if (enable) IsletOverlayService.start(context) else IsletOverlayService.stop(context)
                    onRefresh()
                }
            }
        )
        page.addView(hero)

        // Quick live tools
        page.addView(ViewBuilders.sectionLabel(context, palette, "Live activities"))
        val toolsRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val timerText = if (timer.isActive) {
            "Timer · ${FormatUtils.formatDuration(timer.remainingMs)}"
        } else {
            "Start Timer"
        }
        val swText = if (stopwatch.isActive) {
            "Stopwatch · Active"
        } else {
            "Stopwatch"
        }
        toolsRow.addView(
            ViewBuilders.secondaryButton(context, palette, timerText) { onOpenTimerDialog() },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(context, 8f)
            }
        )
        toolsRow.addView(
            ViewBuilders.secondaryButton(context, palette, swText) { onOpenTimerDialog() },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        page.addView(toolsRow)

        // Permissions status
        page.addView(ViewBuilders.sectionLabel(context, palette, "Permissions"))
        val permCard = ViewBuilders.card(context, palette, 16f)
        permCard.addView(
            permissionRow(context, palette, "Display over other apps", overlayAllowed, onRequestOverlayPermission)
        )
        permCard.addView(ViewBuilders.divider(context, palette))
        permCard.addView(
            permissionRow(context, palette, "Notification & media access", notifAllowed, onRequestNotificationListener)
        )
        permCard.addView(ViewBuilders.divider(context, palette))
        permCard.addView(
            permissionRow(context, palette, "Notifications (Android 13+)", postAllowed) {
                context.startActivity(PermissionHelper.appDetailsIntent(context))
            }
        )
        page.addView(permCard)

        // Quick customization shortcuts
        page.addView(ViewBuilders.sectionLabel(context, palette, "Quick setup"))
        val quickRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        quickRow.addView(
            ViewBuilders.secondaryButton(context, palette, "Customize") { onNavigate(1) },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(context, 8f)
            }
        )
        quickRow.addView(
            ViewBuilders.secondaryButton(context, palette, "Settings") { onNavigate(2) },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        page.addView(quickRow)

        scroll.addView(page)
        return scroll
    }

    private fun permissionRow(
        context: Context,
        palette: IsletPalette,
        title: String,
        granted: Boolean,
        onTap: () -> Unit
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(context, 10f), 0, dp(context, 10f))
            addView(
                ViewBuilders.text(context, title, 14.5f, palette.textPrimary, bold = false),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(
                ViewBuilders.badge(
                    context,
                    if (granted) "On" else "Enable",
                    if (granted) palette.success else palette.warning,
                    palette.surfaceElevated
                )
            )
            if (!granted) setOnClickListener { onTap() }
        }
    }

    private fun dp(context: Context, value: Float): Int = ViewBuilders.dp(context, value)
}
