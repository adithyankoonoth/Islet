package com.islet.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.islet.app.IsletApp
import com.islet.app.data.TimerEngine
import com.islet.app.util.NotificationHelper

class TimerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_TIMER_DONE) return
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Timer"
        val repo = IsletApp.instance.timerRepository
        val updated = TimerEngine.tickTimer(repo.currentTimer, System.currentTimeMillis())
            .copy(remainingMs = 0L, isRunning = false, isPaused = false, isCompleted = true)
        repo.saveTimer(updated)
        NotificationHelper.showTimerFinishedNotification(context, label)

        val notifyIntent = Intent(context, IsletOverlayService::class.java).apply {
            action = IsletOverlayService.ACTION_REFRESH
        }
        try {
            context.startService(notifyIntent)
        } catch (_: Exception) {
        }
    }

    companion object {
        const val ACTION_TIMER_DONE = "com.islet.app.ACTION_TIMER_DONE"
        const val EXTRA_LABEL = "extra_timer_label"
    }
}
