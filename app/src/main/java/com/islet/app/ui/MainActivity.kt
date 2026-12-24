package com.islet.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.islet.app.IsletApp
import com.islet.app.service.IsletOverlayService
import com.islet.app.ui.theme.IsletPalette
import com.islet.app.ui.theme.IsletTheme
import com.islet.app.ui.theme.ViewBuilders
import com.islet.app.util.PermissionHelper

class MainActivity : AppCompatActivity() {

    private var currentTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!IsletApp.instance.settingsRepository.current.onboardingCompleted) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }
        render()
    }

    override fun onResume() {
        super.onResume()
        val settings = IsletApp.instance.settingsRepository.current
        if (settings.overlayEnabled && PermissionHelper.hasOverlayPermission(this)) {
            IsletOverlayService.start(this)
        }
        render()
    }

    private fun render() {
        val settings = IsletApp.instance.settingsRepository.current
        val palette = IsletTheme.of(settings.themeMode)
        window.statusBarColor = palette.background
        window.navigationBarColor = palette.surface
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
        }

        val contentContainer = FrameLayout(this)
        val screenView = when (currentTab) {
            0 -> HomeScreen.build(
                context = this,
                palette = palette,
                onNavigate = { tab ->
                    currentTab = tab
                    render()
                },
                onOpenTimerDialog = { TimerControlDialog.show(this) { render() } },
                onRequestOverlayPermission = { startActivity(PermissionHelper.overlaySettingsIntent(this)) },
                onRequestNotificationListener = { startActivity(PermissionHelper.notificationListenerSettingsIntent()) },
                onRefresh = { render() }
            )
            1 -> CustomizeScreen.build(this, palette) { render() }
            else -> SettingsScreen.build(this, palette) { render() }
        }
        contentContainer.addView(screenView)
        root.addView(
            contentContainer,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        root.addView(buildBottomNav(palette))
        setContentView(root)
    }

    private fun buildBottomNav(palette: IsletPalette): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(palette.surface)
            setPadding(dp(12f), dp(8f), dp(12f), dp(12f))
            elevation = dp(6f).toFloat()
        }
        val items = listOf("Home", "Customize", "Settings")
        items.forEachIndexed { idx, label ->
            val selected = idx == currentTab
            val tabView = ViewBuilders.text(
                this,
                label,
                13.5f,
                if (selected) palette.accent else palette.textMuted,
                bold = selected
            ).apply {
                gravity = Gravity.CENTER
                setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
                if (selected) {
                    background = ViewBuilders.roundedBg(palette.accentSoft, dp(14f).toFloat())
                }
                setOnClickListener {
                    if (currentTab != idx) {
                        currentTab = idx
                        render()
                    }
                }
            }
            bar.addView(
                tabView,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx < items.lastIndex) marginEnd = dp(6f)
                }
            )
        }
        return bar
    }

    private fun dp(value: Float): Int = ViewBuilders.dp(this, value)
}
