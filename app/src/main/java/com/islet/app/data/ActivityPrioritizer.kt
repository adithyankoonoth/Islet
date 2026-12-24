package com.islet.app.data

object ActivityPrioritizer {

    private const val NOTIFICATION_FRESHNESS_MS = 12_000L
    private const val BATTERY_HIGHLIGHT_MS = 10_000L

    fun buildRankedActivities(
        settings: IslandSettings,
        notification: NotificationPreview?,
        timer: TimerState,
        stopwatch: StopwatchState,
        media: MediaInfo?,
        battery: BatteryInfo?,
        nowEpochMs: Long
    ): List<LiveActivity> {
        val list = mutableListOf<LiveActivity>()

        if (settings.notificationsEnabled && notification != null) {
            val age = (nowEpochMs - notification.postedAtEpochMs).coerceAtLeast(0L)
            val isFresh = age <= NOTIFICATION_FRESHNESS_MS
            val priority = if (isFresh) ActivityType.NOTIFICATION.priority else 55
            val displayText = if (settings.hideSensitiveContent && notification.isSensitive) {
                "New notification"
            } else {
                notification.text.ifBlank { notification.appName }
            }
            list.add(
                LiveActivity(
                    type = ActivityType.NOTIFICATION,
                    id = "notif_${notification.key}",
                    title = notification.title.ifBlank { notification.appName },
                    subtitle = displayText,
                    badge = notification.appName,
                    priority = priority,
                    updatedAtEpochMs = notification.postedAtEpochMs
                )
            )
        }

        if (settings.timerEnabled && timer.isActive) {
            val boost = when {
                timer.isCompleted -> 15
                timer.isRunning -> 5
                else -> -5
            }
            list.add(
                LiveActivity(
                    type = ActivityType.TIMER,
                    id = timer.id,
                    title = timer.label,
                    subtitle = when {
                        timer.isCompleted -> "Done"
                        timer.isPaused -> "Paused"
                        else -> "Running"
                    },
                    priority = ActivityType.TIMER.priority + boost,
                    updatedAtEpochMs = if (timer.endTimeEpochMs > 0L) timer.endTimeEpochMs else nowEpochMs
                )
            )
        }

        if (settings.mediaEnabled && media != null && media.title.isNotBlank()) {
            val boost = if (media.isPlaying) 10 else -20
            list.add(
                LiveActivity(
                    type = ActivityType.MEDIA,
                    id = "media_${media.packageName}",
                    title = media.title,
                    subtitle = media.artist.ifBlank { "Playing" },
                    priority = ActivityType.MEDIA.priority + boost,
                    updatedAtEpochMs = nowEpochMs
                )
            )
        }

        if (settings.stopwatchEnabled && stopwatch.isActive) {
            val boost = if (stopwatch.isRunning) 5 else -10
            list.add(
                LiveActivity(
                    type = ActivityType.STOPWATCH,
                    id = "stopwatch",
                    title = "Stopwatch",
                    subtitle = if (stopwatch.isRunning) "Running" else "Paused",
                    priority = ActivityType.STOPWATCH.priority + boost,
                    updatedAtEpochMs = nowEpochMs
                )
            )
        }

        if (settings.batteryEnabled && battery != null) {
            val recentEvent = battery.lastEventEpochMs > 0L && (nowEpochMs - battery.lastEventEpochMs) <= BATTERY_HIGHLIGHT_MS
            val shouldHighlight = battery.isCharging || battery.isLow || battery.isFull || recentEvent
            if (shouldHighlight) {
                val boost = when {
                    recentEvent && (battery.isCharging || battery.isFull) -> 42
                    battery.isLow -> 20
                    battery.isFull -> 10
                    else -> 0
                }
                val label = when {
                    battery.isFull -> "Fully charged"
                    battery.isCharging -> "Charging"
                    battery.isLow -> "Low battery"
                    else -> "Battery"
                }
                list.add(
                    LiveActivity(
                        type = ActivityType.BATTERY,
                        id = "battery",
                        title = "${battery.level}%",
                        subtitle = label,
                        priority = ActivityType.BATTERY.priority + boost,
                        updatedAtEpochMs = battery.lastEventEpochMs
                    )
                )
            }
        }

        return list.sortedWith(
            compareByDescending<LiveActivity> { it.priority }
                .thenByDescending { it.updatedAtEpochMs }
        )
    }

    fun selectActiveActivity(
        activities: List<LiveActivity>,
        userSelectedType: ActivityType?
    ): LiveActivity? {
        if (activities.isEmpty()) return null
        if (userSelectedType != null) {
            val match = activities.firstOrNull { it.type == userSelectedType }
            if (match != null) return match
        }
        return activities.first()
    }
}
