# Willow and the open-source rivals

**Research for Mango · 23 December 2026**

Baseline: Willow `main` at `04f4221` (version 1.5.3, versionCode 9; tag `v1.5.3`). Seven open-source Android cycle trackers were read from their public repos the same day. No app code was changed; this is research to choose from, not a build plan.

Companion docs: [Willow vs the cycle-tracking market](willow-current-vs-market.md) and [Willow UI/UX review](willow-ux-review.md).

---

## 1. Short answer

**On partner sharing:** the two rivals that have it (Luteal Duo and Lunara) both need a server: Luteal's own hosted or self-hosted folicular service, Lunara's self-hosted Docker server. Neither offers partner sharing with no server. The only serverless phone-to-phone sharing found is Ebb's QR-code handoff, and that is a snapshot transfer, not a live partner view. A no-server partner share in Willow is possible as a **snapshot share card** (encrypted file shared through the Android share sheet, or a short QR code), not as live updates. Live updates between two phones that are apart need a relay; that is the line between "no server" and "a tiny server".

**On prediction wording:** Willow already calculates a range, but the headline on Today is still a single date ("Period in 9 days", "Period expected today", "Period is late"), with the range as a smaller second line. Ebb, Luteal and Lunara all lead with the range. Luteal's rule is the clearest: *"what you recorded and what the app calculated are never presented as the same thing"*. The best model for Willow is a mix: **Ebb's plain range sentence, Luteal's Recorded/Estimated labels, and Lunara's refusal to show a range when cycles differ too much**.

**What Willow has that none of these do:** the bundled offline health library and rule-based guide, five life-stage modes with a full pregnancy mode, Health Connect round trip, and a clinician PDF plus summary. Mooneva has modes, a PDF report and import, but no health library, guide or Health Connect. Luteal has a clinical report and JSON backup, but no health library.

