package com.islet.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    val current: IslandSettings get() = _settings.value

    fun update(transform: (IslandSettings) -> IslandSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        save(next)
    }

    fun resetToDefaults() {
        val defaults = IslandSettings(onboardingCompleted = true)
        _settings.value = defaults
        save(defaults)
    }

    fun load(): IslandSettings {
        val excluded = prefs.getStringSet(KEY_EXCLUDED_PACKAGES, emptySet())?.toSet() ?: emptySet()
        return IslandSettings(
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
            overlayEnabled = prefs.getBoolean(KEY_OVERLAY_ENABLED, false),
            startOnBoot = prefs.getBoolean(KEY_START_ON_BOOT, true),
            themeMode = ThemeMode.fromId(prefs.getString(KEY_THEME_MODE, ThemeMode.NORMAL.id)),
            selectedPet = PetType.fromId(prefs.getString(KEY_SELECTED_PET, PetType.CAT.id)),
            petEnabled = prefs.getBoolean(KEY_PET_ENABLED, true),
            petMovementEnabled = prefs.getBoolean(KEY_PET_MOVEMENT_ENABLED, false),
            petSizeDp = prefs.getFloat(KEY_PET_SIZE_DP, 26f).coerceIn(18f, 44f),
            petOffsetX = prefs.getInt(KEY_PET_OFFSET_X, 18),
            petOffsetY = prefs.getInt(KEY_PET_OFFSET_Y, 46),
            islandWidthScale = prefs.getFloat(KEY_ISLAND_WIDTH_SCALE, 1.0f).coerceIn(0.8f, 1.25f),
            islandTopOffsetDp = prefs.getInt(KEY_ISLAND_TOP_OFFSET, 8).coerceIn(0, 64),
            islandHorizontalOffsetDp = prefs.getInt(KEY_ISLAND_HORIZ_OFFSET, 0).coerceIn(-120, 120),
            animationsEnabled = prefs.getBoolean(KEY_ANIMATIONS_ENABLED, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
            mediaEnabled = prefs.getBoolean(KEY_MEDIA_ENABLED, true),
            timerEnabled = prefs.getBoolean(KEY_TIMER_ENABLED, true),
            stopwatchEnabled = prefs.getBoolean(KEY_STOPWATCH_ENABLED, true),
            batteryEnabled = prefs.getBoolean(KEY_BATTERY_ENABLED, true),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true),
            hideSensitiveContent = prefs.getBoolean(KEY_HIDE_SENSITIVE, true),
            showOnLockScreen = prefs.getBoolean(KEY_SHOW_ON_LOCK, false),
            autoCollapseSeconds = prefs.getInt(KEY_AUTO_COLLAPSE_SEC, 5).coerceIn(2, 15),
            excludedPackages = excluded
        )
    }

    private fun save(s: IslandSettings) {
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, s.onboardingCompleted)
            .putBoolean(KEY_OVERLAY_ENABLED, s.overlayEnabled)
            .putBoolean(KEY_START_ON_BOOT, s.startOnBoot)
            .putString(KEY_THEME_MODE, s.themeMode.id)
            .putString(KEY_SELECTED_PET, s.selectedPet.id)
            .putBoolean(KEY_PET_ENABLED, s.petEnabled)
            .putBoolean(KEY_PET_MOVEMENT_ENABLED, s.petMovementEnabled)
            .putFloat(KEY_PET_SIZE_DP, s.petSizeDp)
            .putInt(KEY_PET_OFFSET_X, s.petOffsetX)
            .putInt(KEY_PET_OFFSET_Y, s.petOffsetY)
            .putFloat(KEY_ISLAND_WIDTH_SCALE, s.islandWidthScale)
            .putInt(KEY_ISLAND_TOP_OFFSET, s.islandTopOffsetDp)
            .putInt(KEY_ISLAND_HORIZ_OFFSET, s.islandHorizontalOffsetDp)
            .putBoolean(KEY_ANIMATIONS_ENABLED, s.animationsEnabled)
            .putBoolean(KEY_HAPTICS_ENABLED, s.hapticsEnabled)
            .putBoolean(KEY_MEDIA_ENABLED, s.mediaEnabled)
            .putBoolean(KEY_TIMER_ENABLED, s.timerEnabled)
            .putBoolean(KEY_STOPWATCH_ENABLED, s.stopwatchEnabled)
            .putBoolean(KEY_BATTERY_ENABLED, s.batteryEnabled)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, s.notificationsEnabled)
            .putBoolean(KEY_HIDE_SENSITIVE, s.hideSensitiveContent)
            .putBoolean(KEY_SHOW_ON_LOCK, s.showOnLockScreen)
            .putInt(KEY_AUTO_COLLAPSE_SEC, s.autoCollapseSeconds)
            .putStringSet(KEY_EXCLUDED_PACKAGES, s.excludedPackages)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "islet_settings"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_START_ON_BOOT = "start_on_boot"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SELECTED_PET = "selected_pet"
        private const val KEY_PET_ENABLED = "pet_enabled"
        private const val KEY_PET_MOVEMENT_ENABLED = "pet_movement_enabled"
        private const val KEY_PET_SIZE_DP = "pet_size_dp"
        private const val KEY_PET_OFFSET_X = "pet_offset_x"
        private const val KEY_PET_OFFSET_Y = "pet_offset_y"
        private const val KEY_ISLAND_WIDTH_SCALE = "island_width_scale"
        private const val KEY_ISLAND_TOP_OFFSET = "island_top_offset"
        private const val KEY_ISLAND_HORIZ_OFFSET = "island_horiz_offset"
        private const val KEY_ANIMATIONS_ENABLED = "animations_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_MEDIA_ENABLED = "media_enabled"
        private const val KEY_TIMER_ENABLED = "timer_enabled"
        private const val KEY_STOPWATCH_ENABLED = "stopwatch_enabled"
        private const val KEY_BATTERY_ENABLED = "battery_enabled"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_HIDE_SENSITIVE = "hide_sensitive"
        private const val KEY_SHOW_ON_LOCK = "show_on_lock"
        private const val KEY_AUTO_COLLAPSE_SEC = "auto_collapse_sec"
        private const val KEY_EXCLUDED_PACKAGES = "excluded_packages"
    }
}
