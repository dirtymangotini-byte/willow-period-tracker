# Willow Period Tracker

Willow is a simple, private period and cycle tracker for Android. Log your period, flow, symptoms and mood. Willow predicts your next period, fertile window and ovulation from the dates you log, and says plainly how sure each estimate is. It also has a small offline health library, a rule-based guide, life-stage modes and optional rich logging with trends.

Willow has no account, no ads and no tracking. Your logs stay on your phone in a local database. The only thing that uses the internet is the update check and update download from GitHub Releases (see [In-app updates](#in-app-updates)). Every other feature works offline.

## Features

- **Today** – cycle-phase hero ring, next-period countdown with an estimate range, fertile window with an estimate range, daily log prompt, daily tip, cycle summary, and a "How this is predicted" card. What Today shows changes with the mode (see **Life-stage and goal modes**).
- **Life-stage and goal modes** – five modes in Settings (and in onboarding): **Track my cycle**, **Trying to conceive**, **Contraception reminder only**, **Pregnancy**, and **Perimenopause & menopause**. Each mode changes what Today shows and which fields the log offers, and all modes read and write the same logs, so switching mode never loses data.
  - *Trying to conceive* is the only mode that offers discharge, ovulation test and sex in the log.
  - *Contraception reminder only* hides the fertile window, ovulation and chance-of-pregnancy estimate on Today and in the calendar, and says plainly that Willow is not contraception.
  - *Pregnancy* shows week, day, trimester, days to go, a short week-by-week note, your due date (set in Settings, or 280 days from your last period start) and your next logged antenatal appointment. The log gains an Appointment field.
  - *Perimenopause & menopause* shows a card about cycle irregularity and the most logged menopause signs, and the log offers the perimenopause signs group (hot flushes, night sweats, brain fog, poor sleep, low mood and more).
- **Learn (offline health library and guide)** – Settings → Learn → **Open Learn**. Eleven short plain-English articles bundled in the app: the cycle and its phases, what a normal cycle looks like, common symptoms, PMS and PMDD, contraception basics, fertility and ovulation basics, when to see a GP, PCOS, endometriosis and fibroids, perimenopause and menopause, iron and period tiredness, and what your data can and cannot tell you. Each page says "This is general information, not medical advice" where it matters and lists its public health sources (NHS, WHO, ACOG, NICE) as text links. Links open in the phone's browser only when tapped.
- **Rule-based guide** – the same Learn screen has four fixed question flows: **My period is late**, **My bleeding is heavy**, **My cycle is irregular**, and **My period pain is bad**. Each asks three short questions and gives one answer written from fixed if/then rules: what it can mean, what to watch, and when to see a GP, with a button to read NHS guidance in the browser. No AI model and no network are used.
- **Rich optional logging** – the detailed log has optional grouped cards: **Sleep & movement** (sleep hours, exercise), **Cravings & appetite**, **Pain & headaches** (headache, back pain and breast tenderness, each mild/moderate/severe), **Skin, digestion & libido**, **Medication & evening temperature** (medication taken and a second temperature reading), and **Perimenopause signs**. The quick log stays short (period flow only). Settings → **Detailed log groups** lets you hide or show each group and mark favourites, which then show first. Hiding a group keeps anything already logged.
- **Patterns** – Cycles → **Patterns** (or Settings → Learn → **Patterns**) shows simple offline trend charts: sleep hours, exercise minutes, pain and tenderness by severity, cravings, appetite, skin, digestion, libido and perimenopause signs, plus your cycle variation. Nothing on this screen uses the network.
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
- **Your data** – share a plain-text summary, export logs and cycles as CSV, save a plain JSON backup, restore a backup (plain or encrypted), or erase everything. CSV export, JSON backups and the clinic summary include the newer optional fields. The local database version 3 adds the new columns with a migration, so existing logs are kept.

## Patterns insights, clinician summary and batch 3

- **Cycle insights on Patterns** – plain-English cards: average cycle length with the range, shortest and longest cycle, how variable the cycles are, the trend over the last 6 and 12 cycles (getting shorter, getting longer or steady), the period length trend, symptom-to-phase patterns (for example headaches most often in the days before the period), and how often the period arrived outside the predicted range. Each card states how many cycles it is based on, or says plainly that there is not enough history yet.
- **Clinician summary** – Patterns → **Clinician summary** (or Settings → Help and diagnostics). Pick a date range, choose whether to include your notes, and see a compact timeline of cycles and periods, averages, symptom patterns, the insight cards and the chosen notes. Share it as text or as the existing one-page PDF. Built on the phone; shared only by you.
- **Flexible reminders** – off by default. Each reminder has its own switch, time, days of the week and quiet hours: period expected (1 to 3 days before), daily log nudge (can skip a day that already has a log), pill or contraception reminder, appointment reminder (the day before and on the day) and backup reminder (when the automatic encrypted backup is due). A reminder inside quiet hours moves to the end of the window. **Silence all reminders** stops every alarm in one tap. A plain list shows what is set. Notifications stay discreet by default.
- **Inclusive wording** – Settings → Identity: pronouns (she/her, he/him, they/them or a plain "you" style), a **Hide gendered words** switch, and **Who is tracking** (my own cycle, a partner, after starting hormones, after surgery or menopause). The wording changes on Today, in Learn, in the clinician summary and in notifications. Nothing you logged changes.
- **Health Connect round trip** – basal body temperature reads and writes, including the second (evening) temperature of the day as its own record. Sleep, exercise sessions and weight round-trip too. Each day and type carries a stable record id, so a re-sync replaces the record instead of making a duplicate, and repeated records read back are counted once. Everything stays behind the existing opt-in switch, and the privacy screen and permission rationale list what goes in and out.
- **Simple mode** – Settings → Accessibility → **Simple mode**: text is scaled up by 1.2 on top of the phone's font size setting, Today shows fewer cards, the quick log stays flow-first, and the extra screens sit behind one **More** button on Today. The bottom bar keeps only Today and Settings.
- **Help and diagnostics** – Settings → Help and diagnostics: an offline **Help** screen with searchable answers (predictions, import, backup and restore, Health Connect, modes, what is stored, reminders, identity, clinic summary, simple mode, diagnostics, start fresh, medical advice). **Diagnostics** shows the app version, Android version, database version and row counts, whether Health Connect is granted, reminder state, and a short recent error log kept on this phone only (no cycle details), and can share the text. **Start fresh** wipes local data after typing `ERASE`.
- **Accessibility and localisation** – every screen, report, notification, health article and guide flow uses string resources. Screens use heading semantics, content descriptions on every icon and 48dp or larger touch targets. Colour is never the only signal. Right-to-left layouts mirror, including the previous/next month arrows and the exported clinic PDF.
- **Languages** – the app is translated into Spanish, French, German, Brazilian Portuguese, Hindi, Arabic, Indonesian, Simplified Chinese, Japanese, Russian, Turkish and Italian. By default Willow follows the phone language. **Settings → Language** lets you pick one of these languages for Willow without changing the phone language. Dates, times and decimals follow the chosen language. The health articles and the four guide flows are translated too, in plain language, with the same cited source links and the "general information, not medical advice" line.

## In-app updates

Willow is not on the Play Store. New builds are published on GitHub Releases under the `android-latest` tag:

- Release page: <https://github.com/dirtymangotini-byte/willow-period-tracker/releases/tag/android-latest>
- Direct APK: <https://github.com/dirtymangotini-byte/willow-period-tracker/releases/download/android-latest/willow-period-tracker-debug.apk>

**Settings → App updates** shows the version (from the build's `BuildConfig`) and a **Check for updates** button. The check asks the GitHub Releases API for the latest release, compares versions, and shows either "You are up to date" or the version and release notes with an **Update** button. **Update** downloads the APK to the app's cache, checks that the file opens as an APK, and then starts the Android package installer. Android asks you to allow installs from Willow the first time; Willow explains why in plain words before it opens that setting. Willow never installs anything silently and never installs without you tapping the button.

Willow also checks once at app start, at most once a day. The check does not block the app. If a newer version exists, Today shows an update banner. It does not appear again for that version after you tap **Not now**. No network, a GitHub rate limit or a failed download each show a short message and never crash the app.

### Permissions

- `INTERNET` – used only to check GitHub Releases for a new version and to download the update APK. Nothing else in Willow sends data over the internet. The source links in Learn open the phone's browser on a user tap; Willow itself makes no request for them.
- The app needs no extra permission for Learn, the guide, modes, rich logging or Patterns. They all work offline.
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

Unit tests cover cycle prediction, prediction ranges and irregular cycles, cycle history, insights, learning from history (averaging, outliers and short history), date helpers, period auto-fill and run detection, CSV import mapping and merge, encrypted backups and automatic backup rules, clinic summary content, app-lock PIN hashing, discreet notification text, update version checks, backup and restore, reminders, CSV export, Health Connect mapping, the offline health library content and sources, the rule-based guide flows, pregnancy week and due date maths, pattern trend helpers, life-stage modes and log groups, rich log storage and backup round trips, string resource checks, and Compose screenshot rendering. The localisation tests check that every language folder has the same keys as English, every plural has the right forms for that language, no translation is empty, placeholders match English, long English sentences are translated, and the language picker lists every language. Current count: 273 tests.

The GitHub Actions workflow (`.github/workflows/android.yml`) runs the unit tests, renders the screenshot images, builds the debug APK, publishes the APK, screenshots and release notes to the `android-latest` release, and uploads the APK as a workflow artifact.

## Project structure

- `app/src/main/java/com/mangotini/willow/domain/` – plain Kotlin models (`Models.kt`), date helpers (`DateMath.kt`), cycle prediction, ranges and history (`CyclePredictor.kt`), tips (`Tips.kt`), CSV export (`CsvExport.kt`), import mapping (`TrackerImport.kt`), clinic summary content (`ClinicSummary.kt`), text summary (`DataSummary.kt`), log options and groups (`LogOptions.kt`), offline health library (`HealthLibrary.kt`), rule-based guide flows (`GuideFlows.kt`), pregnancy week maths (`Pregnancy.kt`), pattern trend helpers (`Trends.kt`).
- `app/src/main/java/com/mangotini/willow/data/` – Room database and DAOs (`WillowDatabase.kt`), DataStore preferences for profile, reminders, privacy and update preferences (`ProfileRepository.kt`), backup format (`BackupCodec.kt`), encrypted backup and automatic backup rules (`EncryptedBackup.kt`).
- `app/src/main/java/com/mangotini/willow/security/` – app-lock PIN hashing (`PinLock.kt`), keystore-sealed backup passphrase (`PassphraseVault.kt`).
- `app/src/main/java/com/mangotini/willow/notifications/` – alarm scheduling, notification receiver and discreet notification text (`Reminders.kt`, `NotificationText.kt`).
- `app/src/main/java/com/mangotini/willow/updates/` – GitHub Release parsing and version comparison, APK download and installer hand-off (`UpdateCheck.kt`, `UpdateManager.kt`).
- `app/src/main/java/com/mangotini/willow/health/` – Health Connect availability, permissions and mapping (`HealthConnectManager.kt`).
- `app/src/main/java/com/mangotini/willow/MainViewModel.kt` – one view model that combines repository flows, prediction, lock state, update state and actions.
- `app/src/main/java/com/mangotini/willow/ui/` – Compose screens: Today, Calendar, Cycles, Patterns, Log, Settings, Privacy, Import, Learn, App lock, Onboarding, life-stage cards, plus the clinic PDF writer and shared components and theme.
- `app/src/main/java/com/mangotini/willow/text/` – string lookup for code outside Compose (`AppStrings.kt`) and the app-language choice (`AppLanguage.kt`).
- `app/src/main/res/values/` – English strings split by area (`strings.xml`, `strings_data.xml`, `strings_domain_*.xml`, `strings_ui_*.xml`). `values-es`, `values-fr`, `values-de`, `values-pt-rBR`, `values-hi`, `values-ar`, `values-in`, `values-zh-rCN`, `values-ja`, `values-ru`, `values-tr` and `values-it` hold the translations with the same keys.
- `app/src/test/` – unit tests and screenshot rendering tests.

## Notes

- Predictions are estimates based on the dates you log. Willow is not medical advice and must not be used as contraception.
- Willow is a personal project and is not a medical device.
- **Translations:** all user-facing text is in string resources and translated into the 12 languages listed above. Stored log values (for example the symptom name `Cramps`), CSV column names, import keywords and exported file names stay in canonical English so old data, backups and imports keep working; the screen shows the translated label. The pronoun rewrite and "Hide gendered words" replacement rules match English words only; the translated copy is written in neutral wording where the language allows. Source links point to UK sources (NHS, NICE, ACOG, WHO). Device checks at 200% font scaling, TalkBack reading of calendar days and the cycle ring, and a full Arabic visual review were not done in this environment; they need a check on a phone or emulator.
- The reminder backup nudge only rings when **Encrypted local backup** is turned on and a backup is due; the diagnostics page shows the recent error log and does not upload it anywhere.
