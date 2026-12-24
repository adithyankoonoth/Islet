# Islet

**Islet** is a lightweight, privacy-first Android application inspired by Apple's Dynamic Island, designed for **Android 10 (API 29) and newer** without requiring root access.

It renders a compact, interactive floating island alongside an animated virtual pet companion (**Cat**, **Capybara**, **Penguin**, or **Fox**).

---

## Features

- **System-wide Floating Island**
  - Collapsed pill state & smooth expanded interactive card.
  - Non-blocking touch passthrough outside the visible overlay.
  - Respects display cutouts (`SHORT_EDGES` / safe top inset) and portrait/landscape orientation.
  - Configurable width scale, top offset, and horizontal offset.
  - Auto-collapse and optional lock-screen visibility (hidden by default for privacy).

- **Live Activities & Prioritization**
  - **Music Controls:** Active media session detection via Android `MediaSessionManager`, displaying track title, artist, album artwork, play/pause, previous, and next controls.
  - **Countdown Timers:** Start, pause, resume, cancel, presets (1m / 5m / 10m / 25m) or custom minutes. Wall-clock persisted so timers stay accurate across app restarts, screen-off, and device reboot (rescheduled via `AlarmManager` + `BootReceiver`).
  - **Stopwatch:** Start, pause, resume, reset, with live updates in the island.
  - **Battery & Charging:** Event-driven `BroadcastReceiver` for charging, fully charged, and low-battery alerts (no continuous polling).
  - **Local Notification Previews:** App icon, app name, title, short text, dismiss action, per-app exclusion picker (using `<queries>` — no `QUERY_ALL_PACKAGES`), and sensitive-content masking.
  - **Multi-Activity Coexistence:** Ranked priority engine (`ActivityPrioritizer`) with activity switcher chips inside the expanded island.

- **Interactive Virtual Pet**
  - Choose from **Cat**, **Capybara**, **Penguin**, or **Fox**.
  - Custom lightweight `Canvas` vector rendering (zero heavy animation libraries).
  - Animations/moods: **Idle**, **Sleeping**, **Happy**, **Tapped**, **Activity**, and **Charging**.
  - Draggable across the screen with persisted position, size, visibility, and pet choice.

- **Two Complete Themes**
  - **Normal:** Playful accents, soft gradients, and colorful expressive pets.
  - **Minimal:** Clean monochrome black, white, and gray with restrained borders and monochrome pets.

- **Full Companion App**
  - **Onboarding:** 4-step walkthrough with live pet & theme preview and transparent permission setup.
  - **Home:** Status overview, overlay toggle, live activity shortcuts, and permission status badges.
  - **Customize:** Live interactive island + pet preview, theme switcher, pet picker, layout sliders, motion & activity toggles.
  - **Settings:** Start on boot, haptics, lock-screen toggle, hide sensitive previews, excluded apps picker, battery optimization guidance, reset to defaults, and About Islet.

---

## Architecture & Tech Stack

- **Language:** Kotlin 2.0.21
- **Min / Target / Compile SDK:** API 29 (Android 10) / API 35 / API 35
- **UI:** Lightweight native Android Views (low RAM, fast startup on older/budget devices)
- **Async & State:** Kotlin Coroutines + `StateFlow`
- **Architecture:**
  - `com.islet.app.data` — Models, `TimerEngine`, `ActivityPrioritizer`, `SettingsRepository`, `TimerRepository`
  - `com.islet.app.pet` — `PetDrawable` (Canvas renderer) & `PetView` (draggable, tappable View)
  - `com.islet.app.overlay` — `IslandOverlayView` (collapsed/expanded pill UI)
  - `com.islet.app.service` — `IsletOverlayService`, `IsletNotificationListener`, `MediaSessionMonitor`, `BatteryMonitor`, `TimerController`, `TimerAlarmReceiver`, `BootReceiver`
  - `com.islet.app.ui` — `MainActivity`, `OnboardingActivity`, `HomeScreen`, `CustomizeScreen`, `SettingsScreen`, `ExcludedAppsDialog`, `TimerControlDialog`, and `theme/`
  - `com.islet.app.util` — `PermissionHelper`, `NotificationHelper`, `FormatUtils`

---

## Privacy & Security

- **Zero `INTERNET` permission** — Islet cannot send any data off your device.
- Notification content and media metadata are processed strictly locally in memory.
- Sensitive notification previews (messages, emails, private/secret visibility) are masked by default.
- Overlay is hidden on the lock screen unless explicitly enabled by the user.
- No analytics, tracking, or ads.

---

## Permissions Explained

| Permission | Purpose |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | Renders the floating island and virtual pet over other apps. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Enables local notification previews and active media session detection. |
| `POST_NOTIFICATIONS` (Android 13+) | Required for the persistent foreground service notification and timer completion alerts. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the user-enabled overlay reliable on Android 14+. |
| `RECEIVE_BOOT_COMPLETED` | Restores the overlay and reschedules active timers after reboot if enabled. |
| `VIBRATE` | Subtle haptic feedback when tapping the pet or island. |

---

## Build & Test

Requires **JDK 17** and **Android SDK (API 35)** with **Gradle 8.11.1+**:

```bash
gradle testDebugUnitTest
gradle assembleDebug
gradle assembleRelease
```

### Continuous Integration

GitHub Actions (`.github/workflows/android.yml`) automatically runs unit tests, builds both Debug and Release APKs, and uploads them as workflow artifacts on every push to `main`.

---

## Known Android Limitations

- Some OEM skins (MIUI/HyperOS, ColorOS, OneUI, FuntouchOS) aggressively kill background services. Use **Settings → Battery optimization** to set Islet to Unrestricted.
- On Android 10+, the system status bar and some secure/protected screens (e.g., banking apps, permission dialogs) may hide overlays by OS design.
- Display over other apps and Notification Access must be granted manually in Android system settings.
