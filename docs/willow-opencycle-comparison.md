# Willow and Opencycle: a deep comparison

**Research for Mango · 2 January 2027**

- **Opencycle** (formerly Lunara): <https://github.com/Blueturboguy07/lunara>, cloned at commit `9740068` (30 December 2026, v0.2.12, build 12), AGPL-3.0.
- **Willow**: `dirtymangotini-byte/willow-period-tracker`, `main` at `48757ba5` (2.0.2, build 17), GPL-3.0.

Research only. No app code changed. No code, text, art, tests or data was copied from Opencycle. AGPL-3.0 and GPL-3.0 do not allow casual code sharing both ways; everything below is an idea to reimplement in Willow's own Kotlin and words.

## How I checked

I read Opencycle's README whole, its docs (`docs/FEATURE_PARITY.md`, `CURRENT_PROGRESS_AND_ROADMAP.md`, `RESEARCH.md`, `NATIVE_ARCHITECTURE.md`, `BEYOND_SCREEN_GAP_AUDIT.md`, `docs/appstore/opencycle-listing.md`) and its code: engines, schema, taxonomy, backup/encryption, AI payload and consent, reminders, workers, native bridges, screens, styles, tests and workflows. For Willow I read the README, docs, manifest, `CyclePredictor.kt`, `ForecastWording.kt`, the test tree and `docs/fdroid.md` at `origin/main`.

**Not checked:** I did not install or run either app, did not run Opencycle's `pnpm test`, did not measure speed, memory or battery, and did not use an iPhone. App sizes come from the published release assets.

**Docs vs code:** Opencycle's docs are partly stale. `FEATURE_PARITY.md` and the roadmap (26 July 2026) say "151 tests"; the tree at `9740068` has 41 test files and about 367 `it()`/`test()` calls. The docs call contraception/medication regimens missing; a model exists (`app/src/db/medicationPlans.ts`) but no screen uses it. The docs mention Ollama; I found no Ollama code. The README is current. Willow's README says 386 tests; `git grep` at `origin/main` finds 401 `@Test` in `app/src/test` and 3 in `app/src/androidTest`.

## Short answer

**Willow leads on privacy, accessibility, languages, import, PDF, Health Connect write-back, honest refusal of weak forecasts and turnkey backups.** It is the better app today for one private Android app with no account, no network and no server.

**Opencycle leads on prediction method, goal-mode depth, onboarding, the AI companion's privacy design, platform reach (iOS and web), app size, and doc depth.** It is more ambitious but not release-ready by its own documents: the main database is unencrypted, releases require a publik sign-in before onboarding, and two engines (safety triage, medication plans) are tested code with no screen.

| Area | Ahead |
|---|---|
| Feature breadth | **Opencycle**, narrowly |
| Prediction engine | **Opencycle** (method); **Willow** (refusal policy) |
| Privacy and security | **Willow**, clearly |
| AI | **Opencycle** (has one, well designed); Willow has none |
| Backup, restore, sync, partner sharing | **Opencycle** off-phone restore; **Willow** scheduled backup; neither has sync or partner sharing |
| Platforms | **Opencycle** |
| Import and export | **Willow**, clearly |
| Onboarding, navigation, calendar UX | **Opencycle** onboarding and Today actions; **Willow** calendar and settings |
| Themes and accessibility | **Willow**; neither has dark mode |
| Offline, size, performance | **Opencycle** size; **Willow** offline and independence. Speed not measured |
| Licence and distribution | **Willow** independence; **Opencycle** iOS reach |
| Engineering quality | Tied; **Willow** more tests and on-device CI; **Opencycle** deeper docs |
| Roadmap | **Opencycle** plans more; Willow lacks parts of it |

---

## 1. Features

Sources: Opencycle `app/src/db/schema.ts`, `db/taxonomy.ts`, `engine/*.ts`, `screens/*.tsx`; Willow README and `domain/*.kt`.

