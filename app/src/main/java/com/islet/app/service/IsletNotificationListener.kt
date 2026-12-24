package com.islet.app.service

import android.app.Notification
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.islet.app.IsletApp
import com.islet.app.data.NotificationPreview

class IsletNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        onConnectionChanged?.invoke(true)
    }

    override fun onListenerDisconnected() {
        onConnectionChanged?.invoke(false)
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        if (sbn.packageName == packageName) return
        if (sbn.isOngoing) return

        val settings = IsletApp.instance.settingsRepository.current
        if (!settings.notificationsEnabled) return
        if (settings.excludedPackages.contains(sbn.packageName)) return

        val notif = sbn.notification ?: return
        val category = notif.category
        if (category == Notification.CATEGORY_TRANSPORT || category == Notification.CATEGORY_SERVICE) {
            return
        }

        val extras = notif.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val appName = resolveAppName(sbn.packageName)
        val appIcon = try {
            packageManager.getApplicationIcon(sbn.packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

        val isSensitive = notif.visibility == Notification.VISIBILITY_PRIVATE ||
            notif.visibility == Notification.VISIBILITY_SECRET ||
            category == Notification.CATEGORY_MESSAGE ||
            category == Notification.CATEGORY_EMAIL

        val preview = NotificationPreview(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = title,
            text = text,
            isSensitive = isSensitive,
            postedAtEpochMs = System.currentTimeMillis(),
            appIcon = appIcon
        )
        onNotificationCallback?.invoke(preview)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return
        onNotificationRemovedCallback?.invoke(sbn.key)
    }

    private fun resolveAppName(pkg: String): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg.substringAfterLast('.')
        }
    }

    fun dismissNotification(key: String) {
        try {
            cancelNotification(key)
        } catch (_: Exception) {
        }
    }

    companion object {
        @Volatile
        var instance: IsletNotificationListener? = null
            private set

        @Volatile
        var onNotificationCallback: ((NotificationPreview) -> Unit)? = null

        @Volatile
        var onNotificationRemovedCallback: ((String) -> Unit)? = null

        @Volatile
        var onConnectionChanged: ((Boolean) -> Unit)? = null

        fun dismiss(key: String) {
            instance?.dismissNotification(key)
        }
    }
}
