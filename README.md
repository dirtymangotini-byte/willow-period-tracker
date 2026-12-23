# Willow — Period & Cycle Tracker

Willow is a native Android app for tracking your period, cycle, mood and symptoms. It works fully
offline, needs no account and keeps all of your data on your phone.

The structure and feel follow the well-known period-tracker apps: a cycle wheel on the home screen,
a colour-coded month calendar, a full daily log and clear predictions. Everything here is Willow's
own: name, icon, leaf mark, plum/sage/amber palette, hand-written Compose UI and prediction code.

**Download:** [willow-period-tracker-debug.apk](https://github.com/dirtymangotini-byte/willow-period-tracker/releases/download/android-latest/willow-period-tracker-debug.apk)
— debug build, Android 8.0+, works offline, no account.

| Today | Calendar | Daily log | Cycles |
| --- | --- | --- | --- |
| ![Today screen](docs/screenshots/01-today.png) | ![Calendar screen](docs/screenshots/02-calendar.png) | ![Daily log screen](docs/screenshots/03-daily-log.png) | ![Cycles screen](docs/screenshots/04-cycles.png) |

| Settings | Onboarding: goal | Onboarding: last period | Onboarding: summary |
| --- | --- | --- | --- |
| ![Settings screen](docs/screenshots/05-settings.png) | ![Onboarding goal step](docs/screenshots/06-onboarding-goal.png) | ![Onboarding date step](docs/screenshots/07-onboarding-date.png) | ![Onboarding summary step](docs/screenshots/08-onboarding-summary.png) |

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
  sex, water in 250 ml glasses, temperature, weight and a free-text note.
- **Predictions, insights and cycle history** — next period, ovulation and fertile window are
  computed from your logged cycle history. The Cycles tab shows average cycle length, average
  period length, cycle length variation, a regularity verdict, a small cycle-length chart and every
  recorded cycle.
- **Reminders** — local notifications for a daily log nudge (time editable) and a "period coming
  soon" heads-up (1–7 days before). Alarms are restored after a phone restart. No server is used.
- **Settings** — edit your goal, cycle length, period length, luteal phase and last period start;
  share a plain-text data summary; save a JSON backup file; erase all data and start over.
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

## Install

1. Download [willow-period-tracker-debug.apk](https://github.com/dirtymangotini-byte/willow-period-tracker/releases/download/android-latest/willow-period-tracker-debug.apk)
   (or the `willow-period-tracker-apk` artifact from a green run of the **Android APK** workflow in
   the Actions tab).
2. On your Android 8.0+ phone, open the file and allow installing from this source when asked.
3. Or install over USB: `adb install willow-period-tracker-debug.apk`.

This is a debug build signed with the standard debug key. It is fine for personal use; it is not
set up for the Play Store.

## Build and test

Requirements: JDK 17, Android SDK Platform 35, Build-Tools 35.0.0 and Gradle 8.11.1. Android Studio
(Ladybug or newer) also opens the project as it is.

```bash
gradle testDebugUnitTest     # 38 JVM unit tests
gradle assembleDebug         # APK at app/build/outputs/apk/debug/app-debug.apk
```

The screenshots in this README are rendered from the real Compose screens on the JVM with
Robolectric. They are skipped in normal test runs. To regenerate them:

```bash
gradle testDebugUnitTest -PwithScreenshots --tests "com.mangotini.willow.screenshots.*"
```

That writes PNG files into `docs/screenshots/`. On every push to `main` the workflow renders them
and commits any changes back to the repository.

## Tests

- `CyclePredictorTest` (23 tests) — period runs, cycle history, averages over the last six cycles,
  outliers, clamping, phase and chance-of-pregnancy boundaries, late periods, year boundaries,
  spotting, and calendar status for current and future cycles.
- `DateMathTest` (15 tests) — Monday-first month grids (including leap February), day counts across
  month and year boundaries, epoch-day and UTC-millis round trips, date and countdown formatting,
  and the text data summary.

## Project structure

```
app/src/main/java/com/mangotini/willow/
  domain/        pure Kotlin: models, CyclePredictor, DateMath, Tips, LogOptions, DataSummary
  data/          Room entity/DAO/database, DataStore profile repository, JSON backup encoder
  notifications/ alarm scheduling, notification channels, receivers (reminders and boot)
  ui/            Compose screens: Onboarding, Today, Calendar, Log, Cycles, Settings, WillowRoot
  ui/components shared cards, chips, stepper, picker calendar and the cycle wheel
  ui/theme/      Willow colours, typography and shapes
app/src/test/    CyclePredictorTest, DateMathTest, screenshots/ScreenshotTest
.github/workflows/android.yml   tests, debug APK build, artifact upload, android-latest release
```

## Continuous integration

`.github/workflows/android.yml` runs on every push to `main`. It runs the unit tests, renders the
screenshots, builds the debug APK, uploads it as the `willow-period-tracker-apk` artifact, and
attaches it to the `android-latest` release.

## Disclaimer

Willow's predictions are estimates based on the dates you log. Willow is not medical advice and must
not be used as a method of contraception. Talk to a healthcare professional about your health or
family planning.