| Aspect | Opencycle 0.2.12 | Willow 2.0.2 | Ahead |
|---|---|---|---|
| Flow | Light, medium, heavy, clots | Spotting, light, medium, heavy | **Opencycle** (clots) |
| Symptoms | 32 fixed symptoms, optional severity and routine impact per symptom; chooses tracking areas | 13 built-in symptoms in groups, severity only for pain/headache/tenderness; custom symptoms and moods with colour and icon | **Opencycle** detail; **Willow** custom entries |
| Mood | 14 moods | 8 moods + custom moods | **Opencycle** |
| Discharge | 9 states | 3 states, TTC mode only | **Opencycle** |
| Intimacy and drive | 12 events incl. oral, anal, masturbation, toys, orgasm, desire levels | Protected/unprotected/solo + free note, TTC mode only | **Opencycle** |
| Measurements | BBT, weight, water, sleep, steps, notes; OPK positive/negative; 4 pregnancy-test results | BBT (plus evening reading), weight, water, temperature, ovulation test, sleep hours, exercise; no steps field | Split |
| Other logs | Digestion (8), activity (10), lifestyle (11), sleep (8), contraception (9), care/medication (11) events; per-symptom notes | Sleep/movement, cravings, pain, skin/digestion/libido, medication, perimenopause signs, custom entries | **Opencycle** breadth |
| Daily log model | One record per day with explicit **complete check-in** marker; unlogged or partial days never counted as symptom-free in analysis | Day log with fields; auto period days; no complete-check-in marker | **Opencycle** |
| Goal modes | Cycle, TTC, pregnancy, perimenopause | Track cycle, TTC, contraception only, pregnancy, perimenopause & menopause (5 modes, shared logs) | **Willow** (contraception-only mode) |
| Fertility and ovulation | Six-day fertile window as a range; **qualitative** band ("higher-fertility estimate", "possible", "outside window"); no numeric chance of pregnancy by design (`engine/ttc.ts`); OPK "suggestive", BBT "retrospective" | Fertile window 5 days before ovulation plus ovulation day, with range and "not contraception" wording; no TTC fertility-band view; ovulation = cycle length − luteal phase | **Opencycle** |
| Pregnancy | Dating from clinician EDD, LMP, conception, IVF day-3 (+263) or day-5 (+261), with authority (clinician / ART / user) and provisional labels; week/day/trimester/days to go; one line per week; week guide, plan, FAQs (`engine/pregnancyDating.ts`, `content/pregnancyWeeks.ts`, `pregnancyGuide.ts`) | Week, day, trimester, days to go, short week note, due date from settings or LMP, pregnant date ranges; no dating-method picker, no IVF/conception, no week guide | **Opencycle** |
| Perimenopause | 28-day "tracking burden" score across 5 symptom domains (not a stage or likelihood), six-window timeline, month-over-month trend (needs ≥5 logged days in both windows), observations (cycle range ≥7 days, outside 21–35, 60-day gap, bleeding >7 days, no period start ≥90 days), relief notebook (`engine/perimenopause.ts`) | Irregularity card, most-logged signs, sign group, article; no burden score or trend | **Opencycle** |
| TTC tools | TTC overview: today's fertility band, test plan (expected-period marker or ovulation +14; never an invented "O+10 early test"), BBT-shift summary (3 readings ≥0.2 °C over the mean of the 4–6 before; 7 readings before looking), OPK summary, sex days in window, prenatal-vitamin days in last 14 | TTC mode offers discharge, ovulation test, sex fields; no TTC overview | **Opencycle** |
| Patterns and insights | Phase association (≥3 occurrences, ≥2 cycles, ≥35 % over baseline), cycle-day cluster (IQR ≤4 days, ≥3 cycles), co-occurrence (pair on at least half the less-frequent signal's days); confidence early/developing/established; "Why this appeared" text; symptoms-by-phase table with denominators; only complete check-ins (`engine/patterns.ts`) | Cycle insight cards (average, range, shortest/longest, variability, 6/12-cycle trend, symptom-to-phase, period outside range), Patterns charts, custom entries; no co-occurrence, clusters or evidence text | **Opencycle** |
| Reports | Cycle report (6 vs 12 cycles: median, average, range, least-squares slope; bleeding; coverage; symptom-phase; patterns; BBT/OPK series); doctor report with date-range presets and opt-in toggles for mood/mental health, sexual/intimacy, pregnancy and ovulation tests; print sheet (Android `PrintManager`, iOS `UIPrintInteractionController`, browser print) | One-page Clinic PDF built on the phone; CSV export; no include/exclude toggles | **Opencycle** controls; **Willow** one-tap PDF file |
| Contraception and medication | Dated plans: start/stop, on/off schedule, renewal interval, dose outcomes (taken/late/missed/next-day), plan-in-effect for past days — **model and tests only, no screen** (`db/medicationPlans.ts`; `FEATURE_PARITY.md` agrees); simple contraception events in the log | Pill pack with taken/skipped marks and streak; renewals for implant/IUD/injection/patch/ring with user date and 7-day reminder; hygiene reminders; simple contraception-taken field | **Willow** in practice |
| Offline health content | 10 articles in 6 categories, search, bookmarks (`content/articles.ts`, `screens/Insights.tsx`) | 11 articles with sources (NHS, WHO, ACOG, NICE), 4 rule-based guide flows, searchable Help, 12 languages | **Willow** |
| Safety routing | Deterministic engine: 10 rules, emergency/same-day/routine levels, sources (ACOG, NIMH), "no match does not mean safe" caveat (`engine/safety.ts`) — **not called from any screen** (grep; `FEATURE_PARITY.md`: Foundation) | 4 guide flows (late period, heavy bleeding, irregular cycle, bad pain) from Learn, plus red-flag content in articles | **Willow** in practice |

## 2. Prediction engine

Sources: Opencycle `engine/cycleForecast.ts`, `cycle.ts`, `predictionContext.ts`, `ttc.ts`, `lib/sharedForecast.ts`; Willow `domain/CyclePredictor.kt`, `ForecastWording.kt`.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Cycle-length estimate | Median of up to 6 completed cycles. Intervals under 15 or over 90 days excluded and shown as data-quality exclusions | Mean of up to 6 complete cycles after dropping lengths outside 20–45 days and gaps above 1.75 × median (likely missed logs) | **Opencycle** (median resists outliers) |
| Uncertainty and range | History-derived: 1.4826 × MAD and 80th-percentile residual, +2 days, clamped 2–14 (special rules for 1–2 cycles). Range = estimate ± uncertainty; methodology text | Range = shortest to longest recent kept cycle (±1 day minimum), or settings ±2 days before history. No statistical band | **Opencycle** |
| When it refuses | Never refuses for variability or short history; falls back to the user's typical length and widens (up to ±14). Withholds only when history is **stale** (>90 days since last period start) or the anchor expired | Refuses any single date when fewer than **3 complete cycles** are logged or recent cycle lengths vary by more than **9 days**; names the reason and what will help | **Willow** |
| "Late" status | Late starts only after the **upper** uncertainty bound passes; after the anchor expires (upper bound + 21 days) the forecast is withdrawn (`isForecastAnchorLive`) | Late as soon as today is past the single predicted start; stays late until a new period is logged; no expiry | **Opencycle** |
| Stale history | After 90 days without a period start, current-cycle figures and forecasts are withheld (`STALE_HISTORY_DAYS`); cycle day is null past 90 | Cycle day coerced to at least 1 and can count indefinitely; predictions stay anchored to the old start | **Opencycle** |
| Ovulation and fertile window | Ovulation window ≈ 10–16 days before the next-period window; fertile window range = ovulation window start −5 to ovulation window end | Ovulation = cycle length − luteal phase (default 14, allowed 10–16, ≥7 days after start); fertile = 5 days before to ovulation day; ranges from earliest/latest cycle | **Opencycle** (more conservative) |
| BBT and OPK in the forecast | Sustained BBT shift (3 consecutive readings ≥0.2 °C above the mean of the preceding 4–6, contiguous) is retrospective; with a median luteal length (9–18 days) it can anchor the next period. Positive OPK is "suggestive" evidence only. Both shown as evidence lines that do not confirm ovulation | BBT and OPK are logged and charted but do **not** feed the prediction | **Opencycle** |
| Profile context | Policy layer (`applyPredictionContext`): pregnancy suppresses all; hormonal contraception keeps the period forecast but hides ovulation, fertile window and chance; irregular +4 days, PCOS +5, perimenopause +6 (cap ±14), each with a reason | Pregnancy date ranges suppress predictions inside the range; contraception-only mode hides fertile window, ovulation and chance. Irregular/PCOS/perimenopause do not widen; irregular notes show, and wide histories are refused | **Opencycle** widening; **Willow** refusal |
| Wording | Range-first; "late estimate is not a diagnosis"; fertility estimates "must not be used as contraception"; evidence and methodology strings | Range-first: "Likely between X and Y", then "Most likely D"; reason line ("Based on your last 6 cycles…"), certainty label (settings / steady / variable / irregular); refusal sentence names the spread | **Willow** labels; both range-first |
| Pregnancy probability | No numeric chance by design (`engine/ttc.ts`); qualitative band only | LOW/MEDIUM/HIGH chance label in cycle mode (hidden in contraception-only mode) | **Opencycle** |
| One forecast everywhere | One shared forecast (`lib/sharedForecast.ts`) for Today, Calendar and the AI summary; a comment records that the two screens once disagreed | Single `CyclePredictor` used by Today, Calendar, Cycles and clinician summary | Tied |

## 3. Privacy and security

Sources: Opencycle `db/schema.ts`, `crypto/vault.ts`, `lib/backup.ts`, `db/transfer.ts`, `lib/publik.ts`, `lib/aiPayload.ts`, `AndroidManifest.xml`, `App.tsx`, `components/PinLock.tsx`; Willow README, manifest, `security/PinLock.kt`, `data/DatabaseEncryption.kt`, `data/EncryptedBackup.kt`.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Where data lives | Dexie/IndexedDB inside the WebView (local, **not encrypted at rest**; `FEATURE_PARITY.md`: "Missing"; `NATIVE_ARCHITECTURE.md` names encrypted SQLite as the target) | SQLCipher database, random 32-byte key sealed by an Android keystore AES-GCM key; plain 1.5.4 databases migrated in place | **Willow** |
| Backup encryption | AES-256-GCM, PBKDF2-SHA256 at **600,000** iterations, random salt and IV (`crypto/vault.ts`) | AES-256-GCM, PBKDF2-HMAC-SHA256 at **120,000** iterations | **Opencycle** |
| App lock | PIN (salted single SHA-256, `hashPin`) or biometric; locks as soon as the app goes to background | PIN 4–8 digits (salted PBKDF2 hash) or biometric; lock after 1, 5 or 15 minutes; database stays closed until the lock passes | **Willow** |
| Screenshots and app switcher | No `FLAG_SECURE` or screenshot-blocking code found in the Android or iOS shell | Default-on `FLAG_SECURE` on sensitive screens; privacy screen states limits | **Willow** |
| Android backup and cleartext | `allowBackup="false"`, `usesCleartextTraffic="false"`, network security config | `allowBackup="false"` | Tied |
| Secrets | API and publik keys in Keychain/Keystore; PIN hash, install ID, claim state and consent excluded from exports (`SECRET_KEYS`) | Backup passphrase sealed with keystore key; database key in keystore; only salted PIN hash stored | Tied |
| What leaves the phone | publik account sign-in; usage counts (`app_opened`, `active_session`, app version, OS, random install ID; on unless turned off or `DO_NOT_TRACK`); AI requests only after opt-in (section 4); backup blob only if the user deploys a relay; Android updates check publikhq.com (`PublikUpdate.java`); Health data read on device only | Only the GitHub Releases update check and APK download. No account, analytics, ads, crash upload; diagnostics and error log stay on the phone | **Willow** |
| Account required? | **Yes in the release build.** The publik gate defaults to required and a release refuses `optional` (`lib/buildFlags.ts`). After first sign-in the app opens offline with the saved sign-in (README) | Never | **Willow** |
| Consent records | Versioned consent ledger in the profile (local storage, assistant sharing, health import, notifications, publik) plus per-receiver, per-category AI agreement | No consent ledger (nothing leaves, so little to record) | **Opencycle** |
| Third-party SDKs | Capacitor plugins, Anthropic SDK, React, Dexie, Zustand | AndroidX, SQLCipher, zip4j; no Play Services, Firebase, ads or analytics | **Willow** |

## 4. AI

Sources: Opencycle `lib/aiPayload.ts`, `aiLimits.ts`, `healthConsent.ts`, `assistant.ts`, `assistantContext.ts`, `answerDates.ts`, `components/AssistantScreen.tsx`, `lib/publik.ts`, `publikApi.ts`; Willow `domain/GuideFlows.kt`, `HealthLibrary.kt`.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| What exists | "Opencycle AI" chat. Providers: publik API (default), Anthropic key, OpenAI key, Claude CLI token outside App Store builds. Local articles are not used to ground answers | No AI. Fixed rule-based guide: 4 flows × 3 questions from if/then rules, plus 11 articles | **Opencycle** |
| Who can use it | Optional; never offered under 18 (README: opens when current year − birth year ≥ 19) | n/a | **Opencycle** |
| Opt-in | A screen before the first message per receiver and per newly ticked category ("AI chat is optional", showing what will be sent, "Turn on AI chat" / "Not now"); shown again for a new provider or category | n/a | **Opencycle** |
| What is sent | One function, `makeAiPayload`, makes every request: the chat (up to 16 messages, each cut at 6,000 characters) and an anonymized summary of only ticked categories: cycle summary (up to 8 period starts as relative days, next period, uncertainty), up to 30 recent logged days of symptoms/mood/events from fixed lists, fertility observations. No name, email, birth date, location, device or account ID, no notes, no tracker free text. Days are relative; the model writes `[[day:+N]]` placeholders and the phone renders local dates (`answerDates.ts`) | n/a | **Opencycle** |
| Tests on the payload | Unit and end-to-end tests fail if a name, email, birth date or calendar date reaches the request; screen text is compared against the limits (`aiPayload.test.ts`, `aiPrivacy.e2e.test.ts`, `aiLimits.ts`) | n/a | **Opencycle** |
| Account and cost | publik path shows share of plan used, never money (a test fails on `$` followed by a digit); own-key path goes straight from phone to provider | n/a | **Opencycle** |
| Safety | System prompt forbids diagnosis, certainty, contraception claims and medicine changes; routes urgent symptoms to care. No retrieval from reviewed content, no clinician-reviewed eval set, and the safety router is not wired before provider calls (`FEATURE_PARITY.md` gaps) | Fixed rule answers cannot hallucinate; cite NHS guidance | **Opencycle** feature; **Willow** predictability |

## 5. Backup, restore, sync and partner sharing

Sources: Opencycle `lib/backup.ts`, `db/transfer.ts`, `crypto/vault.ts`, `workers/backup/src/index.js`, `screens/Settings.tsx`, roadmap and parity docs; Willow README, `data/BackupService.kt`, `data/EncryptedBackup.kt`.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| File backup | Plain JSON and encrypted JSON export/import; excludes secrets (PIN hash, AI keys, publik install data, consent) | Plain JSON and `.willowbackup` encrypted file through the system picker; restore opens plain or encrypted | Tied; **Opencycle** stronger KDF |
| Scheduled backup | None; manual tap | Encrypted local backup every 1, 3, 7 or 30 days, newest 3 kept, passphrase sealed with keystore; reminder when due | **Willow** |
| Off-phone backup | Zero-knowledge relay: Cloudflare Worker + R2, opaque blob keyed by a SHA-256 prefix of a 24-character recovery code; Worker never sees the key. **But** Settings asks for "your deployed Opencycle backup Worker" URL via `prompt()` — the user must deploy it; no scheduling; relay README says rate-limited but the code I read has size limits and an origin allow-list only | None (user saves the encrypted file to their own drive) | **Opencycle** concept; **Willow** turnkey |
| Restore on a new phone | Yes, via file or relay and recovery code | Yes, via backup file | Tied |
| Live sync between phones | None; P3 roadmap: E2EE multi-device sync, account restore | None | Neither |
| Partner sharing | Deliberately excluded (`FEATURE_PARITY.md`, roadmap "Explicitly excluded") | None ("who is tracking: a partner" changes wording only) | Neither |
| Email reminder worker | `workers/reminders` exists (generic "you have a reminder", fixed clock times, one-click unsubscribe) but the app no longer uses email reminders (Settings removes the legacy `reminderEmail` key) | n/a | Not in use |

## 6. Platforms, widgets, notifications, health

Sources: Opencycle `app/android`, `app/ios`, `app/capacitor.config.ts`, `native/*.ts`, manifest, `Info.plist`, GitHub release assets; Willow manifest, README.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Android | Capacitor 8 shell (Java); signed release and debug APKs in CI; in-app update path via publikhq.com | Native Kotlin + Compose, minSdk 26, target 35, compile 36; release + debug APK; in-app updater checks package name, signer and version | **Willow** updater; **Opencycle** size |
| iOS | Swift shell; App Store build; **in review** per README; unsigned simulator builds in CI | No | **Opencycle** |
| Web | Runs in a browser with `pnpm dev`; no widgets, notifications or health | No | **Opencycle** |
| Widgets | Android App Widget and iOS WidgetKit extension; redacted snapshot (headline, detail, cycle day, phase, next period, fertile flag); background refresh job | Calendar widget with recorded days, estimated period and fertile days; hides estimates when refused and hides period/fertile words in discreet mode | Tied; **Willow** more privacy-aware |
| Notifications | 19 reminder kinds, 7 presets (cycle, contraception, medication, BBT, OPK, pregnancy week, lifestyle), recurrence rules, IANA zones and DST, quiet hours, snooze 5 min–24 h, completed/missed records, private/category previews; a test enforces that templates never name health terms; Done/Snooze actions registered, callback persistence still listed as remaining | Period expected (1–7 days before), daily log nudge, pill/contraception, appointment, backup reminder; quiet hours; silence all; three detail levels, neutral wording, hide on lock screen; tampon hygiene with toxic-shock line | **Opencycle** schedule range; **Willow** discreet controls |
| App lock | PIN or biometric, immediate on background | PIN or biometric, 1/5/15-minute timers | **Willow** |
| Health integration | **Read-only import**: HealthKit (iOS) and Health Connect (Android) for menstrual flow, BBT, ovulation test, weight, sleep, steps; Apple period history; per-field provenance with sample IDs and source names; manual edit gives the field back to the user (`native/healthImport.ts`, `db/schema.ts`). Manifest declares only `READ_*` health permissions (listing says it never writes) | **Read and write** Health Connect: menstruation, intermenstrual bleeding, cervical mucus, ovulation test, sexual activity, BBT, weight, hydration, sleep, exercise (10 types, READ+WRITE), stable record IDs, opt-in, off by default | **Willow** write-back; **Opencycle** iOS HealthKit |
| Other native touches | Android shortcuts (report), report print bridge on both platforms, bug-report button, haptics, in-app browser restricted to publikhq.com links | n/a | **Opencycle** |

## 7. Import and export

Sources: Opencycle `db/transfer.ts`, `components/DoctorReport.tsx`, `native/reportExport.ts`; Willow `domain/TrackerImport.kt`, `CsvExport.kt`, `ui/ClinicPdf.kt`, README.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Flo import | Not found | Flo JSON (`operationalData.cycles`) with preview and merge | **Willow** |
| Clue import | Not found | Clue ZIP unpacked on the phone with the Clue password | **Willow** |
| CSV import | Not found | Paste-and-map CSV for any date + flow file, column guessing and preview | **Willow** |
| CSV export | Not found | CSV export of logs and cycles | **Willow** |
| JSON backup | Plain and encrypted | Plain and encrypted | Tied |
| Clinician report | Doctor report with range presets, opt-in sensitive sections, methodology, print sheet → save as PDF; no generated file or share-sheet handoff | One-page A4 Clinic PDF built on the phone, sent through the share sheet | **Willow** |

## 8. Onboarding, navigation and calendar UX

Sources: Opencycle `screens/Onboarding.tsx`, `App.tsx`, `components/TabBar.tsx`, `CalendarScreen.tsx`, `screens/Today.tsx`, `components/LogSheet.tsx`, `screens/Settings.tsx`; Willow README and `ui/`.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Onboarding | Adaptive, goal-conditioned step queue: welcome, goal, name, birth-year, privacy, cycle-context, cycle-history (up to 3 starts), hormonal-context, pregnancy-context, ttc-context, tracking areas, symptom-baseline, conditions, cycle-signals, wellbeing, movement, biometrics, sleep, summary, AI, finish, feedback; irrelevant steps skipped; progress bar; review summary; privacy consent and age gate (13 minimum; region-aware age still to do) | Five modes, then settings hold cycle length, last period, mode, log groups; no age gate found in README | **Opencycle** |
| First screen in a release build | publik sign-in gate before onboarding, PIN and tabs | Today or onboarding; no account | **Willow** |
| Today | Date strip, phase hero/ring, three quick actions (How I feel, Period, Intimacy), insight tiles, pregnancy week card, prediction basis | One header, phase ring, one primary log button, Next up row (period countdown + range, ovulation countdown), collapsed "How this is predicted" in place | **Opencycle** quick actions; **Willow** simplicity |
| Navigation | 4 tabs: Today, Learn, Your patterns, Settings; overlays for calendar, log sheet, reports, assistant, tracker customizer | Today, Charts, Settings; 7 settings groups on sub-pages | **Willow** settings; **Opencycle** more top-level areas |
| Daily logging | Searchable dense log sheet: Flow, Symptoms (optional detail each), Mood, Discharge, Fertility (BBT, OPK, pregnancy test), Digestion, Movement, Daily context, Measurements, Notes; tracker customization picks sections | Quick log (Spotting/Light/Medium/Heavy one tap + Undo), then optional detail; log groups with favourites; custom entries | **Willow** quick logging; **Opencycle** depth |
| Calendar | Month grid and year overview, prev/next, Today jump, "Change period dates" edit toggle, legend (logged period, predicted period, fertile window, predicted ovulation), tap any day to log, today ring | Continuous vertical months with sticky headers, Month/Year switch, Today jump, pinned "Edit period dates", year view with counts, estimated marks on past months, pregnant-date bands, legend toggle, 1900–2200 | **Willow** |
| Calendar accessibility | Day buttons show only the number (no aria label naming the marks); month label as heading | Heading semantics, content descriptions on icons, 48dp targets; README admits TalkBack on calendar days and cycle ring still needs an on-device check | **Willow**, pending that check |

## 9. Themes and accessibility

Sources: Opencycle `styles/tokens.css`, `base.css`, `app.css`, screens (grep for `aria-`/`role=`); Willow README, `ui/theme/Theme.kt`, `res/values*`.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Dark theme | No (`color-scheme: light`) | No (README and `docs/fdroid.md`: by choice) | Neither |
| Colour and contrast | Comment in `tokens.css` notes the muted ink token was changed to reach 4.6:1 or more on every paper colour; gradients and a decorative pseudo-element behind content | Material 3 light palette; text tokens documented as ≥4.5:1; colour never the only signal | **Willow** slightly |
| Screen-reader support | About 220 `aria-*` attributes and 33 `role=` uses; `sr-only` helper; `aria-live` for search; labels on inputs; loading `role="status"`; decorative marks `aria-hidden` | Headings, content descriptions on every icon, 48dp targets; TalkBack on calendar days and cycle ring not yet verified | Tied; both need a device pass |
| Text scaling | `text-size-adjust: 100%` and fixed `px` font sizes throughout; no dynamic-type or in-app text-size setting found | Follows phone font size; Simple mode adds 1.2× and fewer cards; README says 200 % scaling still needs a look | **Willow** |
| Reduced motion | Several `@media (prefers-reduced-motion: reduce)` blocks | Not mentioned | **Opencycle** |
| Touch targets | No explicit 48dp rule found | 48dp or larger stated | **Willow** |
| Languages | English only (no i18n layer found); shell sets `supportsRtl="true"` but copy is English | 12 languages (Spanish, French, German, Brazilian Portuguese, Hindi, Arabic, Indonesian, Simplified Chinese, Japanese, Russian, Turkish, Italian), RTL mirroring, in-app picker, parity tests | **Willow** |
| Identity wording | Neutral English copy; name optional | Pronouns, hide gendered words, who-is-tracking choices in 12 languages | **Willow** |

## 10. Offline use, app size, performance, third-party dependence

Sources: Opencycle README, `lib/publik.ts`, GitHub release v0.2.12 assets (2 Jan 2027), `workers`; Willow README and v2.0.2 release assets.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Offline from first launch | No. Release build requires publik sign-in first; then opens offline with the stored sign-in (README: offline if publik cannot be reached in 5 s) | Yes. Everything works offline except the non-blocking update check | **Willow** |
| App size (Android) | `Opencycle-0.2.12.apk` = 3,655,866 bytes (3.66 MB) | `willow-2.0.2.apk` = 31,419,117 bytes (31.4 MB); debug 38.7 MB | **Opencycle** (WebView shell vs native Compose + SQLCipher) |
| Performance | Not measured. WebView/WebKit with Dexie and React; engines are pure TypeScript | Not measured. Native Compose with Room/SQLCipher | Not measured |
| Required accounts | publik account for the release gate; AI on publik uses it too | None | **Willow** |
| Third-party services | publik (sign-in, AI gateway, telemetry, Android update check); Anthropic/OpenAI only if the user picks them; optional Cloudflare Worker + R2 for backup and Resend/SES for the unused email worker; Apple/Google only for stores and Health | GitHub Releases (update check and APK only); Health Connect is on-device | **Willow** |
| Telemetry | `app_opened` and `active_session` with app version, OS, random ID after sign-in; can be turned off in Settings or with `DO_NOT_TRACK`/`PUBLIK_TELEMETRY=0` | None | **Willow** |

## 11. Licence, data ownership, distribution

Sources: Opencycle `LICENSE`, README, `.github/workflows/*`, `workers/*/README.md`, GitHub repo API; Willow `LICENSE`, README, `docs/fdroid.md`, `fastlane/metadata/android/en-US`.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Licence | AGPL-3.0 (network use triggers source-sharing duties) | GPL-3.0 | Neither "better"; AGPL suits a service, GPL an app |
| Data ownership | User's data; relay and AI optional; however the release app needs a publik account, and publik receives usage counts and (if enabled) AI content | User's data, no account, no server, no telemetry | **Willow** |
| Distribution | GitHub Releases: signed APK + IPA (v0.2.12, 30 Dec 2026); iPhone app in App Store review; no Play Store or F-Droid listing found | GitHub Releases `v2.0.2` (signed + debug APK) and rolling `android-latest`; in-app updater; fastlane/F-Droid metadata ready, not submitted | **Opencycle** iOS; **Willow** Android independence and F-Droid readiness |
| Reach and cadence | Weekly-ish in Dec 2026 (0.2.9 → 0.2.12); 69 stars, 30 forks, 2 open issues (2 Jan 2027) | Versioned releases with notes, build numbers, CI publishing; 2.0.2 shipped 30 Dec 2026 | **Willow** automation; **Opencycle** community |

## 12. Engineering quality

Sources: Opencycle `app/package.json`, tests, `.github/workflows/*`, `docs/*`; Willow `.github/workflows/android.yml`, `app/src/test`, README.

| Aspect | Opencycle | Willow | Ahead |
|---|---|---|---|
| Tests | 41 files, ~367 `it()`/`test()` calls (docs say 151, outdated). Includes a seeded fuzz audit over 360 generated histories that must stay at zero violations; prediction, TTC, safety, reminders/DST, stats, patterns, AI payload privacy, publik gate, transfer/backup, health import, update, native version parity, "no money shown" | 401 unit `@Test` on `origin/main` + 3 instrumented; prediction, ranges, history, insights, imports (Flo/Clue/CSV samples), backups, clinic content, PIN hash, notification text, updates, Health Connect mapping, health library, guide flows, pregnancy maths, localisation parity, changelog drift, Compose screenshot rendering | **Willow** count; **Opencycle** fuzz idea |
| CI | `mobile-test-builds.yml` (push to branch `signin-gate` and manual): tests, debug APK with test hooks, two iOS simulator apps with self-tests, embed sign-in test. `release-files.yml` (manual): tests, signed APK, iOS archive. `appstore-upload.yml`: signed archive and TestFlight upload option. `store-screenshots.yml`: App Store screenshot size checks. Release checks refuse test hooks, dev token, missing gate | `android.yml` on push to `main`, PR and manual: unit tests, screenshot rendering, debug + signed release APK, publish versioned release, update `android-latest`, KVM emulator Compose journey with screenshots | Tied; **Willow** full tests on every push; **Opencycle** stronger cross-platform release checks |
| Release process | Version and build in `app/package.json`, mirrored in Xcode config and checked by a test; signed APK + IPA; App Store Connect upload workflow; publik token secret required | versionName/versionCode in Gradle; versioned release with both APKs and notes; android-latest updated; updater verifies signer before install | Tied |
| Docs | Very extensive: README (369 lines), FEATURE_PARITY, roadmap, RESEARCH, NATIVE_ARCHITECTURE, BEYOND_SCREEN_GAP_AUDIT, ADAPTIVE_ONBOARDING, SCREENSHOT_ONBOARDING_AUDIT, LOCAL_CAPABILITY_BOUNDARY, App Store listing. Honest about limits, but **partly stale** | README (44 KB), CHANGELOG generated from `Changelog.kt` with drift test, four research/UX docs, F-Droid guide, screenshots | **Opencycle** depth; **Willow** freshness |
| Code organization | Clean split: `engine/` pure functions, `db/`, `lib/`, `native/`, `screens/`, `components/`; policy separate from calculator; one shared forecast cache | Clean split: `domain/` pure Kotlin, `data/`, `security/`, `health/`, `notifications/`, `ui/`, `text/`; pure predictor; single ViewModel | Tied; both well organized |

## 13. Roadmap: what Opencycle plans that Willow lacks

Sources: Opencycle roadmap (P0–P3 and excluded list), `FEATURE_PARITY.md` blockers; Willow README and code.

| Opencycle plan | Willow today | Note |
|---|---|---|
| P0: encrypted native SQLite store | **Already done** (SQLCipher) | Willow leads |
| P0: dated contraception/medication regimen with history and era interpretation | Partial: pill pack and renewals, no dated plans or history; reports not era-aware | Good idea |
| P0: reminder action persistence (done/snooze) and restart/device QA | Reminders exist; no notification snooze found | Willow can add snooze |
| P0: wire safety triage into log, pregnancy, reports and assistant | Has 4 guide flows; no structured urgent-symptom routing | Idea to adapt carefully |
| P0: health-import provenance, dedupe, conflict, revocation, separate deletion | Health Connect round trip with stable IDs; README does not describe per-field import provenance UI or revocation handling | Good idea |
| P0: onboarding completion (region-aware age/consent, permission denial/retry, mode transitions, pregnancy-loss-safe and postpartum transitions) | Modes exist; no loss-safe exit or region age policy found | Good idea |
| P0/P1: accessibility, dynamic type, reduced motion, contrast, localization audit | 12 languages and RTL done; device accessibility checks pending | Willow leads on localization |
| P1: TTC protocol (OPK/BBT validity, test workflow, clinician summary) | TTC fields exist; no overview or BBT/OPK summary | Good idea |
| P1: pregnancy depth (appointments, tests, supplements, postpartum, loss-safe exit) | Due date and antenatal appointment field; no week guide | Good idea |
| P1: perimenopause windows and trend reports, surgery/hormone-therapy context | Basic peri card and signs | Good idea |
| P1: dated eras in reports and forecasts | Not found | Good idea |
| P1: insight lifecycle (new, opened, dismissed, expired, invalidated) | Not found | Optional |
| P1: offline content search with source metadata and review cadence | Searchable Help and cited articles in 12 languages | Willow leads |
| P2: future-symptom observations (only after validation) | Not found | Treat with caution |
| P2: audio/video/course packages with transcripts | Not found | Large; not a priority for Willow |
| P3: E2EE multi-device sync, account restore, push, content channel | Not found (Willow has no server) | Conflicts with Willow's no-server stance; only as an optional self-hosted path |
| Excluded: partner sharing, community, symptom checker, guided journey | None; Willow's rule-based guide is not a symptom checker | Both exclude partner sharing |

---

## Where Willow already leads

1. **Encryption at rest.** SQLCipher with a keystore-sealed key, versus Opencycle's unencrypted WebView database (its own release blocker).
2. **No account, no server, no telemetry.** Opencycle's release requires publik sign-in before onboarding and counts usage by default. Willow sends only the GitHub update check.
3. **Forecast refusal.** No date with fewer than 3 cycles or more than 9 days of spread; Opencycle widens instead and can still look precise.
4. **Import.** Flo JSON, password-protected Clue ZIP and mapped CSV; Opencycle has only its own JSON.
5. **Clinic PDF and CSV export.** A real generated PDF file and CSV; Opencycle relies on the print sheet.
6. **Health Connect write-back.** Read and write 10 types with stable IDs; Opencycle only reads 6.
7. **Discreet controls.** Screenshot blocking, notification detail levels, neutral wording, hide-on-lock-screen, widget that can hide period and fertile words.
8. **Languages and accessibility.** 12 languages with RTL, Simple mode, string-resource tests, 48dp targets; Opencycle is English-only.
9. **Turnkey backups.** Scheduled encrypted local backups in private storage, newest 3 kept; Opencycle's off-phone backup needs the user to deploy a Cloudflare Worker by hand.
10. **Calendar.** Continuous scroll with history, estimates on past months, pregnant-date bands, year view with counts; Opencycle has a month grid and a simple year overview.
11. **Update safety.** Willow checks package name, signer and version of a downloaded APK before offering install; Opencycle's Android update path goes through publikhq.com.
12. **Test volume and always-on CI.** 401 unit tests plus a Compose emulator journey on each push.

---

## Ranked list: what Willow should adopt

Sizes: **S** = a day or two with tests; **M** = a week or so; **L** = a larger feature needing design and several screens. All are ideas to reimplement in Willow's Kotlin, not ports.

### Features (ranked by value)

| # | Feature | Size | Why, and the idea to take | Opencycle source |
|---|---|---|---|---|
| 1 | **Perimenopause symptom-burden snapshot and trend** | M | 28-day self-tracking burden across five symptom domains (hot flashes/sweats, sleep, focus/memory, mood, body discomfort), six-window trend, plain non-diagnostic observations (cycle range ≥7 days, outside 21–35, 60-day gap, bleeding >7 days, no period ≥90 days). Fits Willow's perimenopause mode and "general information" tone. Do not call it a stage or a likelihood score | `engine/perimenopause.ts`, `screens/PerimenopauseScreen.tsx` |
| 2 | **TTC overview screen** | M | Qualitative fertility band for today, a test-plan marker on the calendar (expected period, or ovulation +14 — never an invented "early" date), BBT-shift summary with a baseline rule, OPK summary, sex days in window, prenatal-vitamin days. Willow already logs most inputs in TTC mode | `engine/ttc.ts`, `screens/TtcDetailScreen.tsx` |
| 3 | **Pregnancy dating sources and week guide** | M | Let the user say how the due date was set (clinician EDD, LMP, conception, IVF day-3/day-5), show which source wins and whether it is provisional, add a short original line per week. Willow already has pregnancy maths in `domain/Pregnancy.kt` | `engine/pregnancyDating.ts`, `content/pregnancyWeeks.ts` |
| 4 | **Dated contraception and medication plans** | L | Start/stop dates, days-on/off schedule, renewal interval, dose outcomes (taken, late, missed, next-day), and "which plan was in effect on this day" for reports. Extends Willow's pill pack and renewals into history. Opencycle built the model but never wired a screen — Willow can do it properly | `db/medicationPlans.ts` |
| 5 | **Doctor report controls** | S | Date-range presets and per-section opt-in toggles (mood/mental health, sexual/intimacy, pregnancy and ovulation tests) before building the Clinic PDF; choices not stored with the report | `components/DoctorReport.tsx` |
| 6 | **Goal-conditioned onboarding depth** | M | Ask regularity, contraception method, known conditions (with "prefer not to say") and baseline symptoms when they matter. These answers feed the context layer in fix 3 | `screens/Onboarding.tsx`, `engine/predictionContext.ts` |
| 7 | **Per-symptom severity and routine impact** | S | Mild/moderate/severe and "limited my routine" for each symptom, not only pain and headache; optional, a selection stays valid without a rating | `db/schema.ts` `symptomRatings` |
| 8 | **Learn search and bookmarks** | S | Full-text search over the 11 articles and saved articles, matching the in-app Help search pattern | `screens/Insights.tsx` |
| 9 | **Passphrase-encrypted off-phone restore** | L | Only if Willow ever wants an off-phone option: a zero-knowledge blob keyed by a hash of a phone-generated recovery code, with a run-book so the user can host the tiny relay. It adds a server and recovery-code support burden; Willow's file-picker backup works today without one | `lib/backup.ts`, `workers/backup` |
| 10 | **AI companion with whitelisted anonymized payload** | L | Not recommended for Willow now: it needs a provider, an account path and clinical review. If Willow ever adds one, copy the pattern as an idea: one payload builder, fixed-list values only, relative days, per-category consent per receiver, no money shown, tests that fail on PII or calendar dates | `lib/aiPayload.ts`, `lib/healthConsent.ts` |

### Fixes (ranked by value)

| # | Fix | Size | What to change in Willow | Opencycle source |
|---|---|---|---|---|
| 1 | **Median and MAD instead of mean and min–max range** | S | Use the median of the last 6 kept complete cycles for the cycle length. Derive the half-width from the spread (for example 1.4826 × MAD and the 80th-percentile residual, +2 days, clamped 2–14) instead of shortest-to-longest. Keep the range-first wording and update tests | `engine/cycleForecast.ts`, `engine/cycle.ts` |
| 2 | **Stale-history and expired-anchor guard** | S | After about 90 days without a period start, withhold cycle day and predictions and ask for a new period date. Let a forecast expire after its upper bound plus a grace window (Opencycle: 21 days) instead of staying "late" forever. Stop `cycleDay.coerceAtLeast(1)` from counting to 300 | `engine/cycle.ts` (`STALE_HISTORY_DAYS`, `isForecastAnchorLive`, `MAX_PLAUSIBLE_CYCLE_DAY`) |
| 3 | **Context-aware widening** | S | In `CyclePredictor` or a policy layer, widen the range for irregular cycles (+4 days), PCOS (+5) and perimenopause (+6), capped at ±14, and say why in the reason line. Keep Willow's refusal rule when the spread is over 9 days | `engine/predictionContext.ts` |
| 4 | **BBT shift and OPK as evidence in TTC mode** | M | Detect a conservative sustained temperature shift (3 readings ≥0.2 °C over the mean of the 4–6 before, contiguous) and use it retrospectively: a median luteal length (9–18 days) can anchor the next period. Show a positive OPK as "suggestive", never confirming ovulation. Do not change cycle-mode forecasts | `engine/cycle.ts`, `engine/ttc.ts` |
| 5 | **Complete check-in marker and evidence-backed pattern cards** | M | Let a day be marked "complete check-in" and count only those days in symptom-by-phase comparisons. Add "Why this appeared" text with counts and denominators, cycle-day clusters (IQR) and co-occurrence pairs with minimum thresholds. Do not let partial days look symptom-free | `engine/patterns.ts`, `engine/stats.ts` |
| 6 | **Backup KDF strength** | S | Raise backup PBKDF2-SHA256 iterations from 120,000 to 600,000 (or move to Argon2id), state the number in the backup screen and README, and keep opening old backups with their stored iteration count | `crypto/vault.ts` |
| 7 | **Wired urgent-symptom routing** | M | Opencycle's triage engine is tested but unused. Willow's 4 guide flows are wired and better for users today; the idea worth taking is a short structured check inside the log (very heavy bleeding with dizziness/chest pain/breathlessness; possible pregnancy with bleeding or pain and fainting/shoulder pain/sudden severe pain; thoughts of self-harm) that routes to care levels with sources and a "no match does not mean safe" caveat | `engine/safety.ts` |
| 8 | **Health import provenance and revocation** | M | Keep per-field provenance (provider, sample IDs, imported time), drop provenance when the user edits that field by hand, and handle revoked permission and separate deletion of imported records | `db/schema.ts`, `native/healthImport.ts` |
| 9 | **On-device accessibility verification** | M | Not from Opencycle, but Willow's README lists open checks: TalkBack on calendar days and the cycle ring, 200 % font scale, a full Arabic RTL review. Opencycle's `prefers-reduced-motion` blocks are a reminder to keep motion handling explicit. Fix what the checks find | Willow README; Opencycle `styles/app.css` |
| 10 | **Plain-language caution lines** | S | Add the two lines Opencycle uses well: "A late estimate is not a diagnosis" where the late state shows, and "Missing days are never treated as symptom-free" in Patterns and the Clinic PDF methodology | `screens/Today.tsx`, `engine/patterns.ts` |

### Top five overall

1. **Median + MAD forecast and uncertainty band** (fix 1, S).
2. **Stale-history and expired-anchor guard** (fix 2, S).
3. **Context-aware widening for irregular cycles, PCOS and perimenopause** (fix 3, S).
4. **Complete check-in marker plus "Why this appeared" pattern evidence** (fix 5, M).
5. **Perimenopause symptom-burden snapshot and trend** (feature 1, M), with the TTC overview a close sixth.

## Sources

**Opencycle** (paths relative to <https://github.com/Blueturboguy07/lunara>, commit `9740068`): `README.md`; `docs/FEATURE_PARITY.md`, `CURRENT_PROGRESS_AND_ROADMAP.md`, `RESEARCH.md`, `NATIVE_ARCHITECTURE.md`, `BEYOND_SCREEN_GAP_AUDIT.md`, `docs/appstore/opencycle-listing.md`; `LICENSE`; engines `app/src/engine/cycle.ts`, `cycleForecast.ts`, `predictionContext.ts`, `ttc.ts`, `pregnancy.ts`, `pregnancyDating.ts`, `perimenopause.ts`, `patterns.ts`, `stats.ts`, `safety.ts`, `reminders.ts`, `reminderPreferences.ts`, `estimateAudit.test.ts`; data and privacy `app/src/db/schema.ts`, `taxonomy.ts`, `transfer.ts`, `medicationPlans.ts`, `app/src/crypto/vault.ts`, `app/src/lib/backup.ts`, `publik.ts`, `publikApi.ts`, `aiPayload.ts`, `aiLimits.ts`, `healthConsent.ts`, `assistant.ts`, `assistantContext.ts`, `sharedForecast.ts`; UI `app/src/App.tsx`, `screens/Today.tsx`, `Onboarding.tsx`, `Settings.tsx`, `Insights.tsx`, `Graphs.tsx`, `CycleReportScreen.tsx`, `PerimenopauseScreen.tsx`, `PregnancyDetailScreen.tsx`, `TtcDetailScreen.tsx`, `components/CalendarScreen.tsx`, `DoctorReport.tsx`, `LogSheet.tsx`, `PinLock.tsx`, `AssistantScreen.tsx`, `styles/tokens.css`, `base.css`, `app.css`; native and CI `app/capacitor.config.ts`, `app/package.json`, `app/android/app/src/main/AndroidManifest.xml`, `app/android/app/src/main/java/app/lunara/mobile/*.java`, `app/ios/App/App/*.swift`, `app/ios/App/App/Info.plist`, `app/src/native/*.ts`, `workers/backup/src/index.js`, `workers/reminders/src/index.js`, `.github/workflows/release.yml`, `release-files.yml`, `mobile-test-builds.yml`, `appstore-upload.yml`, `store-screenshots.yml`; GitHub API for releases and repo metadata on 2 January 2027.

**Willow** (paths relative to <https://github.com/dirtymangotini-byte/willow-period-tracker>, `main` at `48757ba5`): `README.md`, `CHANGELOG.md`, `LICENSE`, `docs/fdroid.md`, `docs/willow-open-source-rivals.md`, `docs/willow-current-vs-market.md`; `app/src/main/java/com/mangotini/willow/domain/CyclePredictor.kt`, `ForecastWording.kt`, `Models.kt`, `Insights.kt`, `PatternsFindings.kt`, `TrackerImport.kt`, `CsvExport.kt`, `ClinicSummary.kt`, `GuideFlows.kt`, `HealthLibrary.kt`, `Pregnancy.kt`; `data/ProfileRepository.kt`, `BackupService.kt`, `EncryptedBackup.kt`, `DatabaseEncryption.kt`; `security/`, `health/`, `notifications/`, `ui/theme/Theme.kt`; `app/src/main/AndroidManifest.xml`; `app/build.gradle.kts`; `fastlane/metadata/android/en-US/`; test counts from `git grep '@Test' origin/main`.

**Not checked:** neither app was run; Opencycle's `pnpm test` was not run; no performance, battery, memory or real-device accessibility measurement was made; iPhone behaviour and App Store status come from the README and CI files only.
