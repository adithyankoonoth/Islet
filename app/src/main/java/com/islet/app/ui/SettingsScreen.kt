package com.islet.app.ui

import android.app.AlertDialog
import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import com.islet.app.IsletApp
import com.islet.app.service.IsletOverlayService
import com.islet.app.ui.theme.IsletPalette
import com.islet.app.ui.theme.ViewBuilders
import com.islet.app.util.PermissionHelper

object SettingsScreen {

    fun build(
        context: Context,
        palette: IsletPalette,
        onRefresh: () -> Unit
    ): View {
        val repo = IsletApp.instance.settingsRepository
        val s = repo.current

        val scroll = ScrollView(context)
        val page = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20f), dp(context, 20f), dp(context, 20f), dp(context, 24f))
        }

        page.addView(ViewBuilders.text(context, "Settings", 28f, palette.textPrimary, bold = true))
        page.addView(
            ViewBuilders.text(context, "Privacy-first · all processing stays on your phone.", 13.5f, palette.textSecondary)
                .apply { setPadding(0, dp(context, 2f), 0, dp(context, 12f)) }
        )

        // General
        page.addView(ViewBuilders.sectionLabel(context, palette, "General"))
        val generalCard = ViewBuilders.card(context, palette, 16f)
        generalCard.addView(
            ViewBuilders.toggleRow(context, palette, "Start on boot", "Restore island automatically after restart", s.startOnBoot) {
                repo.update { cur -> cur.copy(startOnBoot = it) }
            }
        )
        generalCard.addView(ViewBuilders.divider(context, palette))
        generalCard.addView(
            ViewBuilders.toggleRow(context, palette, "Haptic feedback", "Subtle tap feedback for pet & island", s.hapticsEnabled) {
                repo.update { cur -> cur.copy(hapticsEnabled = it) }
            }
        )
        generalCard.addView(ViewBuilders.divider(context, palette))
        generalCard.addView(
            ViewBuilders.toggleRow(context, palette, "Show on lock screen", "Disabled by default for privacy", s.showOnLockScreen) {
                repo.update { cur -> cur.copy(showOnLockScreen = it) }
            }
        )
        page.addView(generalCard)

        // Privacy & Notifications
        page.addView(ViewBuilders.sectionLabel(context, palette, "Notifications & Privacy"))
        val notifCard = ViewBuilders.card(context, palette, 16f)
        notifCard.addView(
            ViewBuilders.toggleRow(context, palette, "Hide sensitive previews", "Mask message & private notification text", s.hideSensitiveContent) {
                repo.update { cur -> cur.copy(hideSensitiveContent = it) }
            }
        )
        notifCard.addView(ViewBuilders.divider(context, palette))
        notifCard.addView(
            linkRow(
                context, palette,
                "Excluded apps",
                "${s.excludedPackages.size} excluded"
            ) {
                ExcludedAppsDialog.show(context) { onRefresh() }
            }
        )
        page.addView(notifCard)

        // Permissions & Battery
        page.addView(ViewBuilders.sectionLabel(context, palette, "Permissions & System"))
        val sysCard = ViewBuilders.card(context, palette, 16f)
        sysCard.addView(
            linkRow(
                context, palette, "Overlay access",
                if (PermissionHelper.hasOverlayPermission(context)) "Granted" else "Tap to allow"
            ) { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) }
        )
        sysCard.addView(ViewBuilders.divider(context, palette))
        sysCard.addView(
            linkRow(
                context, palette, "Notification listener",
                if (PermissionHelper.hasNotificationListenerPermission(context)) "Granted" else "Tap to allow"
            ) { context.startActivity(PermissionHelper.notificationListenerSettingsIntent()) }
        )
        sysCard.addView(ViewBuilders.divider(context, palette))
        sysCard.addView(
            linkRow(
                context, palette, "Battery optimization",
                if (PermissionHelper.isIgnoringBatteryOptimizations(context)) "Unrestricted" else "Recommended"
            ) {
                try {
                    context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent(context))
                } catch (_: Exception) {
                    context.startActivity(PermissionHelper.appDetailsIntent(context))
                }
            }
        )
        page.addView(sysCard)

        // Reset & About
        page.addView(ViewBuilders.sectionLabel(context, palette, "About Islet"))
        val aboutCard = ViewBuilders.card(context, palette, 16f)
        aboutCard.addView(ViewBuilders.text(context, "Islet v1.0.0", 16f, palette.textPrimary, bold = true))
        aboutCard.addView(
            ViewBuilders.text(
                context,
                "Dynamic Island-style floating companion for Android 10+. No analytics, no ads, no internet permission.",
                13f,
                palette.textSecondary
            ).apply { setPadding(0, dp(context, 4f), 0, dp(context, 12f)) }
        )
        aboutCard.addView(
            ViewBuilders.secondaryButton(context, palette, "Reset to defaults") {
                AlertDialog.Builder(context)
                    .setTitle("Reset Islet settings?")
                    .setMessage("This restores default theme, pet, size, placement, and activity settings.")
                    .setPositiveButton("Reset") { _, _ ->
                        IsletOverlayService.stop(context)
                        repo.resetToDefaults()
                        onRefresh()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )
        page.addView(aboutCard)

        scroll.addView(page)
        return scroll
    }

    private fun linkRow(
        context: Context,
        palette: IsletPalette,
        title: String,
        value: String,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(context, 12f), 0, dp(context, 12f))
            addView(
                ViewBuilders.text(context, title, 14.5f, palette.textPrimary, bold = true),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(ViewBuilders.text(context, "$value  ›", 13f, palette.textSecondary))
            setOnClickListener { onClick() }
        }
    }

    private fun dp(context: Context, value: Float): Int = ViewBuilders.dp(context, value)
}
