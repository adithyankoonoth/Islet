package com.islet.app.ui

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import com.islet.app.IsletApp
import com.islet.app.service.IsletOverlayService
import com.islet.app.service.TimerController
import com.islet.app.ui.theme.IsletTheme
import com.islet.app.ui.theme.ViewBuilders
import com.islet.app.util.FormatUtils

object TimerControlDialog {

    fun show(context: Context, onUpdated: () -> Unit) {
        val app = IsletApp.instance
        val controller = TimerController(context, app.timerRepository)
        val palette = IsletTheme.of(app.settingsRepository.current.themeMode)
        val timer = app.timerRepository.currentTimer
        val stopwatch = app.timerRepository.currentStopwatch

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val p = ViewBuilders.dp(context, 18f)
            setPadding(p, ViewBuilders.dp(context, 8f), p, ViewBuilders.dp(context, 8f))
        }

        container.addView(ViewBuilders.text(context, "Countdown Timer", 15f, palette.textPrimary, bold = true))
        val minutesInput = EditText(context).apply {
            hint = "Custom minutes (e.g. 5)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        container.addView(minutesInput)

        val presets = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, ViewBuilders.dp(context, 8f), 0, ViewBuilders.dp(context, 12f))
        }
        listOf(1, 5, 10, 25).forEachIndexed { idx, mins ->
            presets.addView(
                ViewBuilders.secondaryButton(context, palette, "${mins}m") {
                    controller.startTimer(mins * 60_000L, "$mins min timer")
                    IsletOverlayService.refresh(context)
                    onUpdated()
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx < 3) marginEnd = ViewBuilders.dp(context, 6f)
                }
            )
        }
        container.addView(presets)

        if (timer.isActive) {
            container.addView(
                ViewBuilders.text(
                    context,
                    "Active: ${timer.label} (${FormatUtils.formatDuration(timer.remainingMs)})",
                    13f,
                    palette.textSecondary
                )
            )
        }

        container.addView(ViewBuilders.divider(context, palette))
        container.addView(
            ViewBuilders.text(context, "Stopwatch", 15f, palette.textPrimary, bold = true)
                .apply { setPadding(0, ViewBuilders.dp(context, 12f), 0, ViewBuilders.dp(context, 8f)) }
        )

        val swRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        swRow.addView(
            ViewBuilders.primaryButton(context, palette, if (stopwatch.isRunning) "Pause" else "Start") {
                if (stopwatch.isRunning) controller.pauseStopwatch() else controller.startStopwatch()
                IsletOverlayService.refresh(context)
                onUpdated()
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = ViewBuilders.dp(context, 8f)
            }
        )
        swRow.addView(
            ViewBuilders.secondaryButton(context, palette, "Reset") {
                controller.resetStopwatch()
                IsletOverlayService.refresh(context)
                onUpdated()
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        container.addView(swRow)

        val builder = AlertDialog.Builder(context)
            .setTitle("Live Activities")
            .setView(container)
            .setPositiveButton("Start custom timer") { _, _ ->
                val mins = minutesInput.text?.toString()?.toLongOrNull()
                if (mins != null && mins > 0L) {
                    controller.startTimer(mins * 60_000L, "$mins min timer")
                    IsletOverlayService.refresh(context)
                    onUpdated()
                }
            }
            .setNegativeButton("Close", null)
        if (timer.isActive) {
            builder.setNeutralButton("Cancel timer") { _, _ ->
                controller.cancelTimer()
                IsletOverlayService.refresh(context)
                onUpdated()
            }
        }
        builder.show()
    }
}
