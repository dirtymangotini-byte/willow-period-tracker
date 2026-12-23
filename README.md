# Willow — Period & Cycle Tracker

Willow is a native Android app for tracking your period, cycle, mood and symptoms. It works fully
offline, needs no account and keeps all of your data on your phone.

The structure and feel follow the well-known period-tracker apps: a cycle wheel on the home screen,
a colour-coded month calendar, a full daily log and clear predictions. Everything here is Willow's
own: name, icon, leaf mark, plum/sage/amber palette, hand-written Compose UI and prediction code.

Your data stays on the phone. You can export it as CSV files or a JSON backup, restore a backup on
a new phone, and turn on optional sync with Health Connect (Google's on-device health store). Willow
has no internet permission and sends nothing anywhere.

**Download:** [willow-period-tracker-debug.apk](https://github.com/dirtymangotini-byte/willow-period-tracker/releases/download/android-latest/willow-period-tracker-debug.apk)
— debug build, Android 8.0+, works offline, no account.

| Today | Calendar | Daily log | Cycles |
| --- | --- | --- | --- |
| ![Today screen](docs/screenshots/01-today.png) | ![Calendar screen](docs/screenshots/02-calendar.png) | ![Daily log screen](docs/screenshots/03-daily-log.png) | ![Cycles screen](docs/screenshots/04-cycles.png) |

| Settings | Onboarding: goal | Onboarding: last period | Onboarding: summary |
| --- | --- | --- | --- |
| ![Settings screen](docs/screenshots/05-settings.png) | ![Onboarding goal step](docs/screenshots/06-onboarding-goal.png) | ![Onboarding date step](docs/screenshots/07-onboarding-date.png) | ![Onboarding summary step](docs/screenshots/08-onboarding-summary.png) |

![Settings with the Health Connect card and the data export buttons](docs/screenshots/09-settings-health-connect.png)

## Features

- **Onboarding** — pick your goal (track my cycle, or trying to conceive), the date your last period
  started, your usual cycle length and period length. A summary shows the first predictions before
  you start.
- **Today** — cycle day on a cycle wheel, current phase (period, follicular, ovulation, luteal),
  predicted next period with a countdown, ovulation date, fertile window and chance of pregnancy,
  a daily log prompt that shows what you logged today, a daily health tip for your phase, and a
  "My cycles" summary.
- **Calendar** — month view with logged period days (solid rose), predicted period days (dashed
  rose), fertile days (sage), ovulation day (sage ring), today and small dots for days with a log.
  Tap any day to open and edit its log. Past days can be logged at any time. "Coming up" lists the
  next three predicted periods.
- **Daily log** — period flow (spotting, light, medium, heavy), 13 symptoms, 8 moods, discharge,
  ovulation test (negative or positive), sex, water in 250 ml glasses, temperature, weight and a
  free-text note.
- **Predictions, insights and cycle history** — next period, ovulation and fertile window are
  computed from your logged cycle history. The Cycles tab shows average cycle length, average
  period length, cycle length variation, a regularity verdict, a small cycle-length chart and every
  recorded cycle.
- **Reminders** — local notifications for a daily log nudge (time editable) and a "period coming
  soon" heads-up (1–7 days before). Alarms are restored after a phone restart. No server is used.
- **Settings** — edit your goal, cycle length, period length, luteal phase and last period start;
  share a plain-text data summary; export daily logs and cycle history as CSV; save a JSON backup
  file; restore a backup file with a clear confirm; erase all data and start over.
- **Health Connect (optional)** — off by default. Turn it on in Settings to share your logs with
  Health Connect on the phone and to bring in records that are already there. See below.
- **About** — a clear note that predictions are estimates and that Willow is not medical advice and
  must not be used as contraception.
- **Privacy** — no internet permission, no account, no ads, no analytics. Data lives in a local Room
  database and DataStore preferences, and Android cloud backup is turned off.

## How the predictions work

The rules live in `CyclePredictor` (pure Kotlin, no Android imports) and are covered by unit tests.

- A **period day** is a day logged with light, medium or heavy flow. Spotting is stored but is not a
  period day.
- A **period run** is a block of consecutive period days. The first day of a run starts a cycle.
- A **cycle length** is the number of days from one run start to the next run start. The average
  uses the last 6 recorded cycles (gaps of 15–90 days only). With no history yet, your own cycle
  length setting is used.
- **Ovulation** is predicted `luteal phase` days (default 14) before the next period. The **fertile
  window** is the 5 days before ovulation plus ovulation day.
- Settings are clamped to sensible limits: cycle 20–45 days, period 1–10 days, luteal phase 10–16
  days, and ovulation always stays at least 7 days before the next period.
- If today is past the predicted period start and no new period is logged, the day is marked
  **late** by that many days. The calendar keeps past and present dates in the current cycle and
  rolls future dates forward through an 18-cycle forecast.
- A newly logged period start (a period day whose previous day was not a period day) after the saved
  start becomes the current cycle start.


## Export and restore

Everything is in Settings → **Your data**:

- **Share summary** — the existing plain-text summary of your cycle, predictions and logs, sent
  through the Android share sheet.
- **Logs CSV** — every daily log, one row per day, shared as a `text/csv` file through the share
  sheet. Columns: `date, flow, is_period_day, symptoms, moods, discharge, sex, ovulation_test,
  water_ml, temperature_c, weight_kg, note`. Multiple symptoms or moods are joined with `; `.
  Fields with commas, quotes or line breaks are quoted the standard CSV way.
- **Cycles CSV** — the cycle history from the current logs, oldest first. Columns: `cycle_start,
  cycle_start_weekday, cycle_end, cycle_length_days, period_length_days, status`. The ongoing cycle
  has empty end and length and `status` = `current`.
- **Save backup** — a single JSON file (`willow-backup-YYYY-MM-DD.json`) with every daily log (all
  fields, including the note), your goal and cycle settings, and your reminder settings.
- **Restore from backup** — pick a JSON file with the system file picker. Willow reads and checks
  the file first, then shows a confirm dialog before it changes anything. The dialog says how many
  daily logs the file holds, the date range, and exactly what will be overwritten: the logs saved
  now, your goal, cycle and period settings, and your reminder settings. Nothing is replaced if you
  press Cancel. The Health Connect switch is a per-phone setting and is not part of the backup.
  A file that is not a Willow backup, an empty file, a file that is too large, or a backup from a
  newer version is refused with a short message. Missing values fall back to safe defaults and
  out-of-range numbers are clamped, so one odd field does not throw the file away.

## Health Connect (optional)

[Health Connect](https://developer.android.com/health-and-fitness/guides/health-connect) is Google's
on-device health store. It keeps health data on the phone, and apps talk to it directly. It needs no
internet connection, so Willow's "no internet permission" rule still holds.

**It is off by default.** Willow keeps working exactly as before until you turn it on in
Settings → **Health Connect** → **Sync with Health Connect**.

When you turn the switch on, Willow first shows a plain-English rationale screen. It lists each data
type that Willow reads or writes, what that data is used for, that symptoms, moods and notes stay in
Willow only, and that Health Connect is a store on this phone where nothing is sent to a server.
Press **Not now** and nothing happens; press **Continue** and Willow opens the Health Connect
permission screen and asks for read and write access to the record types it uses. The same rationale
is the activity that Health Connect opens when the user taps the privacy policy link on its
permission screen (see the Play Store notes below). Nothing is shared before you allow it. If you refuse
or allow only some types, the switch stays off, Willow shows "Not connected" with a short note, and
nothing is shared or read. If Health Connect is not installed (Android 8 to 13) or needs an update,
Willow shows a dialog with a Play Store button and keeps working without it. On Android 14 and
newer, Health Connect is built in.

What Willow shares and reads:

| Willow log | Health Connect record | Permission |
| --- | --- | --- |
| Period flow: light, medium, heavy | Menstruation flow | `READ_MENSTRUATION`, `WRITE_MENSTRUATION` |
| Runs of period days | Menstruation period | `READ_MENSTRUATION`, `WRITE_MENSTRUATION` |
| Spotting | Intermenstrual bleeding | `READ_INTERMENSTRUAL_BLEEDING`, `WRITE_INTERMENSTRUAL_BLEEDING` |
| Discharge | Cervical mucus (appearance) | `READ_CERVICAL_MUCUS`, `WRITE_CERVICAL_MUCUS` |
| Ovulation test: negative, positive | Ovulation test | `READ_OVULATION_TEST`, `WRITE_OVULATION_TEST` |
| Sex: protected, unprotected, solo | Sexual activity | `READ_SEXUAL_ACTIVITY`, `WRITE_SEXUAL_ACTIVITY` |
| Temperature (°C) | Basal body temperature | `READ_BASAL_BODY_TEMPERATURE`, `WRITE_BASAL_BODY_TEMPERATURE` |
| Weight (kg) | Weight | `READ_WEIGHT`, `WRITE_WEIGHT` |
| Water (ml) | Hydration | `READ_HYDRATION`, `WRITE_HYDRATION` |

- **Symptoms, moods and the note are not shared.** Health Connect 1.1 has no symptom record type,
  so these stay in Willow only. Hiding details: Spotting is written as intermenstrual bleeding;
  "None" discharge is written as Dry; "Solo" is written as "protection not known".
- Values are written at 12:00 local time on the logged date, because Willow stores the date, not
  the clock time. Each record has a stable id (`willow-<kind>-<date>`), so Willow replaces its own
  record for a day when you edit that day. Records from other apps are never changed.
- When sync is on, each saved day is shared right away. **Sync now** shares every local log and
  reads the last 366 days from Health Connect. Reading only fills gaps: a value you already saved
  in Willow always wins, and days that exist only in Health Connect are added as new logs. Water
  records on the same day are added together. A period record fills its days as Medium unless a
  flow record says otherwise. If Health Connect has a newer period start, it becomes the cycle
  start. A small **Health Connect connected** line shows the state.
- **Turn the switch off** to stop syncing and remove Willow's access in Health Connect. Records
  already shared stay in Health Connect until you delete them there. Your Willow data stays as it
  is.
- Every Health Connect call is wrapped, so a missing app, a refused permission or a provider error
  never crashes Willow and never blocks the rest of the app.

## Install

1. Download [willow-period-tracker-debug.apk](https://github.com/dirtymangotini-byte/willow-period-tracker/releases/download/android-latest/willow-period-tracker-debug.apk)
   (or the `willow-period-tracker-apk` artifact from a green run of the **Android APK** workflow in
   the Actions tab).
2. On your Android 8.0+ phone, open the file and allow installing from this source when asked.
3. Or install over USB: `adb install willow-period-tracker-debug.apk`.

This is a debug build signed with the standard debug key. It is fine for personal use; it is not
set up for the Play Store.

## Build and test

Requirements: JDK 17, Android SDK Platform 36, Build-Tools 35.0.0, Gradle 8.11.1 and Android Gradle
Plugin 8.9.1. Android Studio Meerkat Feature Drop (2024.3.2) or newer also opens the project as it
is.

```bash
gradle testDebugUnitTest     # 91 JVM unit tests
gradle assembleDebug         # APK at app/build/outputs/apk/debug/app-debug.apk
```

The screenshots in this README are rendered from the real Compose screens on the JVM with
Robolectric. They are skipped in normal test runs. To regenerate them:

```bash
gradle testDebugUnitTest -PwithScreenshots --tests "com.mangotini.willow.screenshots.*"
```

That writes PNG files into `docs/screenshots/`.

## Tests

- `CyclePredictorTest` (23 tests) — period runs, cycle history, averages over the last six cycles,
  outliers, clamping, phase and chance-of-pregnancy boundaries, late periods, year boundaries,
  spotting, and calendar status for current and future cycles.
- `DateMathTest` (15 tests) — Monday-first month grids (including leap February), day counts across
  month and year boundaries, epoch-day and UTC-millis round trips, date and countdown formatting,
  and the text data summary.
- `CsvExportTest` (10 tests) — CSV quoting for commas, quotes and line breaks, the log and cycle
  column layouts, spotting not counting as a period day, ordering, and file names.
- `BackupCodecTest` (15 tests) — encode/decode round trip with notes that hold commas, quotes,
  line breaks and accents; format and version checks; empty, oversized, wrong-app, missing-section
  and out-of-range files; malformed rows; duplicate dates.
- `HealthConnectMapperTest` (22 tests) — every record type in both directions, spotting as
  intermenstrual bleeding, period runs, the 12:00 local write time, water sums, unknown values,
  local values winning during a merge, and changed-day detection.
- `HealthConnectRationaleTest` (4 tests) — every Health Connect permission Willow asks for has a
  plain-English explanation, permission names map to their type, and every rationale item has a
  title and a purpose.
- `DayLogEntityTest` (2 tests) — a daily log survives the trip to the database row and back,
  including the new ovulation test field.

Total: 91 JVM unit tests. They run on every push.

## Project structure

```
app/src/main/java/com/mangotini/willow/
  HealthPermissionsRationaleActivity.kt   rationale screen opened by Health Connect (Android 14+
                 and older)
  domain/        pure Kotlin: models, CyclePredictor, DateMath, Tips, LogOptions, DataSummary, CsvExport
  data/          Room entity/DAO/database (v2 with a migration), DataStore repository, JSON backup
                 encoder and decoder
  health/        HealthConnectMapper (pure mapping, unit tested), HealthConnectRationale (plain-
                 English reasons, unit tested) and HealthConnectManager (safe wrapper around the
                 Health Connect client)
  notifications/ alarm scheduling, notification channels, receivers (reminders and boot)
  ui/            Compose screens: Onboarding, Today, Calendar, Log, Cycles, Settings,
                 HealthPermissionsRationale, WillowRoot
  ui/components shared cards, chips, stepper, picker calendar and the cycle wheel
  ui/theme/      Willow colours, typography and shapes
app/src/test/    CyclePredictorTest, DateMathTest, CsvExportTest, BackupCodecTest, DayLogEntityTest,
                 HealthConnectMapperTest, HealthConnectRationaleTest, screenshots/ScreenshotTest
.github/workflows/android.yml   tests, debug APK build, artifact upload, android-latest release
```

## Permissions

- `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` — local reminders.
- `android.permission.health.READ_*` and `WRITE_*` for menstruation, intermenstrual bleeding,
  cervical mucus, ovulation test, sexual activity, basal body temperature, weight and hydration —
  requested only when the user turns Health Connect on in Settings.
- **No `INTERNET` permission.** The app cannot send data anywhere.

## Play Store and Health Connect notes

None of this is needed for the debug APK in this repo; it only matters if you publish Willow on
Google Play.

- Health Connect apps must complete the Health Connect declaration in Play Console and link a
  privacy policy. Health Connect data is sensitive, so Google reviews each app that declares it.
- Google Play expects a permissions rationale screen for health permissions. Willow has one:
  `HealthPermissionsRationaleActivity`. It explains in plain English what each data type is used
  for and that the data stays on the phone. `AndroidManifest.xml` declares both intent filters that
  Health Connect uses to open it: on Android 14 and newer `android.intent.action.VIEW_PERMISSION_USAGE`
  with the `android.intent.category.HEALTH_PERMISSIONS` category, and on Android 8 to 13
  `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE`. The same text is shown in Settings before the
  permission screen when the user turns the switch on.
- Health Connect cannot be exercised on an emulator without the Health Connect app. Test on a real
  Android 14+ phone, or install Health Connect from the Play Store on an Android 8 to 13 phone.
- The debug APK is signed with the debug key and installs beside other builds only if the signing
  key matches. Health Connect permissions belong to the app package, so a new signing key means
  you need to allow the permissions again.
- A release build should use your own upload key and a privacy policy URL. CSV and JSON exports go
  through the system share sheet and file picker, which are outside Willow's sandbox: choose where
  you send them.

## Continuous integration

`.github/workflows/android.yml` runs on every push to `main`. It runs the unit tests, builds the
debug APK, uploads it as the `willow-period-tracker-apk` artifact, and attaches it to the
`android-latest` release.

## Disclaimer

Willow's predictions are estimates based on the dates you log. Willow is not medical advice and must
not be used as a method of contraception. Talk to a healthcare professional about your health or
family planning.
