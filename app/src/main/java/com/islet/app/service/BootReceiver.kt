package com.islet.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.islet.app.IsletApp
import com.islet.app.util.PermissionHelper

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val app = IsletApp.instance
        val timerController = TimerController(context, app.timerRepository)
        timerController.rescheduleIfNeeded()

        val settings = app.settingsRepository.current
        if (settings.startOnBoot && settings.overlayEnabled && PermissionHelper.hasOverlayPermission(context)) {
            IsletOverlayService.start(context)
        }
    }
}
