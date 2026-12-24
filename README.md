# Islet

Islet is an Android app foundation for a compact, customizable floating island. The project targets Android 10 (API 29) and uses native Android UI.

## Current build

The initial app shell includes a polished landing screen and a shortcut to Android's overlay permission settings. Floating overlay rendering, media controls, timers, notifications, battery details, pet interactions, onboarding, and customization are not implemented yet.

## Build

Install JDK 17 and Android SDK (API 35), then run `gradle assembleDebug` from the repository root. This environment did not have Java, Gradle, or adb available, so a build has not been verified.

## Permissions

The manifest declares `SYSTEM_ALERT_WINDOW`. Android requires the user to grant this special access in system settings. The app currently only links to that settings page.

## Privacy

The current app makes no network requests and does not read notifications.
