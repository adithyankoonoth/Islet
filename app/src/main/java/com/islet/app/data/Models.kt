package com.islet.app.data

import android.graphics.Bitmap
import android.graphics.drawable.Drawable

enum class ThemeMode(val id: String, val label: String) {
    NORMAL("normal", "Normal"),
    MINIMAL("minimal", "Minimal");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class PetType(val id: String, val displayName: String, val personality: String) {
    CAT("cat", "Cat", "Curious & cozy"),
    CAPYBARA("capybara", "Capybara", "Calm & unbothered"),
    PENGUIN("penguin", "Penguin", "Cheerful & bouncy"),
    FOX("fox", "Fox", "Playful & alert"),
    BUNNY("bunny", "Bunny", "Soft & hoppy"),
    PANDA("panda", "Panda", "Sleepy & sweet"),
    FROG("frog", "Frog", "Perky & tiny"),
    SHIBA("shiba", "Shiba", "Loyal & sunny");

    companion object {
        fun fromId(id: String?): PetType = entries.firstOrNull { it.id == id } ?: CAT
    }
}

enum class PetMood {
    IDLE,
    SLEEPING,
    HAPPY,
    TAPPED,
    ACTIVITY,
    CHARGING
}

enum class ActivityType(val priority: Int, val label: String) {
    NOTIFICATION(100, "Notification"),
    TIMER(90, "Timer"),
    MEDIA(75, "Music"),
    STOPWATCH(65, "Stopwatch"),
    BATTERY(50, "Battery"),
    IDLE(0, "Idle")
}

data class IslandSettings(
    val onboardingCompleted: Boolean = false,
    val overlayEnabled: Boolean = false,
    val startOnBoot: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.NORMAL,
    val selectedPet: PetType = PetType.CAT,
    val petEnabled: Boolean = true,
    val petMovementEnabled: Boolean = false,
    val petSizeDp: Float = 26f,
    val petOffsetX: Int = 18,
    val petOffsetY: Int = 46,
    val islandWidthScale: Float = 1.0f,
    val islandTopOffsetDp: Int = 8,
    val islandHorizontalOffsetDp: Int = 0,
    val animationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val mediaEnabled: Boolean = true,
    val timerEnabled: Boolean = true,
    val stopwatchEnabled: Boolean = true,
    val batteryEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val hideSensitiveContent: Boolean = true,
    val showOnLockScreen: Boolean = false,
    val autoCollapseSeconds: Int = 5,
    val excludedPackages: Set<String> = emptySet()
)

data class MediaInfo(
    val packageName: String = "",
    val title: String = "",
    val artist: String = "",
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val sessionTag: String = ""
)

data class TimerState(
    val id: String = "default",
    val label: String = "Timer",
    val totalDurationMs: Long = 0L,
    val remainingMs: Long = 0L,
    val endTimeEpochMs: Long = 0L,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false
) {
    val isActive: Boolean get() = isRunning || isPaused || isCompleted
}

data class StopwatchState(
    val elapsedMs: Long = 0L,
    val startedAtEpochMs: Long = 0L,
    val isRunning: Boolean = false
) {
    val isActive: Boolean get() = isRunning || elapsedMs > 0L
}

data class BatteryInfo(
    val level: Int = 100,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val isLow: Boolean = false,
    val temperatureC: Float = 0f,
    val lastEventEpochMs: Long = 0L
)

data class NotificationPreview(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val isSensitive: Boolean,
    val postedAtEpochMs: Long,
    val appIcon: Drawable? = null
)

data class LiveActivity(
    val type: ActivityType,
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String = "",
    val priority: Int = type.priority,
    val updatedAtEpochMs: Long = 0L
)
