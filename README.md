# Willow Period Tracker

Willow is a simple, private period and cycle tracker for Android. Log your period, flow, symptoms and mood. Willow predicts your next period, fertile window and ovulation from the dates you log, and says plainly how sure each estimate is.

Willow has no account, no ads and no tracking. Your logs stay on your phone in a local database. The only thing that uses the internet is the update check and update download from GitHub Releases (see [In-app updates](#in-app-updates)). Every other feature works offline.

## Features

- **Today** – cycle-phase hero ring, next-period countdown with an estimate range, fertile window with an estimate range, daily log prompt, daily tip, cycle summary, and a "How this is predicted" card.
- **Honest predictions** – every prediction has a plain-English reason ("Based on your last 6 cycles, averaging 29 days." or "Based on your settings: 28 day cycle."), a certainty label (based on your settings, steady cycles, cycles that vary, or history too irregular to predict well), and a range instead of one day. The range is the shortest to longest recent cycle when you have history, or two days either side of your setting otherwise. The calendar shows the wider estimate range in lighter colours around the main estimate. Willow never presents a fertile or "safe" day as certain and says clearly that it is not contraception.
- **Irregular and long cycles** – variable cycle lengths, gaps that look like missed logs, and short history all still give sensible predictions. A clear note appears when the history is too irregular or too far outside the typical 21–35 day range for a firm estimate.
- **Calendar** – a full month view with period, fertile-window, ovulation, predicted-period and estimate-range markers. Tap any day, including past days, to log or change it.
- **Quick log** – when you open a day, the log opens as a quick view: the date, a "period day" switch with flow choices, and Save. Tap **Add more details** to open the detailed view. Whatever you picked in the quick view is kept when you switch.
- **Detailed log** – symptoms, moods, discharge, sex, water, temperature, weight, ovulation test and a note.
- **Log a past period** – on Today and Cycles, **Log past period** opens a date picker that reaches back a year or more.
- **Automatic period days** – when you log a period start, that day and the following days up to your period length are marked as period days. Every auto-filled day can still be edited, shortened, extended or deleted. If you remove the start day, Willow asks whether to remove the whole period or only that day.
- **Delete a period** – delete a logged period from Cycles history (**Delete** on a cycle row) or from a logged day (**Delete this period**). You confirm first, the period days are removed, and predictions update straight away.
- **Learned cycle and period lengths** – once you have 2 complete logged cycles, Willow averages your cycle and period length from your last 6 periods and uses them for predictions. Gaps that look like missed logs are ignored. Today and Cycles show "Using your history: X day cycle, Y day period" with a button to go back to your settings. Without enough history, your settings are used as before. You can turn learning off with **Learn from my history** in Settings.
- **Cycles** – average cycle, average period, variation, a regularity summary, a bar chart of recent cycle lengths and your full cycle history built from your logs.
- **Import from other trackers** – Settings → Your data → **Import** opens a paste-and-map screen. Paste a CSV exported from Flo, Clue, Apple Health or Google Health History (or any CSV with a date and a flow column). Willow guesses the source and columns, you check the date, flow and optional note columns, see a preview of the days, and confirm. Days you already logged keep their details; an imported flow only fills a day that has no flow yet. Everything is read on the phone.
- **Encrypted local backup** – Settings → App updates area → **Encrypted local backup** turns on a scheduled encrypted backup in Willow's private storage on the phone (every 1, 3, 7 or 30 days; the newest three files are kept). You choose a passphrase of at least 8 characters. The backup is locked with PBKDF2-HMAC-SHA256 and AES-256-GCM. Willow keeps the passphrase sealed with an Android keystore key on this phone so the schedule can run. If you lose the passphrase, the backup cannot be opened. **Share latest encrypted backup** sends the file through the share sheet so you can copy it somewhere safe. **Restore from backup** also opens encrypted backups: it asks for the passphrase first.
- **Clinic-ready export** – Settings → Your data → **Clinic PDF** builds a one-page A4 PDF on the phone with cycle history, averages, variation, estimate confidence, symptoms and moods over time, recent notes and a plain disclaimer. It is shared only when you tap the share sheet, for a GP or gynaecologist appointment.
- **App lock** – optional PIN (4 to 8 digits), or fingerprint/face through Android's own prompt. Willow locks when it opens and again after 1, 5 or 15 minutes in the background. Only a salted PBKDF2 hash of the PIN is saved. If you forget the PIN, Willow cannot recover it.
- **Discreet notifications** – reminders show no cycle details on the lock screen by default ("Willow · You have a reminder in Willow."). Settings → Reminders → Notification detail lets you pick **No details**, **Generic**, or **Show details**.
- **Privacy screen** – Settings → Privacy → **Open privacy screen** explains in plain words what stays on the phone, the one thing that uses the internet (the update check), and what Health Connect shares when it is on.
- **Reminders** – local daily log reminders and period-coming-soon reminders.
- **Health Connect** (optional, off by default) – share period flow and period days, spotting, discharge, ovulation tests, sex, temperature, weight and water with Health Connect on your phone, and bring in records that are already there. You see a plain-language list of what is shared and why before Android asks for permission.
- **Your data** – share a plain-text summary, export logs and cycles as CSV, save a plain JSON backup, restore a backup (plain or encrypted), or erase everything.

## In-app updates

Willow is not on the Play Store. New builds are published on GitHub Releases under the `android-latest` tag:

- Release page: <https://github.com/dirtymangotini-byte/willow-period-tracker/releases/tag/android-latest>
- Direct APK: <https://github.com/dirtymangotini-byte/willow-period-tracker/releases/download/android-latest/willow-period-tracker-debug.apk>

**Settings → App updates** shows the version (from the build's `BuildConfig`) and a **Check for updates** button. The check asks the GitHub Releases API for the latest release, compares versions, and shows either "You are up to date" or the version and release notes with an **Update** button. **Update** downloads the APK to the app's cache, checks that the file opens as an APK, and then starts the Android package installer. Android asks you to allow installs from Willow the first time; Willow explains why in plain words before it opens that setting. Willow never installs anything silently and never installs without you tapping the button.

Willow also checks once at app start, at most once a day. The check does not block the app. If a newer version exists, Today shows an update banner. It does not appear again for that version after you tap **Not now**. No network, a GitHub rate limit or a failed download each show a short message and never crash the app.

### Permissions

- `INTERNET` – used only to check GitHub Releases for a new version and to download the update APK. Nothing else in Willow sends data over the internet.
- `REQUEST_INSTALL_PACKAGES` – lets Willow hand a downloaded update to Android's package installer. Android still asks for your permission and shows its own install screen.
- `USE_BIOMETRIC` – optional app lock only. Lets Willow show Android's own fingerprint or face prompt. No biometric data is stored by Willow.
- `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` – local reminders only.
- Health Connect permissions – only after you turn Health Connect on.

### Signing

Debug builds are signed with a fixed debug keystore (`app/willow-debug.keystore`) so that each new APK from the workflow can install over the previous one. Builds installed before this keystore was added may need one uninstall and reinstall before in-app updates work.

The update version is the app's `versionName` (for example 1.2.0) plus the GitHub Actions run number, which is embedded as `BUILD_NUMBER`. The workflow puts the same values at the top of the release notes so the app can tell which build is newer. A local build has `BUILD_NUMBER` 0.

## Build and test

Requirements: JDK 17 and the Android SDK (compileSdk 36, build-tools 35).

```bash
./gradlew testDebugUnitTest       # unit tests
./gradlew assembleDebug           # debug APK in app/build/outputs/apk/debug/
```

Unit tests cover cycle prediction, prediction ranges and irregular cycles, cycle history, insights, learning from history (averaging, outliers and short history), date helpers, period auto-fill and run detection, CSV import mapping and merge, encrypted backups and automatic backup rules, clinic summary content, app-lock PIN hashing, discreet notification text, update version checks, backup and restore, reminders, CSV export, Health Connect mapping, and Compose screenshot rendering. Current count: 150 tests.

The GitHub Actions workflow (`.github/workflows/android.yml`) runs the unit tests, renders the screenshot images, builds the debug APK, publishes the APK, screenshots and release notes to the `android-latest` release, and uploads the APK as a workflow artifact.

## Project structure

- `app/src/main/java/com/mangotini/willow/domain/` – plain Kotlin models (`Models.kt`), date helpers (`DateMath.kt`), cycle prediction, ranges and history (`CyclePredictor.kt`), tips (`Tips.kt`), CSV export (`CsvExport.kt`), import mapping (`TrackerImport.kt`), clinic summary content (`ClinicSummary.kt`), text summary (`DataSummary.kt`).
- `app/src/main/java/com/mangotini/willow/data/` – Room database and DAOs (`WillowDatabase.kt`), DataStore preferences for profile, reminders, privacy and update preferences (`ProfileRepository.kt`), backup format (`BackupCodec.kt`), encrypted backup and automatic backup rules (`EncryptedBackup.kt`).
- `app/src/main/java/com/mangotini/willow/security/` – app-lock PIN hashing (`PinLock.kt`), keystore-sealed backup passphrase (`PassphraseVault.kt`).
- `app/src/main/java/com/mangotini/willow/notifications/` – alarm scheduling, notification receiver and discreet notification text (`Reminders.kt`, `NotificationText.kt`).
- `app/src/main/java/com/mangotini/willow/updates/` – GitHub Release parsing and version comparison, APK download and installer hand-off (`UpdateCheck.kt`, `UpdateManager.kt`).
- `app/src/main/java/com/mangotini/willow/health/` – Health Connect availability, permissions and mapping (`HealthConnectManager.kt`).
- `app/src/main/java/com/mangotini/willow/MainViewModel.kt` – one view model that combines repository flows, prediction, lock state, update state and actions.
- `app/src/main/java/com/mangotini/willow/ui/` – Compose screens: Today, Calendar, Cycles, Log, Settings, Privacy, Import, App lock, Onboarding, plus the clinic PDF writer and shared components and theme.
- `app/src/test/` – unit tests and screenshot rendering tests.

## Notes

- Predictions are estimates based on the dates you log. Willow is not medical advice and must not be used as contraception.
- Willow is a personal project and is not a medical device.
