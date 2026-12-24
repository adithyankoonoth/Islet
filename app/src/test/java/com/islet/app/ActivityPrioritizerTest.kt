package com.islet.app

import com.islet.app.data.ActivityPrioritizer
import com.islet.app.data.ActivityType
import com.islet.app.data.BatteryInfo
import com.islet.app.data.IslandSettings
import com.islet.app.data.MediaInfo
import com.islet.app.data.NotificationPreview
import com.islet.app.data.StopwatchState
import com.islet.app.data.TimerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityPrioritizerTest {

    @Test
    fun freshNotificationRanksAboveMediaAndTimer() {
        val now = 100_000L
        val settings = IslandSettings()
        val notif = NotificationPreview(
            key = "k1",
            packageName = "com.example.msg",
            appName = "Messages",
            title = "Alex",
            text = "On my way",
            isSensitive = true,
            postedAtEpochMs = now - 2_000L
        )
        val timer = TimerEngine.startTimer(60_000L, "Laundry", now)
        val media = MediaInfo(packageName = "com.music", title = "Song", artist = "Artist", isPlaying = true)

        val ranked = ActivityPrioritizer.buildRankedActivities(
            settings = settings,
            notification = notif,
            timer = timer,
            stopwatch = StopwatchState(),
            media = media,
            battery = null,
            nowEpochMs = now
        )

        assertEquals(ActivityType.NOTIFICATION, ranked.first().type)
        assertEquals("New notification", ranked.first().subtitle) // sensitive masked by default
    }

    @Test
    fun activeTimerRanksAbovePausedMedia() {
        val now = 50_000L
        val timer = TimerEngine.startTimer(120_000L, "Pasta", now)
        val media = MediaInfo(packageName = "com.music", title = "Track", artist = "Band", isPlaying = false)

        val ranked = ActivityPrioritizer.buildRankedActivities(
            settings = IslandSettings(),
            notification = null,
            timer = timer,
            stopwatch = StopwatchState(),
            media = media,
            battery = BatteryInfo(level = 80, isCharging = false),
            nowEpochMs = now
        )

        assertEquals(ActivityType.TIMER, ranked.first().type)
        assertTrue(ranked.any { it.type == ActivityType.MEDIA })
    }

    @Test
    fun userSelectionOverridesDefaultPriorityWhenPresent() {
        val now = 50_000L
        val timer = TimerEngine.startTimer(120_000L, "Timer", now)
        val media = MediaInfo(packageName = "com.music", title = "Track", artist = "Band", isPlaying = true)
        val ranked = ActivityPrioritizer.buildRankedActivities(
            settings = IslandSettings(),
            notification = null,
            timer = timer,
            stopwatch = StopwatchState(),
            media = media,
            battery = null,
            nowEpochMs = now
        )

        val selected = ActivityPrioritizer.selectActiveActivity(ranked, ActivityType.MEDIA)
        assertEquals(ActivityType.MEDIA, selected?.type)
    }

    @Test
    fun disabledActivityTypesAreExcluded() {
        val now = 50_000L
        val settings = IslandSettings(mediaEnabled = false, timerEnabled = false)
        val timer = TimerEngine.startTimer(60_000L, "Hidden", now)
        val media = MediaInfo(packageName = "com.music", title = "Hidden Song", isPlaying = true)

        val ranked = ActivityPrioritizer.buildRankedActivities(
            settings = settings,
            notification = null,
            timer = timer,
            stopwatch = StopwatchState(),
            media = media,
            battery = null,
            nowEpochMs = now
        )

        assertTrue(ranked.isEmpty())
    }
}
