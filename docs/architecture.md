# Architecture

Willow Period Tracker is a single-module Android app (`:app`). Everything runs on the phone. There is no server, no account and no network except the update check.

## Stack

- Language: Kotlin 2.0.21, Java 17.
- UI: Jetpack Compose with Material 3. One activity (`MainActivity`) plus a Health Connect rationale activity. Navigation is a simple tab switch in `WillowRoot.kt`.
- Storage: Room 2.6.1 over SQLCipher 4.5.4. The database key is a random 32-byte value sealed by the Android keystore. Schema version 5 (`day_logs.sexNote` added in 1.8.0).
- Settings: Jetpack DataStore Preferences (`ProfileRepository`).
- Background work: `AlarmManager` for reminders, `WorkManager`-free scheduled backup via alarm, app widget for the calendar.
- Health Connect: optional, off by default, behind `androidx.health.connect:connect-client`.

## Packages

- `com.mangotini.willow.data` - `ProfileRepository` (settings), Room DAOs and entities, backup/import/export, Health Connect mapping.
- `com.mangotini.willow.domain` - pure Kotlin: cycle prediction, date math, changelog, health library, reminders, reminders history, diagnostics, enums.
- `com.mangotini.willow.ui` - Compose screens and components. `TodayScreen`, `CalendarScreen`, `CyclesScreen`, `LogScreen`, `PatternsScreen`, `SettingsScreen` and sub-pages, `LearnScreen`, `HelpScreen`, `DiagnosticsScreen`.
- `com.mangotini.willow.notifications` - reminder receivers and discreet wording.
- `com.mangotini.willow.widget` - home screen calendar widget.

## Data flow

- `MainViewModel` owns a `WillowUiState` built from Room flows and DataStore flows. Screens observe state and call ViewModel methods.
- Logs are `DayLog` rows keyed by date. Predictions are computed on demand from logged period starts via `CyclePredictor`.
- Backups serialise the whole profile, logs, reminders and pregnant ranges to JSON, then optionally encrypt with PBKDF2-HMAC-SHA256 + AES-256-GCM.

## Testing

- Unit tests in `app/src/test` run on the JVM with Robolectric for Android resources. Count: 520+.
- On-device Compose journey in `app/src/androidTest`.
- CI: `.github/workflows/android.yml` runs unit tests, renders screenshots, builds debug and signed release APKs, publishes releases.
