# Willow Period Tracker

Willow is a simple, private period and cycle tracker for Android. Log your period, flow, symptoms and mood. Willow predicts your next period, fertile window and ovulation from the dates you log.

Willow has no account, no ads and no tracking. Your logs stay on your phone in a local database. The only thing that uses the internet is the update check and update download from GitHub Releases (see [In-app updates](#in-app-updates)). Every other feature works offline.

## Features

- **Today** – cycle-phase hero ring, next-period countdown, fertile window, daily log prompt, daily tip, cycle summary, and a log-rod map of your cycle.
- **Calendar** – a full month view with period, fertile-window, ovulation and predicted-period markers. Tap any day, including past days, to log or change it.
- **Quick log** – when you open a day, the log opens as a quick view: the date, a "period day" switch with flow choices, and Save. Tap **Add more details** to open the detailed view. Whatever you picked in the quick view is kept when you switch.
- **Detailed log** – symptoms, moods, discharge, sex, water, temperature, weight, ovulation test and a note.
- **Log a past period** – on Today and Cycles, **Log past period** opens a date picker that reaches back a year or more. Pick the first day and Willow marks it and the following days as period days.
- **Automatic period days** – when you log a period start, that day and the following days up to your period length are marked as period days. Every auto-filled day can still be edited, shortened, extended or deleted. If you remove the start day, Willow asks whether to remove the whole period or only that day.
- **Delete a period** – delete a logged period from Cycles history (**Delete** on a cycle row) or from a logged day (**Delete this period**). You confirm first, the period days are removed, and predictions update straight away.
- **Learned cycle and period lengths** – once you have 2 complete logged cycles, Willow averages your cycle and period length from your last 6 periods and uses them for predictions. Gaps that look like missed logs are ignored. Today and Cycles show "Using your history: X day cycle, Y day period" with a button to go back to your settings. Without enough history, your settings are used as before. You can turn learning off with **Learn from my history** in Settings.
- **Cycles** – average cycle, average period, variation, a regularity summary, a bar chart of recent cycle lengths and your full cycle history built from your logs.
- **Reminders** – local daily log reminders and period-coming-soon reminders.
- **Health Connect** (optional, off by default) – share period flow and period days, spotting, discharge, ovulation tests, sex, temperature, weight and water with Health Connect on your phone, and bring in records that are already there. You see a plain-language list of what is shared and why before Android asks for permission.
- **Your data** – share a plain-text summary, export logs and cycles as CSV, save a JSON backup, restore a backup, or erase everything.

## In-app updates

Willow is not on the Play Store. New builds are published on GitHub Releases under the `android-latest` tag:

- Release page: <https://github.com/dirtymangotini-byte/willow-period-tracker/releases/tag/android-latest>
- Direct APK: <https://github.com/dirtymangotini-byte/willow-period-tracker/releases/download/android-latest/willow-period-tracker-debug.apk>

**Settings → App updates** shows the version (from the build's `BuildConfig`) and a **Check for updates** button. The check asks the GitHub Releases API for the latest release, compares versions, and shows either "You are up to date" or the version and release notes with an **Update** button. **Update** downloads the APK to the app's cache, checks that the file opens as an APK, and then starts the Android package installer. Android asks you to allow installs from Willow the first time; Willow explains why in plain words before it opens that setting. Willow never installs anything silently and never installs without you tapping the button.

Willow also checks once at app start, at most once a day. The check does not block the app. If a newer version exists, Today shows an update banner. It does not appear again for that version after you tap **Not now**. No network, a GitHub rate limit or a failed download each show a short message and never crash the app.

### Permissions

- `INTERNET` – used only to check GitHub Releases for a new version and to download the update APK. Nothing else in Willow sends data over the internet.
- `REQUEST_INSTALL_PACKAGES` – lets Willow hand a downloaded update to Android's package installer. Android still asks for your permission and shows its own install screen.

### Signing

Debug builds are signed with a fixed debug keystore (`app/willow-debug.keystore`) so that each new APK from the workflow can install over the previous one. Builds installed before this keystore was added may need one uninstall and reinstall before in-app updates work.

The update version is the app's `versionName` (for example 1.1.0) plus the GitHub Actions run number, which is embedded as `BUILD_NUMBER`. The workflow puts the same values at the top of the release notes so the app can tell which build is newer. A local build has `BUILD_NUMBER` 0.

## Build and test

Requirements: JDK 17 and the Android SDK (compileSdk 36, build-tools 35).

```bash
./gradlew testDebugUnitTest       # unit tests
./gradlew assembleDebug           # debug APK in app/build/outputs/apk/debug/
```

Unit tests cover cycle prediction, cycle history, insights, learning from history (averaging, outliers and short history), date helpers, period auto-fill and run detection, update version checks, backup and restore, reminders, CSV export, Health Connect mapping, and Compose screenshot rendering. Current count: 106 tests.

The GitHub Actions workflow (`.github/workflows/android.yml`) runs the unit tests, renders the screenshot images, builds the debug APK, publishes the APK, screenshots and release notes to the `android-latest` release, and uploads the APK as a workflow artifact.

## Project structure

- `app/src/main/java/com/mangotini/willow/domain/` – plain Kotlin models (`Models.kt`), date helpers (`DateMath.kt`), cycle prediction and cycle history (`CyclePredictor.kt`), tips (`Tips.kt`), CSV export (`CsvExport.kt`).
- `app/src/main/java/com/mangotini/willow/data/` – Room database and DAOs (`WillowDatabase.kt`), DataStore preferences for profile, reminders and update preferences (`ProfileRepository.kt`), backup format (`BackupCodec.kt`).
- `app/src/main/java/com/mangotini/willow/updates/` – GitHub Release parsing and version comparison, APK download and installer hand-off (`UpdateCheck.kt`, `UpdateManager.kt`).
- `app/src/main/java/com/mangotini/willow/health/` – Health Connect availability, permissions and mapping (`HealthConnectManager.kt`).
- `app/src/main/java/com/mangotini/willow/reminders/` – alarm scheduling and notification receiver (`ReminderScheduler.kt`, `ReminderReceiver.kt`, `BootReceiver.kt`).
- `app/src/main/java/com/mangotini/willow/MainViewModel.kt` – one view model that combines repository flows, prediction, update state and actions.
- `app/src/main/java/com/mangotini/willow/ui/` – Compose screens: Today, Calendar, Cycles, Log, Settings, Onboarding, plus shared components and theme.
- `app/src/test/` – unit tests and screenshot rendering tests.

## Notes

- Predictions are estimates based on the dates you log. Willow is not medical advice and must not be used as contraception.
- Willow is a personal project and is not a medical device.
