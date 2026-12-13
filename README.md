# Dontscrol (Android MVP, v0.1)

Kotlin + Jetpack Compose + Room + DataStore. Local-only, no backend, no accounts.

## Run
1. Android Studio (Koala or newer) → Open this folder → let Gradle sync (it generates the wrapper).
2. Run on a device or emulator (API 26+).
3. Grant Usage Access and Display over other apps in the onboarding screen.
4. Set a low limit (e.g. 5) and open Instagram/TikTok/YouTube to test the block screen.

## How it works
- `MonitorService` polls `UsageStatsManager` events every 2s and adds elapsed time for monitored apps.
- Estimated videos = time in app / avg seconds per video. This is an estimate and includes non-video browsing.
- At 50/80/100% it notifies; at 100% it launches `BlockActivity` (needs the overlay permission to start from background).

## Not yet built (see roadmap)
Accessibility swipe counting, per-app limits, override friction, insights charts, export, schedules, PIN mode.