**What they have that Willow lacks:** partner sharing (server-based), serverless phone-to-phone transfer (Ebb's QR codes), a real zero-internet permission list (Ebb, Lunabelle, Mooneva), an encrypted database at rest (Lunabelle, Mooneva, Lunara), and features such as pill packs and LARC reminders (Menstrudel), custom symptoms and a blood-loss timer (Mooneva), and multiple people on one phone (Ebb).

---

## 2. How I checked

- Cloned and read each repo on 23 December 2026: manifests, README, licence, prediction code, English string files, backup/export code, docs.
- Read F-Droid listings for Mooneva and Ebb, and the GitHub Releases API for latest release tags and dates.
- Did **not** install or run any app, and did **not** check Play Store or App Store version numbers (Menstrudel and Mooneva also ship there).
- Quotes are copied from the apps' English string files (or `locales/en.json`) unless marked otherwise.
- "Not found" means not found in the files I read; it does not prove the feature is absent.

---

## 3. The seven rivals at a glance

| App | Repo | Licence | Last release (checked) | Platforms and language | Install source | Server or sync | Permissions (manifest / listing) |
|---|---|---|---|---|---|---|---|
| **Luteal** | [JoeriKaiser/luteal](https://github.com/JoeriKaiser/luteal) | GPL-3.0 | [v2.0.0, 22 Nov 2026](https://github.com/JoeriKaiser/luteal/releases/tag/v2.0.0) | Android only (Kotlin, minSdk 26); French first, English and Spanish string folders | [F-Droid](https://f-droid.org/packages/fr.luteal.app/), GitHub APK, Obtainium; no built-in updater | Optional E2EE sync to folicular (default hosted, or [self-hosted](https://github.com/JoeriKaiser/folicular)); off by default (`OFFLINE_LOCAL`) | INTERNET, ACCESS_NETWORK_STATE, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, exact alarms ([manifest](https://github.com/JoeriKaiser/luteal/blob/main/app/src/main/AndroidManifest.xml)) |
| **Ebb** | [SuperDaveOrg/Ebb](https://github.com/SuperDaveOrg/Ebb) | GPL-3.0 (MIT up to 0.3.0) | [v0.8.0, 22 Oct 2026](https://github.com/SuperDaveOrg/Ebb/releases/tag/v0.8.0); F-Droid 0.8.0 added 27 Oct 2026 | Android only (Flutter/Dart, Android 7+); English plus six first-draft translations | [F-Droid](https://f-droid.org/packages/com.superdavelab.ebb/), own APK, public beta | None: no account, no server, no sync. Release build strips INTERNET | POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, CAMERA (only on Receive); INTERNET and storage removed in manifest ([privacy.md](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/privacy.md)) |
| **Menstrudel** | [J-shw/Menstrudel](https://github.com/J-shw/Menstrudel) | GPL-3.0 | [v4.2.6, 24 Jul 2026](https://github.com/J-shw/Menstrudel/releases/tag/v4.2.6); repo still active (3,111 commits, default branch `dev`) | Android, iOS, Wear OS (Flutter); 12 languages in `l10n` | Play Store, App Store, GitHub APK/AAB | None found: local SQLite, no account, README says "No Accounts, No Clouds" | POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, exact alarms, USE_BIOMETRIC, INTERNET; `allowBackup="true"` ([manifest](https://github.com/J-shw/Menstrudel/blob/dev/app/android/app/src/main/AndroidManifest.xml)) |
| **Mooneva** | [aradar46/Mooneva-Cycle-Private-Period-Tracker](https://github.com/aradar46/Mooneva-Cycle-Private-Period-Tracker) | GPL-3.0-or-later | [3.2.0 on F-Droid, 13 Dec 2026](https://f-droid.org/packages/com.mooneva.app/) | Android and iOS (React/Capacitor); 14 languages incl. Persian, Arabic, RTL and Jalaali calendar | F-Droid, Google Play, App Store | None; no internet permission; encrypted on device. Roadmap lists a planned opt-in E2EE sync (not built) | From the F-Droid listing: notifications, run at startup, exact alarms, prevent sleep, custom receiver permission |
| **Lunabelle** | [csoftware-arigpt/lunabelle](https://github.com/csoftware-arigpt/lunabelle) | AGPL-3.0 | [v0.1.0, 22 Jun 2026](https://github.com/csoftware-arigpt/lunabelle/releases/tag/v0.1.0) (single commit repo) | Android only (Kotlin, Compose, minSdk 26); English and Russian | GitHub APK only | None; no INTERNET permission; SQLCipher database | POST_NOTIFICATIONS, USE_BIOMETRIC ([manifest](https://github.com/csoftware-arigpt/lunabelle/blob/main/app/src/main/AndroidManifest.xml)) |
| **Lunara** | [eliasbruno124-dev/Lunara](https://github.com/eliasbruno124-dev/Lunara) | MIT | [v1.7.0, 23 Dec 2026](https://github.com/eliasbruno124-dev/Lunara/releases/tag/v1.7.0) | Android app (Kotlin), web PWA (iPhone via Add to Home Screen); English and German | GitHub APK; web app from your own server | Standalone "Only on this device" needs no server. Partner view and multi-device need your own self-hosted server (Docker) | INTERNET, ACCESS_NETWORK_STATE, CAMERA (QR invite), POST_NOTIFICATIONS ([manifest](https://github.com/eliasbruno124-dev/Lunara/blob/main/apps/android/app/src/main/AndroidManifest.xml)) |
| **Cycle Care** | [himu-gupta/Cycle-Care](https://github.com/himu-gupta/Cycle-Care) | **No licence file found** (default copyright applies; not open source in licence terms) | No GitHub releases | Android only (Kotlin, Compose, minSdk 26, versionName 1.0); English only, strings hard-coded in Kotlin | Build from source (Android Studio or `./gradlew assembleDebug`) | None; no account or cloud service (README) | POST_NOTIFICATIONS only ([manifest](https://github.com/himu-gupta/Cycle-Care/blob/main/app/src/main/AndroidManifest.xml)) |

Notes:

- Licences come from the repo's licence detection and `LICENSE` file. Cycle Care has a public repo but no licence, so nobody may legally reuse or redistribute it without the author's permission.
- Menstrudel's GitHub release is from July 2026, but the repo has 3,111 commits and a `dev` default branch; the store builds are probably newer. I did not verify that.
- Ebb is a public beta, not a finished release. Its roadmap and README say so.
---

## 4. Like-for-like table against Willow 1.5.3

Legend: **Y** = yes; **N** = no / not found; **P** = partial or limited. Sources are in section 3 and in the notes below the table. Willow facts come from the [1.5.3 README](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/README.md) and the code at that tag.

| Feature | Willow 1.5.3 | Luteal | Ebb | Menstrudel | Mooneva | Lunabelle | Lunara | Cycle Care |
|---|---|---|---|---|---|---|---|---|
| **Logging speed** | Today primary quick-log button: flow only, one tap then Undo/Done. Detailed log is optional | Today + Journal day editor; "Copy yesterday's observations"; backfill up to 3 months | Home one-tap period start/end, or back-dated; day sheet from calendar | Today + quick log sheet; symptoms/flow | Calendar + daily log; mode-based fields | Today + daily log screen | One-tap "record period"; daily entry separate | Dashboard check-in; period day 1 recorded from log |
| **Flow** | Y (light/medium/heavy, spotting) | Y (bleeding) | Y (spotting/light/medium/heavy) | Y (flow intensity) | Y (flow, spotting) | Y (flow) | Y (bleeding: spotting/light/medium/heavy) | Y (bleeding) |
| **Symptoms** | Y (13, plus rich groups) | Y (grouped list: cramps, headache, backache, fatigue, bloating, breast tenderness, mood changes, acne and more) | P (free-text symptoms, no fixed list) | Y (symptom catalogue) | Y (20 + custom symptoms and moods) | Y (grouped catalogue) | Y (symptoms + free text) | Y (symptoms) |
| **Mood** | Y (8 moods, plus "Mood changes" symptom) | Y (mood, energy) | P ("How did you feel?" faces, not called mood) | Y (mood logging found) | Y (mood + custom) | Y (mood symptoms) | Y (mood, energy) | N (no mood field found) |
| **Discharge / cervical fluid** | Y (Trying-to-conceive mode only) | Y (cervical fluid: texture and sensation) | Y (mucus feel/look, off by default) | N | Y (discharge) | Y (cervical mucus) | N | N |
| **BBT (basal body temperature)** | Y (reading + second evening reading; Health Connect) | Y (BBT, disturbance flag) | Y (waking temperature, disturbed flag, off by default; drawn, never interpreted) | N | N | Y (BBT, used in prediction) | N | N |
| **Weight** | Y (log + Health Connect) | N | N | N | N | N | N | N |
| **Water** | Y (log + Health Connect) | N | N | N | N | N | N | N |
| **Meds / contraception** | Y (medication-taken text, pill/contraception reminder) | N (not found) | N | Y (pill packs 21/7, 28-day or custom; daily intake, adherence; LARC renewal reminders) | Y (pill time, meds, contraception reminders for pill, patch, ring, injection, IUD, implant) | N | N | Y (medicine use; OTC medicine info) |
| **Calendar history** | Y (month view, all logged history per month, editable past days) | Y (recorded and estimated legends, observation dots, estimate ranges) | Y (month grid, logged days, predicted days, today) | Y | Y (calendar + history + trends) | Y (calendar with sex marking) | Y (recorded filled, estimated hatched) | Y (navigable month, recorded vs estimated, check-in history) |
| **Pregnancy mode** | Y (week, day, trimester, due date, antenatal appointment; pregnant date ranges; hides predictions inside the range) | N (not found) | N | N | Y (mode: pregnant; pregnancy logging with start and span) | N | P (special phase "pregnancy" stops predictions; no week-by-week view found) | N |
| **Charts / trends** | Y (Patterns: cycle charts, sleep, exercise, pain, cravings, skin, digestion, libido, perimenopause signs) | P (cycle-length variability visualizer and timelines; no general trend charts found) | Y (Charts: day rating, feelings, temperature, mucus; no trend lines) | Y (insights screens: cycle, flow, symptoms, sex, sanitary products) | Y (Trends: cycle regularity, flow patterns, symptom patterns by cycle day, pill adherence) | Y (statistics and insights screen) | N (no trend charts found) | N |
| **Patterns and insights** | Y (average, range, shortest/longest, variability, 6/12-cycle trends, symptom-to-phase, period outside range) | Y (longitudinal stats, timelines, co-occurrence views with no causal language) | P (how often each feeling was picked; no "you tend to" sentences) | Y (insights per category) | Y (trends) | Y (irregular, late, out-of-range, fertile, low-confidence insights) | Y (average, range, confidence; no pattern cards found) | P (overdue, out-of-range notes; no pattern cards) |
| **Plain-English prediction wording and ranges** | P (range + reason + certainty, but the headline is a single date) | Y (range first: "Between X and Y") | Y (range first: "likely between X and Y" + confidence sentence) | N (single date, countdown, overdue days) | P (single date; accuracy level after 3 cycles; late phase text) | P ("Expected X – Y", but notifications predict "around" one date) | Y (range first + confidence + refusal when too wide) | N (single date, 28-day start) |
| **Reminders** | Y (period, daily log, pill/contraception, appointment, backup; quiet hours; silence all; discreet by default) | Y (local notifications, privacy-safe copy) | Y (configurable lead time, local) | Y (period, pill, LARC renewal, hygiene, overdue) | Y (period, ovulation, PMS, daily log, pill, IUD string check) | Y (per-phase custom reminders, title and text) | Y (Android app reminders) | Y (period 3 days/1 day/day, ovulation, premenstrual 5 days) |
| **App lock** | Y (PIN 4–8 digits or biometric; 1/5/15-minute background timing) | Y (PIN with PBKDF2 + biometric; FLAG_SECURE blocks screenshots and recents preview) | N (deliberate; [privacy.md](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/privacy.md)) | Y (biometric lock) | Y (PIN lock with timeout; disguise mode; kid mode) | Y (PIN/biometric lock, separate from database encryption) | N (not found) | N |
| **Encryption at rest** | P (scheduled encrypted backup; live database not encrypted) | P (sync payload E2EE; local Room database, app lock + FLAG_SECURE; not encrypted at rest per README) | N (deliberate) | N (no DB encryption found; cloud backup allowed) | Y (PBKDF2 + AES-GCM on device) | Y (SQLCipher DB; random key sealed by Android Keystore AES-256-GCM) | Y (entries encrypted on phone in standalone mode) | N |
| **Backup and restore** | Y (encrypted scheduled backup in private storage, 1/3/7/30 days, newest 3 kept; share copy; restore plain or encrypted) | Y (JSON export + import with preview, merge or replace) | Y (plain JSON file, documented format v3; validated before restore; no auto backup) | P (export/import JSON per data type; import overwrites existing data; not encrypted; `allowBackup=true`) | Y (file backup, optional automatic daily backup to a chosen folder, with or without password; import from other apps) | Y (JSON export/import; encrypted-file status not verified) | Y (standalone: passphrase-encrypted backup file; replaces everything on restore) | N |
| **Export and clinician summary** | Y (CSV export, JSON backup, plain-text summary, Clinician summary with date range + notes toggle, one-page Clinic PDF) | Y (clinical report PDF + HTML; JSON export) | N (backup JSON only; no clinic report or CSV) | N (not found) | Y (PDF report for any date range) | N | P (CSV/JSON export of periods only, unencrypted; no clinician report) | N |
| **Import from Flo / Clue / Apple Health** | P (paste-and-map CSV: date, flow, optional note. Flo/Clue/Apple Health exports are not plain CSV, so real files need converting first) | N (own JSON only) | N (own backup only) | N (own export only: "Import is currently only supported for files exported from Menstrudel") | Y (drip, Flo, Clue, SimpleInnovation) | N | P (generic CSV/JSON with startDate/endDate; not Flo/Clue-specific) | N |
| **Partner sharing** | N | Y (Duo: per-field grants, support requests; **needs E2EE sync account on folicular server**) | N (QR transfer and read-only group copies instead; no live view) | N | N (planned sync, not built) | N | Y (per-field switches, pause sharing, tips; **needs your own Lunara server**) | N |
| **Languages** | 12 (ES, FR, DE, PT-BR, HI, AR, ID, ZH-CN, JA, RU, TR, IT) + English, in-app picker | 3 string folders (FR first, EN, ES) | English + 6 first drafts (DE, ES, FR, IT, PT, RU) | 12 (CS, DE, ES, FR, IT, NL, NO, PL, PT, RU, TH, ZH) | 14 (incl. FA, AR, SV, UK, HU) | EN, RU | EN, DE | EN only |
| **Update method** | In-app GitHub check + APK download + installer hand-off (INTERNET needed) | F-Droid client or Obtainium; no built-in updater | F-Droid client or new APK from site/GitHub | Play Store, App Store, or GitHub | F-Droid, Play Store, App Store | New APK from GitHub | New APK from GitHub; server: `docker compose pull` | None; build yourself |
| **Ads or paid tier** | N (free, no ads, no account) | N (free, GPL; optional sync server is yours or theirs) | N (free; optional Liberapay donation) | N (not found; stores may differ) | N (free; no ads, no trackers; no VC) | N (free, AGPL) | N (free; PayPal donation link) | N (free, no accounts) |

### Notes on the table

- **Willow logging speed and fields:** the [1.5.3 README](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/README.md) says the quick log is flow only; Trying to conceive is the only mode offering discharge, ovulation test and sex; rich groups (sleep, exercise, cravings, appetite, headache/back/breast tenderness severity, skin, digestion, libido, medication, evening temperature, perimenopause signs) are optional and can be hidden or favourited.
- **Willow import:** the README lists Flo, Clue, Apple Health and Google Health History, but a pasted CSV is required. The [earlier market review](willow-current-vs-market.md) already flagged that typical Flo, Clue and Apple Health exports are not plain CSV, so the real import path is weaker than the text suggests. Mooneva is the only app here that names Flo, Clue and drip imports in its README.
- **Willow partner sharing:** no partner, sharing-with-partner or sync feature exists in the 1.5.3 source. Sharing today is the Android share sheet for backup files, CSV, clinic PDF and summary text. Identity settings include "Who is tracking: a partner", but that only changes wording.
- **Luteal Duo:** the in-app text is explicit: *"Duo needs an encrypted sync account on this device so updates can reach your partner. Create one here or restore an existing account in settings."* and *"Tapping Join automatically connects this device to the Luteal server."* It works with the official folicular instance or a self-hosted one. Sync is off by default.
- **Lunara partner:** standalone mode has no partner feature. *"Want to share with your partner or use several devices? Then the same app connects to your own Lunara server instead."* ([README](https://github.com/eliasbruno124-dev/Lunara#works-on-its-own--or-with-your-own-server)).
- **Ebb sharing:** serverless QR transfer moves your own history to your own new phone. Groups allow read-only "shared copies" brought up to date when members meet and scan each other's codes; there is no live partner view and no network.
- **Menstrudel `INTERNET`:** the manifest keeps INTERNET; the code uses `url_launcher` for web links and `watch_connectivity` for the Wear OS link. I found no server or sync client. `allowBackup="true"` means Android cloud backup is allowed.
- **Cycle Care licence:** no `LICENSE`, `COPYING` or licence section in the README was found. Treat it as "all rights reserved".
- **Mooneva iOS:** the repo and store links include iOS. The F-Droid listing is Android 7+.
- **Encryption at rest:** Lunabelle's [PassphraseManager](https://github.com/csoftware-arigpt/lunabelle/blob/main/app/src/main/java/com/cycletracker/app/data/crypto/PassphraseManager.kt) stores a random 32-byte database passphrase sealed by an Android Keystore AES-256-GCM key. Mooneva documents PBKDF2 + AES-GCM. Ebb deliberately does not encrypt and says so.
---

## 5. Question 1: Prediction wording, ranges and irregular cycles

### 5.1 What Willow does now (1.5.3)

Willow computes a range: shortest to longest recent cycle with history, or the cycle setting plus or minus 2 days without it ([CyclePredictor.kt](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/app/src/main/java/com/mangotini/willow/domain/CyclePredictor.kt)). It also has a reason line and a certainty label.

But the forecast itself still leads with one date:

- Today's ring: *"Period in %1$d days"*, *"Period expected today"*, *"Period is late"*, *"Ovulation in %1$d days"* ([strings](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/app/src/main/res/values/strings.xml)).
- Today's "Next period" row ([TodayScreen.kt](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/app/src/main/java/com/mangotini/willow/ui/TodayScreen.kt)): label "Next period", main value "in 9 days" / "tomorrow" / "today" / "9 days late", second line *"Estimate 3 Jan – 7 Jan"*.
- Calendar: one predicted period is drawn as the main mark, with the wider range in lighter colours; strings *"Next predicted periods"* and *"Estimate %1$s · ovulation around %2$s"*.
- Reason and certainty: *"Based on your last 6 cycles, averaging 29 days."*, *"Based on cycles that vary"*, *"History is too irregular to predict well"*, and *"Today is past the middle estimate. That is common when cycles vary. A new period starts when you log it."*

So the range exists, but the first thing a user reads is still a single predicted date. That matches Mango's point.

### 5.2 What each rival says

**Luteal** ([strings.xml](https://github.com/JoeriKaiser/luteal/blob/main/app/src/main/res/values/strings.xml))

- Range first, no date headline: *"Next period — Between %1$s and %2$s"*.
- Basis beside it: *"Range estimated from %1$d recorded cycle interval(s)."* and *"This estimate is based only on your recorded history and may change."*
- Labels: *"Recorded"* and *"Estimated"* are separate labels. Phase text says *"Estimated phase today: %1$s"* or *"Recorded phase today: %1$s"*; *"Established from the cycle start or bleeding you recorded."* versus *"Derived from the estimated range of your next period. The transition can vary."*
- Too irregular: *"Your history varies beyond what the current calculation can place usefully."* and *"At least two cycle starts are needed to estimate this phase."*
- Ovulation caution: *"Calendar dates alone cannot confirm ovulation. The transition shown remains a low-confidence estimate."*
- README rule: *"what you recorded and what the app calculated are never presented as the same thing."*

**Ebb** ([app_en.arb](https://github.com/SuperDaveOrg/Ebb/blob/main/lib/l10n/app_en.arb), [predictor.dart](https://github.com/SuperDaveOrg/Ebb/blob/main/lib/domain/predictor.dart))

- Headline: *"Likely next"* with *"likely between {from} and {to}"*; calendar legend *"Likely start"*; calendar text *"Your next period is likely to start between {from} and {to}."*
- Confidence sentences follow: *"Based on your last 6 cycles."*, *"Based on 6 fairly consistent cycles."*, *"Based on 1 cycle so far, so it may be less accurate for now."*, *"Based on a typical 28-day cycle for now. This will get more accurate as you log."*, *"Nothing logged yet."*, *"Estimated from the last period logged, on {date}, so it may be less accurate than usual."*
- Irregular: *"Your cycles vary quite a bit, so this is a wide estimate rather than a firm date."* The window is the centre plus or minus the recent variability, clamped to 1–14 days, so it widens with variation.
- Late: the estimate stays put and says how late; *"If a period is late, Ebb says how late. If nothing is logged for nearly two cycles, it assumes a period went unlogged, estimates from there, and says so."* (in-app help text). Same-day wording: *"Your period is expected today."*, *"Your period is expected tomorrow."*
- Recorded vs estimated on the calendar: *"Recorded"* / unlogged end is *"End not recorded"*; predicted marks are *"Likely start"*; and the roadmap says Ebb never auto-logs a predicted period as actual.

**Menstrudel** ([app_en.arb](https://github.com/J-shw/Menstrudel/blob/dev/app/lib/l10n/app_en.arb), [period_predictor.dart](https://github.com/J-shw/Menstrudel/blob/dev/app/lib/utils/period_predictor.dart))

- Single date and countdown only: *"Next period Est"*, *"Day"/"Days"*, *"Period due today"*, *"Period overdue by 1 day"*, *"Late"* / *"Your period is late."*
- Notifications: *"Your next period is estimated to start in {count} days."*; fertile window and ovulation are also *"estimated to start in {count} days"*.
- Not enough history: *"Log at least two periods to estimate next cycle."*
- The predictor is the plain average of valid cycle lengths and period durations. No range, no confidence sentence, no irregular note found.

**Mooneva** ([locales/en.json](https://github.com/aradar46/Mooneva-Cycle-Private-Period-Tracker/blob/main/locales/en.json))

- Single date: *"Expected in {{count}} days"*, *"Expected Today"*, *"Expected Tomorrow"*.
- Accuracy label: *"Low Accuracy: Predictions will improve after you log 3 full cycles."* and *"High Accuracy: Predictions are based on your personalized 3-cycle average."*
- Late: phase text *"Period is late"* — *"Your period has not started by the predicted date."* and *"The estimate stays visible but shifts as the app waits for you to log a start date."*
- Disclaimer: *"Predictions are estimates based on your past cycles."* There is an "ignore averages" option described as *"For irregular cycles (stress, illness, etc.)"*, but no range sentence was found.

**Lunabelle** ([strings.xml](https://github.com/csoftware-arigpt/lunabelle/blob/main/app/src/main/res/values/strings.xml))

- Range on Today: *"Expected %1$s – %2$s"*, but notifications keep one date: *"Your period is predicted around %1$s"* and *"Ovulation is estimated around %1$s"*.
- Labels: *"Predicted period"*; *"Predictions are estimates based on your history, not measurements"*.
- Irregular / low confidence: *"Your recent cycles vary a lot, so predictions are less precise"*, *"Your cycle length varies by a week or more. Consider discussing with a clinician"*, *"Log at least three cycles for meaningful predictions"*, *"Cycle length out of typical range"* (under 21 or over 35 days).
- Late: *"Your period is later than predicted. Cycles naturally vary"*; *"Registered as a delay — forecast recalculated"*.
- The README says predictions use a skip-aware Bayesian model with recency weighting and symptothermal refinement (LH tests, BBT, cervical mucus).

**Lunara** ([strings.xml](https://github.com/eliasbruno124-dev/Lunara/blob/main/apps/android/app/src/main/res/values-en/strings.xml), [ALGORITHM.md](https://github.com/eliasbruno124-dev/Lunara/blob/main/ALGORITHM.md), [SETUP.md](https://github.com/eliasbruno124-dev/Lunara/blob/main/docs/SETUP.md))

- Range first, labelled as a start window: *"In %1$d to %2$d days."*, *"Could start today, the last day of the estimate."*. The legend says *"Recorded period"* (filled) versus *"Expected period (estimate)"* (hatched). Day labels: *"Period recorded"*, *"Period assumed, end not recorded"*, *"Expected period (estimate)"*, *"Fertile window (rough estimate)"*.
- Basis sentence under the dates: *"Based on %1$d cycles of %2$d to %3$d days."*, *"Based on one cycle of %2$s days."*, *"Based on the usual cycle length that was entered."*, *"With three cycles the range can get narrower."*, *"The range is wide because the cycles differed in length."*
- Too irregular (refusal): *"Your recent cycles lasted %1$d to %2$d days. A range of more than four weeks would not tell you anything."* and *"The cycles differ too much for a useful estimate."* The algorithm returns no dates when the half-width exceeds 14 days or the window would start before the last recorded period; the app then says *"Your cycles vary too much for a useful estimate yet."*
- Late / stale: *"The estimated dates have passed. Lunara recalculates once you record the start."* and *"Estimates come from the entries and can be wrong. Lunara is not a medical device and not a contraceptive."*
- Confidence is internal (LOW/MEDIUM/HIGH) with explicit rules; the user sees the range width and the basis sentence rather than a badge.

**Cycle Care** ([CycleCareApp.kt](https://github.com/himu-gupta/Cycle-Care/blob/main/app/src/main/java/com/himu/cyclecare/ui/CycleCareApp.kt), [CyclePredictionEngine.kt](https://github.com/himu-gupta/Cycle-Care/blob/main/app/src/main/java/com/himu/cyclecare/domain/CyclePredictionEngine.kt))

- Single date: *"Expected {date} · Add a new start date when it arrives"*, *"Estimated {date}"*, *"Estimated ovulation {date}"*, *"Period expected today"*, *"Period may be N days late"*.
- Basis: *"Using your 28-day starting estimate until more history is available."*, *"Predictions begin with a 28-day estimate and adapt after at least two completed cycle intervals."*, *"Estimated from recorded dates"*, calendar items *"Recorded period"* and *"Estimated period"*.
- Irregular: *"A recent recorded cycle was outside 24–38 days. If this persists or concerns you, discuss the history with a clinician."*
- Overdue: *"The expected date has passed, so later cycles are not projected until a new period is recorded."* No range.

### 5.3 Comparison

| Question | Willow 1.5.3 | Luteal | Ebb | Menstrudel | Mooneva | Lunabelle | Lunara | Cycle Care |
|---|---|---|---|---|---|---|---|---|
| Range instead of one date? | Range shown second; headline is one date | Yes, headline is the range | Yes, headline is the range | No | No | Range on Today; one date in notifications | Yes, headline is the range | No |
| Says what the range is based on? | Yes ("Based on your last 6 cycles, averaging 29 days") | Yes ("Range estimated from N recorded cycle intervals") | Yes (confidence sentence) | No | Accuracy level only | Low-confidence message only | Yes ("Based on 6 cycles of 27 to 29 days") | Partly ("Using your 28-day starting estimate") |
| What it says when cycles are irregular | "History is too irregular to predict well" + still shows dates | "Your history varies beyond what the current calculation can place usefully" | "wide estimate rather than a firm date" (wider window) | Nothing | "ignore averages" option | "predictions are less precise", "varies by a week or more" | Refuses the range, says why, returns no dates | "outside 24–38 days" note, still shows one date |
| Logged facts vs estimates labelled? | Legend "Predicted"/"Estimate range"; label "Recorded" not used | Yes, "Recorded" / "Estimated" labels everywhere | "Likely start", "Recorded", "End not recorded" | No explicit label found | "Expected" wording | "Predicted period" | "Recorded period" vs "Expected period (estimate)" | "Recorded period" vs "Estimated period" |
| Late period wording | "9 days late", "Period is late" | "The estimated range has passed without a new recorded cycle start" | "says how late"; after nearly two cycles assumes a missed log and says so | "Late", "Period overdue by N days" | "Period is late" phase text | "later than predicted. Cycles naturally vary" | "The estimated dates have passed. Lunara recalculates once you record the start." | "Period may be N days late"; stops projecting |

### 5.4 Which approach is best for Willow

Willow already has the pieces (range, reason, certainty, irregular note, recorded data). It only needs the **order and labels** changed so the estimate cannot be read as a fact:

1. **Lead with the range.** Use Ebb's sentence shape: *"Your next period is likely between {first} and {last}."* Put the countdown or single date lower, or drop it from the ring. Keep *"Period is late"* only as a note below the range.
2. **Use Luteal's two labels everywhere.** "Recorded" for anything the user logged; "Estimated" for anything calculated. On the calendar, draw the whole window as the estimate and avoid a solid predicted period that looks like a logged one.
3. **Say the basis in one short sentence, next to the range.** Ebb's *"Based on your last 6 cycles"* and Lunara's *"Based on 6 cycles of 27 to 29 days"* are the clearest of the seven. Willow's reason line is already close.
4. **Add Lunara's refusal.** When the window would be very wide (for example more than four weeks) or the history is too irregular, show no range and say why. This is stronger than Willow's current *"History is too irregular to predict well"* while still displaying dates.
5. **Keep Ebb's rule:** never turn a predicted day into a logged day.
6. **Use one date only where it is a countdown, not a forecast.** Ebb's *"Your period is expected today"* on the day is fine because the range has already been shown.

Recommended wording set for Willow to consider (not final copy):

- *"Your next period is likely between Tue 6 Jan and Sat 10 Jan."*
- *"Based on your last 6 cycles, 27 to 31 days."*
- *"Estimated. This can change; Willow is not contraception."*
- *"Your cycles vary too much for a useful estimate yet. Log a few more cycles."*
- *"Period is late. The estimate has passed; a new period starts when you log it."*

This keeps Willow's own voice and blends the strongest parts of Ebb, Luteal and Lunara.
---

## 6. Question 2: Partner sharing with no servers

Mango wants partner sharing with nothing hosted by Willow or anyone else. This section lists the ways to do that phone to phone, what each needs, and the trade-offs. It is not a build plan.

### 6.1 What the rivals show

- **Luteal Duo** is a real live partner view with per-field grants, support requests and revocation, but it runs over E2EE sync through the folicular service (hosted by Luteal by default, or self-hosted). The app says plainly that Duo needs an encrypted sync account so updates can reach the partner. Self-hosting still means a server, just yours.
- **Lunara** has a partner view with switches per field, pause sharing, tips and questions. It only works when both people connect to a Lunara server (Docker on a home server, Raspberry Pi or rented host). Standalone mode has no partner feature.
- **Ebb** has no partner view, but it has the only serverless phone-to-phone sharing found: a backup is gzipped, split into a short series of QR codes (Base45), shown on one phone and scanned by the other. Ebb's roadmap says period dates alone are a few hundred bytes, two years with daily notes is about 3 codes, and the camera is requested only while receiving. Ebb rejected local-network sync because Android needs the `INTERNET` permission for any socket, even on your own Wi-Fi ([roadmap](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/roadmap.md)).
- **Mooneva** plans opt-in zero-knowledge cross-device sync with QR pairing and ECDH key exchange, but it is not built and it still needs a server for the blobs.

So: no open-source rival offers live partner sharing with no server. The realistic no-server option is a **snapshot share card**.

### 6.2 The options

#### A. Encrypted share card, sent through the Android share sheet

**How it works:** Willow builds a small file (or text block) holding only what the user chose to share: for example the next-period range, the cycle day, or the last period start. It is encrypted on the phone with a passphrase (Willow already has PBKDF2-HMAC-SHA256 and AES-256-GCM for backups) or with a one-time key. The user taps Share, and Android shows the share sheet ([Android docs](https://developer.android.com/training/sharing/send)). The partner opens it in Willow's "Partner" screen, which imports the card.

**What it needs:** no new permission on the sending phone if it uses the share sheet with a `FileProvider`. On the partner's phone, a Willow partner-import screen that accepts the card. Delivery can be anything the user has: a messaging app, email, USB, local file, or **Quick Share**. Quick Share works offline by finding the phone over Bluetooth and then sending over local Wi-Fi; it does not need a Wi-Fi network or mobile data ([Android Quick Share](https://www.android.com/quick-share/with-android)).

**Trade-offs:**

- Snapshot only. The partner sees what was true when the card was made. A new card is needed for an update.
- If the user sends the card through an online messaging app, a copy sits on that service. Encryption with a passphrase shared separately (or a key in a QR code) protects the contents. Willow's existing backup encryption is a good model.
- No account, no pairing state, no revocation list. To stop sharing, stop sending.
- Easy to explain: it looks like sharing a file.

#### B. QR code shown on one phone, scanned by the partner

**How it works:** like Ebb. The sharing phone shows one or more QR codes; the partner's phone scans them with the camera. A whole history can be split into a few codes; a small partner card (range + cycle day + last period start) easily fits in one code.

**What it needs:** `CAMERA` on the scanning phone only, requested when the partner taps Scan. No internet, no Wi-Fi, no Bluetooth, no location. Ebb proves this works on Android with an open-source scanner and no Play services.

**Trade-offs:**

- Most private transport: the data goes only from screen to camera.
- Partner must be physically present. Good for a couple at home; useless across distance.
- One-time key exchange can happen in the same QR (or the first code) so the card itself can be encrypted.
- Screen brightness, cracked screens and cameras can make scanning fiddly; multiple codes need an order indicator and a checksum (Ebb scans them in any order).

#### C. Direct device-to-device over the local network (Wi-Fi Direct or LAN)

**How it works:** both phones run Willow and transfer the partner card directly. Wi-Fi Direct (Wi-Fi P2P) connects two devices without a router ([Android Wi-Fi Direct docs](https://developer.android.com/develop/connectivity/wifi/wifip2p)). Apps can also talk over a shared Wi-Fi network.

**What it needs:** Wi-Fi Direct needs `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`, `CHANGE_NETWORK_STATE`, `INTERNET`, `ACCESS_NETWORK_STATE` and, on Android 13+, `NEARBY_WIFI_DEVICES` (plus location mode for discovery on older targets) per the Android docs. The phone-to-phone socket also needs `INTERNET`. Willow already declares `INTERNET` for its updater, so the permission cost is lower for Willow than for Ebb, but "Works with Wi-Fi on" replaces "Works with nothing".

**Trade-offs:**

- Can feel live while both phones are open on the same Wi-Fi or Wi-Fi Direct link: the user taps "Update partner" and the partner's phone refreshes. It is still not live when the phones are apart.
- More moving parts: discovery UI, pairing code, Wi-Fi/Location prompts, OEM differences, battery.
- A shared home Wi-Fi is still a local network, not a server. Nothing leaves the house.
- Security must be designed in: pair with a short code or QR key, encrypt the payload, authenticate both sides.

#### D. Bluetooth or Nearby Connections

**How it works:** Nearby Connections (part of Google Play services) finds and connects nearby devices and transfers data encrypted, with no network ([overview](https://developers.google.com/nearby/connections/overview)). Bluetooth RFCOMM can also carry a few kilobytes.

**What it needs:** Nearby Connections needs Google Play services plus Bluetooth/Wi-Fi/Location permissions ([get started](https://developers.google.com/nearby/connections/android/get-started)). Bluetooth needs `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` or `BLUETOOTH_ADVERTISE` on Android 12+.

**Trade-offs:** adds a Play services dependency (Mooneva, Ebb and Lunabelle avoid Play services completely; Willow uses none today apart from Health Connect). Bluetooth alone is slow and pairing-heavy for a tiny card. Nearby is the smoothest "live while together" transport but the heaviest dependency.

#### E. NFC

**How it works:** tap phones to share.

**What it needs and why it fails today:** Android Beam, the old NFC tap-to-share, was deprecated in Android 10 and its APIs are removed; the reference marks `NfcAdapter.CreateBeamUrisCallback` and the related callbacks as removed ([NfcAdapter reference](https://developer.android.com/reference/android/nfc/NfcAdapter)). NFC tags can carry a small payload (a key or a short link), and a phone can emulate a tag, but plain phone-to-phone tap sharing is not a general Android feature any more.

**Trade-offs:** NFC is only realistic as a **bootstrap** for another option (for example, tap to exchange the encryption key, then share by Quick Share or QR). Not worth building as the main path.

#### F. File on a USB stick or SD card

Works, but it is the same encrypted share card as option A with a slower transport. Mention only as a fallback.

### 6.3 How the options compare

| Option | Extra permissions | Works apart? | Updates | Privacy | Lost or stolen phone | Practical in Willow today? |
|---|---|---|---|---|---|---|
| A. Encrypted share card via share sheet | None (FileProvider) | Yes, through any messaging or Quick Share | Snapshot | Depends on transport; content encrypted | No remote wipe; old cards stay with the partner; stop sending | **Most practical.** Reuses existing AES-GCM backup code and share sheet |
| B. QR card | CAMERA on scanner | No, must meet | Snapshot per scan | Highest: screen to camera, no third party | Same as A; partner keeps the last card | **Very practical.** One new screen and a scanner; small payload fits one code |
| C. Wi-Fi Direct / local network | INTERNET, network, Wi-Fi, NEARBY_WIFI_DEVICES, location mode | No, must be together on same Wi-Fi or direct link | Near-live while connected | Good if paired and encrypted; local network only | No remote wipe | Possible; most work and most support risk |
| D. Nearby Connections / Bluetooth | Play services + Bluetooth/Wi-Fi/location | No, nearby | Near-live while connected | Good | No remote wipe | Adds Play services; less attractive |
| E. NFC | NFC | No, tap | Snapshot or key only | Good | No remote wipe | Not as the main path; Beam is gone |

### 6.4 What to decide about privacy and loss

- **Selective sharing:** share only the fields the user switches on. Luteal's per-field grants and Lunara's switches are the reference. The default should be the smallest: next-period range only, as Lunara does.
- **Pairing:** a one-time key shown as a QR code or a short word/code pair. The card is encrypted with that key so the transport (chat app, email, Quick Share) never sees the contents. The passphrase must be shared through a different channel than the card.
- **Clear labels on the partner's phone:** a read-only view marked with who sent it and when ("Shared from Sam's phone on 23 Dec"). Ebb does this for group copies.
- **Live versus snapshot:** Willow cannot do live updates with no server. A "live" feel is possible only while both phones are open on the same local network (option C) or by re-sending a card. State this plainly in the UI so the partner does not expect real-time changes.
- **Lost phone:** with no server there is no remote revoke. The partner keeps the last card they received. Mitigations: cards carry an expiry (say 30 days) and the partner app greys out an expired card; a new key is issued after a lost phone; the user can stop sending. The phone owner's own history is a separate problem: if it was not backed up, it is lost with the phone.
- **Partner's lost phone:** the card sits inside Willow on the partner's phone; Willow's app lock (and database encryption, which Willow does not have) would matter more here. With option B nothing is stored on the sending phone.
- **No new server claim:** options A, B, E and F keep Willow's current promise: nothing is hosted by Willow. Option C keeps everything in the home or between two phones, but still uses sockets and `INTERNET`, so the "no server" claim needs careful wording.
- **iPhone partner?** All the rivals here are Android-first except Menstrudel (iOS and Android) and Mooneva (iOS). If the partner has an iPhone, a QR or an encrypted file will not open in a Willow app because Willow has no iOS build. A simple web page or a text summary could cover that case, or leave iPhone partners out of scope for now.

### 6.5 Practical recommendation (for Mango to choose)

1. **Start with the encrypted share card sent through the Android share sheet** (option A), plus **a QR code for the same small card** (option B) for when the couple is together. Together they cover distance and proximity, need no server, need no internet, and reuse Willow's existing encryption and share sheet. The card is a snapshot. This is the least new risk and the most honest fit with "nothing hosted".
2. **Only add Wi-Fi Direct** (option C) if "live while together" is a must. It is the only way to refresh without re-sending, and it costs network/Wi-Fi/location permissions and a pairing UI.
3. **Do not build NFC or Nearby Connections** as the main path.
---

## 7. What Willow has that none of these do

Some features exist in one or two rivals; none of the seven matches all of these together:

- **Offline health library and rule-based guide.** Eleven short articles with cited public health sources (NHS, WHO, ACOG, NICE) and four fixed question flows (late period, heavy bleeding, irregular cycle, bad pain). No rival here bundles a health library plus guided triage; Mooneva has phase explanations and home-care text is only in Cycle Care, and that is small.
- **Five life-stage modes that keep one set of logs.** Track my cycle, Trying to conceive, Contraception reminder only, Pregnancy (week, trimester, due date, antenatal appointment), and Perimenopause & menopause. Mooneva has modes and pregnancy logging; Lunara has special phases; none has the full set plus perimenopause signs.
- **Health Connect round trip** (flow, spotting, discharge, ovulation test, sex, temperature incl. evening reading, weight, water, sleep, exercise). None of the seven mentions Health Connect.
- **Clinician summary and one-page clinic PDF built on the phone**, with a date range and a notes toggle. Luteal has a clinical PDF/HTML report; Mooneva has a PDF for any date range. Willow's is tied to Cycles/Patterns and the Clinician summary screen.
- **In-app updater.** None of the seven has one; all rely on F-Droid, a store or downloading a new APK.
- **Encrypted scheduled local backups with a passphrase and a keystore-sealed schedule key**, newest three kept, plus share-a-copy. Lunara has encrypted manual backups; Luteal and Ebb have JSON export.
- **Identity and inclusive wording settings** (pronouns, hide gendered words, who is tracking) and **Simple mode**. Not found in any rival.
- **Reminders with quiet hours, backup reminder, appointment reminder, and a one-tap Silence all.** Mooneva and Menstrudel have many reminder types; quiet hours were not found.
- **12 translated languages including the health articles and guide flows**, with an in-app language picker. Mooneva has 14 languages, Menstrudel 12, but not the same content translated.
- **CSV import mapping screen for Flo, Clue, Apple Health and Google Health History files** (with the caveat in section 4 about real export formats). Mooneva names drip, Flo, Clue and SimpleInnovation imports; the others only import their own backups.

## 8. What they have that Willow lacks

| Gap for Willow | Who has it | Detail |
|---|---|---|
| Partner sharing | Luteal, Lunara | Both need a server (hosted or self-hosted). The no-server version is the share card in section 6. |
| Phone-to-phone transfer with no server | Ebb | QR series, any order, camera only on the receiving phone; also used for handover and group copies. |
| Truly zero-internet permission list | Ebb, Lunabelle, Mooneva | Willow keeps `INTERNET` for the GitHub updater (and Health Connect). A "no internet" privacy claim would need the updater to move out of the app or to be optional in a separate build. |
| Encrypted database at rest | Lunabelle (SQLCipher), Mooneva (PBKDF2 + AES-GCM), Lunara (encrypted entries) | Willow's database is not encrypted; only backups are. |
| Screenshot and recents blocking | Luteal (`FLAG_SECURE`) | Willow has no `FLAG_SECURE`; the earlier market review flagged the same gap. |
| Disguise mode and kid mode | Mooneva | Icon/name disguise, and hiding sex and libido everywhere including the report. Ebb argues against this posture in its [privacy doc](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/privacy.md); Luteal and Willow treat it as an option. |
| Custom symptoms and moods | Mooneva | Add your own; shown in trends and reports. |
| Pill packs, adherence, LARC renewal, hygiene reminders, sex log, Wear OS, iOS | Menstrudel | The widest "beyond periods" feature set; also on the App Store. |
| Multiple people on one phone and groups | Ebb | Profile switcher, per-person reminders, read-only shared copies, group view. |
| Documented open backup format plus JSON import with preview (merge or replace) | Ebb, Luteal | Ebb's format is fully documented in [backup-format.md](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/backup-format.md). Willow has JSON backup/restore but no user-facing import of another Willow file with conflict choice beyond restore. |
| Refusal to show a forecast when cycles vary too much | Lunara | Range withheld with a reason; Willow still shows dates. |
| Import from drip, Flo, Clue and SimpleInnovation | Mooneva | README names them; the importer itself was not read. |
| Jalaali (Persian) calendar, RTL Persian, Arabic | Mooneva | Willow has Arabic RTL but not the Persian calendar. |
| Menstrual blood-loss estimate timer (Mooneva Lab) | Mooneva | Experimental, off by default, English-only at first. |
| Per-field partner controls and support requests | Luteal Duo | The most developed sharing UX, but server-based. |
| Daily tips and "wishes" for the partner | Lunara | Partner view includes small everyday suggestions. |
| Symptothermal inputs used in prediction | Lunabelle | LH tests, BBT, cervical mucus feed the model. Ebb records BBT and mucus but never interprets them. |
| Home-care guidance and safety-gated OTC medicine info | Cycle Care | Small, and the app has no licence and no releases. |

## 9. What could not be checked

- No app was installed or run. All behaviour comes from source, string files and docs.
- Play Store and App Store listings for Menstrudel and Mooneva were not opened; their current store version and any store-specific policies are unchecked.
- Luteal's hosted folicular service and self-hosting were not tested; the sync details come from its README, roadmap and strings.
- Lunabelle's JSON export encryption status was not verified; the README says "JSON export/import" and the strings say "Export backup (JSON)".
- Lunara's PWA and server were not run.
- Cycle Care has no licence file and no release; the feature list is from its README and Kotlin source only.
- Feature absence is "not found in the files read", not proof. For example, a hidden setting could exist in code I did not open.
- The Android permission and transport notes for section 6 come from Android developer docs and vendor pages; they were not tested on a phone.

## 10. Top three things worth copying

1. **Range-first wording with Recorded/Estimated labels** (Ebb's *"likely between …"* sentence and confidence line; Luteal's *"Recorded"* / *"Estimated"*; Lunara's refusal when the range is too wide). Willow has the data; this is mostly copy, ordering and a calendar drawing change.
2. **Serverless phone-to-phone share** from Ebb: the QR series for a snapshot transfer with no network and camera-only on the receiver. Willow can reuse the idea for a small encrypted **partner share card** (QR for together, share sheet for apart) and for moving data to a new phone.
3. **A documented, readable backup format** (Ebb's [backup-format.md](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/backup-format.md)) so JSON backups and share cards can be checked, versioned and read by other tools; Luteal's import preview with merge or replace is the matching UX.

Honourable mentions: Luteal's `FLAG_SECURE`, Mooneva's custom symptoms and disguise/kid modes, Menstrudel's pill and LARC tracking.

## 11. What Mango must decide

1. **Partner sharing shape:** snapshot share card only, or add "near-live while on the same Wi-Fi" with Wi-Fi Direct? Which fields are shared by default (I suggest next-period range only)? QR, share sheet, or both? Is an iPhone partner in scope?
2. **Prediction headline:** change Today and the ring to lead with the range, and add Lunara-style refusal when the window is too wide? If yes, how wide is "too wide" for Willow (for example more than four weeks)?
3. **`INTERNET` permission:** keep the in-app GitHub updater (with INTERNET) and accept that Willow cannot claim "no internet permission", or move updates to F-Droid/Obtainium so the app can drop INTERNET entirely? Ebb, Lunabelle and Mooneva have already chosen the stricter path.
4. **What to copy next:** range wording is the smallest change with the widest reach; the partner share card is the feature Mango is keen on; database encryption, `FLAG_SECURE` and the import gap are separate decisions.
5. **Import wording:** the current README claims Flo, Clue and Apple Health import, which only works after the file is converted to CSV. Decide whether to fix the wording or build real importers (Mooneva names Flo, Clue and drip).

## 12. Sources

**Willow 1.5.3:** [repo](https://github.com/dirtymangotini-byte/willow-period-tracker/tree/v1.5.3) · [README](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/README.md) · [TodayScreen.kt](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/app/src/main/java/com/mangotini/willow/ui/TodayScreen.kt) · [CyclePredictor.kt](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/app/src/main/java/com/mangotini/willow/domain/CyclePredictor.kt) · [strings.xml](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/app/src/main/res/values/strings.xml) · [AndroidManifest.xml](https://github.com/dirtymangotini-byte/willow-period-tracker/blob/v1.5.3/app/src/main/AndroidManifest.xml)

**Luteal:** [repo](https://github.com/JoeriKaiser/luteal) · [README](https://github.com/JoeriKaiser/luteal/blob/main/README.md) · [strings.xml](https://github.com/JoeriKaiser/luteal/blob/main/app/src/main/res/values/strings.xml) · [manifest](https://github.com/JoeriKaiser/luteal/blob/main/app/src/main/AndroidManifest.xml) · [ROADMAP.md](https://github.com/JoeriKaiser/luteal/blob/main/docs/product/ROADMAP.md) · [F-Droid](https://f-droid.org/packages/fr.luteal.app/) · [v2.0.0](https://github.com/JoeriKaiser/luteal/releases/tag/v2.0.0) · [folicular](https://github.com/JoeriKaiser/folicular)

**Ebb:** [repo](https://github.com/SuperDaveOrg/Ebb) · [README](https://github.com/SuperDaveOrg/Ebb/blob/main/README.md) · [privacy.md](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/privacy.md) · [roadmap.md](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/roadmap.md) · [backup-format.md](https://github.com/SuperDaveOrg/Ebb/blob/main/docs/backup-format.md) · [app_en.arb](https://github.com/SuperDaveOrg/Ebb/blob/main/lib/l10n/app_en.arb) · [predictor.dart](https://github.com/SuperDaveOrg/Ebb/blob/main/lib/domain/predictor.dart) · [F-Droid](https://f-droid.org/packages/com.superdavelab.ebb/) · [v0.8.0](https://github.com/SuperDaveOrg/Ebb/releases/tag/v0.8.0)

**Menstrudel:** [repo](https://github.com/J-shw/Menstrudel) · [README](https://github.com/J-shw/Menstrudel/blob/dev/README.md) · [app_en.arb](https://github.com/J-shw/Menstrudel/blob/dev/app/lib/l10n/app_en.arb) · [period_predictor.dart](https://github.com/J-shw/Menstrudel/blob/dev/app/lib/utils/period_predictor.dart) · [manifest](https://github.com/J-shw/Menstrudel/blob/dev/app/android/app/src/main/AndroidManifest.xml) · [v4.2.6](https://github.com/J-shw/Menstrudel/releases/tag/v4.2.6)

**Mooneva:** [repo](https://github.com/aradar46/Mooneva-Cycle-Private-Period-Tracker) · [README](https://github.com/aradar46/Mooneva-Cycle-Private-Period-Tracker/blob/main/README.md) · [en.json](https://github.com/aradar46/Mooneva-Cycle-Private-Period-Tracker/blob/main/locales/en.json) · [F-Droid](https://f-droid.org/packages/com.mooneva.app/)

**Lunabelle:** [repo](https://github.com/csoftware-arigpt/lunabelle) · [README](https://github.com/csoftware-arigpt/lunabelle/blob/main/README.md) · [strings.xml](https://github.com/csoftware-arigpt/lunabelle/blob/main/app/src/main/res/values/strings.xml) · [PassphraseManager.kt](https://github.com/csoftware-arigpt/lunabelle/blob/main/app/src/main/java/com/cycletracker/app/data/crypto/PassphraseManager.kt) · [manifest](https://github.com/csoftware-arigpt/lunabelle/blob/main/app/src/main/AndroidManifest.xml) · [v0.1.0](https://github.com/csoftware-arigpt/lunabelle/releases/tag/v0.1.0)

**Lunara:** [repo](https://github.com/eliasbruno124-dev/Lunara) · [README](https://github.com/eliasbruno124-dev/Lunara/blob/main/README.md) · [ALGORITHM.md](https://github.com/eliasbruno124-dev/Lunara/blob/main/ALGORITHM.md) · [SETUP.md](https://github.com/eliasbruno124-dev/Lunara/blob/main/docs/SETUP.md) · [strings.xml](https://github.com/eliasbruno124-dev/Lunara/blob/main/apps/android/app/src/main/res/values-en/strings.xml) · [manifest](https://github.com/eliasbruno124-dev/Lunara/blob/main/apps/android/app/src/main/AndroidManifest.xml) · [v1.7.0](https://github.com/eliasbruno124-dev/Lunara/releases/tag/v1.7.0)

**Cycle Care:** [repo](https://github.com/himu-gupta/Cycle-Care) · [README](https://github.com/himu-gupta/Cycle-Care/blob/main/README.md) · [CyclePredictionEngine.kt](https://github.com/himu-gupta/Cycle-Care/blob/main/app/src/main/java/com/himu/cyclecare/domain/CyclePredictionEngine.kt) · [CycleCareApp.kt](https://github.com/himu-gupta/Cycle-Care/blob/main/app/src/main/java/com/himu/cyclecare/ui/CycleCareApp.kt) · [manifest](https://github.com/himu-gupta/Cycle-Care/blob/main/app/src/main/AndroidManifest.xml)

**Android transport docs:** [Send data to other apps (Sharesheet)](https://developer.android.com/training/sharing/send) · [Wi-Fi Direct](https://developer.android.com/develop/connectivity/wifi/wifip2p) · [NFC overview](https://developer.android.com/develop/connectivity/nfc) · [NfcAdapter reference (Beam callbacks removed)](https://developer.android.com/reference/android/nfc/NfcAdapter) · [Nearby Connections overview](https://developers.google.com/nearby/connections/overview) · [Nearby Connections get started](https://developers.google.com/nearby/connections/android/get-started) · [Quick Share on Android](https://www.android.com/quick-share/with-android)
