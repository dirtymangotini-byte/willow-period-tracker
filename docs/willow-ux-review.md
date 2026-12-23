# Willow UX review: one clear job per page

Status: review of `main` at `9ef2afb` (version 1.5.1, build 141). No app code is changed by this review.
Audience: the coding chat that ships 1.5.2 and later. Section 9 is build-ready.
Related docs: [willow-current-vs-market.md](willow-current-vs-market.md), [willow-build-prompt.md](willow-build-prompt.md).

## 1. Why this review exists

Mango uses Willow on a Samsung Galaxy S9 at default font size, on a 390dp-wide phone, in light and dark theme. His complaint, in his words: "there is a lot going on any one page".
The app is already translated into 12 languages.

This review answers one question for every screen: does the page have one obvious job and one obvious first tap, or is it a wall of cards, buttons, chips and repeated notes?

## 2. How I looked at the app

I read every UI file on `main` (10,692 lines of Kotlin under `app/src/main/java/com/mangotini/willow/ui/` plus `MainActivity.kt`) and all strings that the screens use.

For real rendering I used two sets of images:

1. The emulator screenshots artifact for the latest green run of the "Android APK" workflow: run `51406651628` on `9ef2afb`, artifact `emulator-screenshots` (id `17695140361`, Pixel 6, API 34, 1080x2400, light theme). Files: `01-onboarding-start`, `02-onboarding-goal`, `03-onboarding-date`, `04-onboarding-summary`, `06-quick-log`, `07-quick-log-saved`, `08-quick-log-undone`, `09-quick-log-light-saved`, `11-pregnant-dialog`, `12-calendar-pregnant-range`, `13-charts-top`, `14-charts-lower`, `15-cycles-list`, `16-settings-groups`, all six `17-settings-*` group pages, `18-backup-passphrase-dialog`, `19-backup-enabled`, `20-diagnostics`, `21-diagnostics-errors`.
2. The committed phone-width renders in `docs/screenshots/` (`01-today`, `02-calendar`, `03-daily-log`, `04-cycles`, `05-settings`, `06`-`08` onboarding). Note: `docs/screenshots/09-settings-health-connect.png` currently shows the top-level Settings page, not the Health Connect group. That is a stale render in the screenshot test, not an app bug. The real group page is in the emulator artifact as `17-settings-privacy-and-lock.png`.

Screens with no screenshot in either set, judged from code only: Patterns, Learn, the Privacy screen, Help, More (simple mode hub), the detailed log view, Import, Clinician summary. Section 11 lists these as checks to add.

Every screen was judged against these questions:
- What is the single main job of this page?
- Is there one obvious primary action?
- How many competing buttons, cards, chips, banners and lines of text are on it?
- Is the information shown in the right order?
- Is anything repeated across pages?
- Is any text too dense for a phone?
- Are touch targets reachable with one thumb and at least 48dp tall?

## 3. Three facts that shape every fix

### 3.1 There is no dark theme yet

The user can set the phone to dark theme, but Willow always draws the light theme: `WillowTheme` in `ui/theme/Theme.kt` always uses a `lightColorScheme`, `res/values/themes.xml` is a Light theme, `MainActivity` forces light system bars, and many components hard-code `Color.White` (cards, chips, bottom bar, dialogs). There is no `values-night` folder.
So "light and dark theme" today means: light theme only, in both modes. On a phone in dark mode the app stays bright cream and white. This is not a "too much on one page" problem, but it is a real UX problem for a period tracker used at night, and it blocks any later dark palette until the hard-coded whites are moved to theme colours. I treat it as a separate change (UX-18), not a reason to touch every screen in the same pass. All other changes in this review work in light theme and must not add new hard-coded `Color.White` uses.

### 3.2 Sub-page headers sit under the status bar

The tab screens (Today, Calendar, Charts, Settings) apply `statusBarsPadding()`. The pushed sub-pages do not: Patterns, Learn, Privacy, Diagnostics, Help, More, Import and Clinician summary draw their title row at `top = 10.dp` under an edge-to-edge status bar. Screenshot `20-diagnostics.png` shows the phone clock drawn on top of the word "Diagnostics". This must be fixed for all of them (UX-10). It is the cheapest visible improvement in the whole review.

### 3.3 The same thing is built in three or four places

"Too much on one page" is not only too many widgets on a screen. It is also the same information, control or button copied onto several screens. The full map is in section 4. The worst copies:

- **Reminders has two different cards for the same reminders.** `SettingsTail.kt` has a "Reminders" card with "Daily log reminder", "Period coming soon", a 1-7 day stepper and "Notification detail". `SettingsBatch3.kt` has a second "Reminders" card ("Quiet, flexible reminders") with "Period expected", "Daily log nudge", pill, appointment and backup reminders, each with its own switch, time and day chips, plus a second copy of the 1/2/3 "days before" choice. The two cards write to the same settings through different view-model calls. Daily log and period reminders therefore have two switches and two day controls on one page.
- **"Mark pregnant dates"** appears on Calendar (as a large button above the calendar), on the quick log (centered text button), twice in the detailed log ("Pregnant dates" card plus another text button at the bottom) and in the log top bar area.
- **"Erase all data" / "Start fresh"** appears three times: "Erase all data and start over" inside the Data card, a separate "Start fresh" card right below it, and again on Diagnostics.
- **"Clinician summary"** has three buttons: Data and backup ("Clinic PDF"), About and diagnostics ("Clinician summary"), and the top of Patterns.
- **"Learn"** has two entry points (About and diagnostics card, plus the About-group "Open Learn"); **"Patterns"** has three (Charts header button, About and diagnostics card, Perimenopause card "See patterns").
- **"Open app updates"** appears twice on the Privacy screen, and both buttons only go back to the Settings group list, not to the updates card.
- **Averages and "how this is predicted"** are shown on Today (My cycles card), on the Charts tab sub-page (Cycles source card, Prediction basis card, Cycle summary card, Regularity card) and in Settings > Logging ("Learn from my history" switch, cycle length steppers).
- **Safety/estimate notes** ("predictions are estimates… not contraception") appear as the Today hero footer, the Today page footer, the fertile-window note, the prediction-basis footer, the onboarding summary note, the About amber box and the Learn disclaimer.

A calm app shows each fact once, in the place where the user needs it.

## 4. Duplicate map: one home for each thing

| Thing | Shown today on | Keep it on (one home) | Remove or turn into a link from |
|---|---|---|---|
| "How Willow predicts" (basis, certainty, ranges) | Today, Charts > Cycles sub-page | Charts > Cycles sub-page, as a one-row disclosure "How this is predicted" | Today (becomes 1 tap row), expanded card on Cycles |
| "Using your logs / your settings" cycle source | Today, Charts > Cycles sub-page, Settings > Logging switch | Settings > Logging (the "Learn from my history" switch) and a one-line caption on Cycles | Today card; the big card on Cycles |
| Cycle averages (avg cycle, avg period, variation, regular/varies) | Today "My cycles", Charts > Cycles sub-page ("Cycle summary", "Regularity") | Charts > Cycles sub-page, one card | Today card; duplicate Regularity card merged in |
| Daily tip | Today | Learn (top card "Tip for today") | Today |
| "Log past period" | Today, Charts > Cycles sub-page | Calendar (next to "Today") and the Cycles sub-page | Today |
| "Mark pregnant dates" | Calendar big button, quick log, detailed log (x2) | Calendar: one quiet row under the month; Log: one item in the top-bar menu (⋮) | Quick-log centered button, detailed-log card and bottom text button |
| Clinician summary | Patterns top, Data and backup ("Clinic PDF"), About and diagnostics | Data and backup ("Clinic PDF") and one link at the bottom of Patterns | About and diagnostics button |
| Learn | Charts? no: About and diagnostics, Settings > ? | Learn entry stays in Settings > About and diagnostics only | n/a |
| Patterns | Charts header button, About and diagnostics, Perimenopause card | Charts: a single "Patterns & insights" link row; Perimenopause card link stays | About and diagnostics button |
| "Open app updates" | Privacy (twice) | Privacy: one link that opens Settings > About and diagnostics | second button and bottom card |
| "Erase all data" | Data and backup (x2), Diagnostics | Data and backup, one red row at the bottom | Diagnostics card, duplicate Start fresh card |
| "What Willow stores" | Help, Diagnostics, Privacy (6 cards) | Privacy screen | Diagnostics card (becomes one-line link to Privacy) |
| Sleep and pain charts | Charts tab (Sleep, Pain) and Patterns (Sleep, Pain severity) | Patterns (it already has the richer version with severity) | Charts tab |
| Update banner and updates card | Today banner; Settings > About and diagnostics card | Settings > About and diagnostics ("App updates") | Banner becomes a slim line that opens the card directly (UX-11) |

## 5. Fix order: the smallest set that makes each page calm

Ordered by impact on "too much on one page", highest first. "Screens touched" shows how far each change reaches. Every change keeps every feature; nothing is deleted, only moved, merged, collapsed or hidden until relevant.

| Rank | Change | Main screens | Why it is this high |
|---|---|---|---|
| 1 | **UX-01 Today: cut to one job and one primary action** | Today | The home screen is the first thing Mango sees. It has up to 12 blocks and two buttons that do the same thing. |
| 2 | **UX-02 Reminders: one card, one control per reminder** | Settings > Reminders | Two cards for the same switches and two day controls. Worst page in the app. |
| 3 | **UX-03 Charts tab and Your cycles: two jobs, two clear pages** | Charts, Your cycles | 8 stacked chart cards, most empty for a new user; navigation buttons above the content; Delete on every history row; wrong tab name. |
| 4 | **UX-04 Log: one save model (tap the flow), no second Save button in quick view** | Quick log, detailed log | Two ways to save on one screen; a date card under a date top bar; actions repeated. |
| 5 | **UX-05 Settings top level: one summary line per group, whole card tappable** | Settings | Six bare titles hide what is inside and what is on; tap area is 30dp. |
| 6 | **UX-06 Logging: everyday numbers first, advanced and log groups folded** | Settings > Logging | 20 controls, 7 stars, 7 switches on one scroll. |
| 7 | **UX-07 Data and backup: ten buttons grouped into Backup, Share, Erase** | Settings > Data and backup | 10 equal buttons, a 7-line paragraph, two erase actions. |
| 8 | **UX-08 Privacy and lock: App lock first, Health Connect text collapsed** | Settings > Privacy and lock | Six lines of Health Connect text above App lock; a paragraph card for one link. |
| 9 | **UX-09 Language and About: one-row language picker, rows not buttons, no repeats** | Settings > Language and identity, About and diagnostics | Duplicate heading; 13 chips; 7 stacked buttons with duplicate links. |
| 10 | **UX-10 Header insets on sub-pages** | Patterns, Learn, Privacy, Diagnostics, Help, More, Import, Clinician | One-line fix per file; stops titles colliding with the clock. |
| 11 | **UX-11 Update banner and the settings route** | Today, Privacy | Banner opens the wrong page and is as big as a content card. |
| 12 | **UX-12 Calendar: grid first, quieter secondary rows** | Calendar | Medium clutter above and below the grid. Do this on top of the 1.5.2 calendar fix. |
| 13 | **UX-13 Patterns: insights first, hide empty cards, move export to the bottom** | Patterns | 12+ cards, many empty; export button is the first button. |
| 14 | **UX-14 Learn: short disclaimer, collapsed library** | Learn | 15 rows in two cards plus a 4-line disclaimer on top. |
| 15 | **UX-15 Privacy screen and Diagnostics: remove copies, collapse detail, make links honest** | Privacy, Diagnostics | Six long cards; content repeated elsewhere; two dead-end update links. |
| 16 | **UX-16 Touch targets and contrast** | All screens | Chips are 40dp tall; Settings rows are 30dp; a few label colours fail 4.5:1. |
| 17 | **UX-17 Small screens: Help, More, Import, Clinician, Onboarding, Undo row** | Rest | Low clutter today; small tidy-ups and checks. |
| 18 | **UX-18 Dark theme** | Theme + all screens | Separate project: make the palette follow the system. |
| 19 | **UX-19 Short strings in 12 languages** | All new copy | Every new line must exist in all 12 languages. |

If only the top four are built, the app reads as calm on the screens Mango uses most: Today, quick log, Charts and Reminders.
## 6. Screen-by-screen review

Each section gives: the file, the page's one job, the primary action, what is on the page today, what hurts, and the new order from top to bottom. Items that move name their destination.

### 6.1 Today (`TodayScreen.kt`, lines 60-718)

**One job:** "Where am I in my cycle today?" and "Log today".
**Primary action today:** none. The nearest thing is a two-button row inside the Daily log card, and both buttons do the same thing.

**What is on the page today (non-pregnant, default goal, fertility shown):** up to 12 blocks.

1. Header: logo, "Willow", greeting, date (4 elements, two lines on the right).
2. Simple-mode card (only in simple mode).
3. Tracking note strip (only when set).
4. Update banner: label, title, hint, "Not now", "Update" (only when an update is waiting).
5. Hero card: phase pill, "Chance of pregnancy: X", a 250dp ring with 4 lines of text inside, 3-item legend, TTC message box (TTC goal only).
6. Two countdown cards side by side: "Next period" (label, "in 12 days", "Estimate 4 – 8 Jan") and "Ovulation" (label, "in 4 days", "Estimate …").
7. Fertile window card: icon, label, range, "Most likely … ovulation estimated around …", a second chance pill, 2-line note.
8. Contraception note (contraception goal only).
9. Daily log card: icon, "Daily log", "How are you today?", subtitle, **[Log today] [Log period]**, "Log a past period". When logged: up to 8 chips plus a "+N" chip.
10. Tip card: icon, label, title, 2-3 line body.
11. Prediction basis card: label, explanation line, certainty pill, ranges line, late note when late, irregular note when irregular, footer line.
12. Cycle length source card: label, "Using your logged history…", note, "Use my settings instead" button.
13. My cycles card: title, Regular/Varies badge, 3 stats with captions, "Open calendar", "View cycle history".
14. Footer disclaimer.

In pregnancy goal the page becomes: header, [banner], Pregnancy card, daily log card (moved up), Prediction basis card, footer.

**What hurts**

- **The main action is buried.** The daily log buttons sit after the hero, two countdowns and the fertile window: roughly the third screen of content on a 390dp phone. The page asks for a scroll before it offers the one thing done every day.
- **Two primary buttons do the same thing.** "Log today" and "Log period" both call `onOpenLog(today)`. "Log period" is a different label for the identical action; a third link, "Log a past period", opens the date dialog.
- **The same estimate is told four times.** The ring says "Period in 12 days · 4 Jan". The next-period card says "in 12 days · Estimate 4 – 8 Jan". The ovulation card says "in 4 days · Estimate 26 Dec – 1 Jan". The fertile window card repeats the ovulation estimate, the range and the chance (a second time after the hero's "Chance of pregnancy: X").
- **Three cards repeat other pages.** The prediction basis card and the cycle length source card are copies of content on the Charts > Cycles sub-page; the source card also copies the "Learn from my history" switch in Settings > Logging. The My cycles card repeats the averages on the Cycles sub-page, and its "View cycle history" button lands on the Charts tab, not on the cycle history (that is a wrong destination, hidden by the clutter).
- **Dense cards.** Six cards carry three or more lines of bodySmall text each. With 12 cards the page is 4-5 phone screens long. Scroll fatigue is the reason it "feels like a lot going on".
- **The update banner is as heavy as a content card** and its "Update" button opens the top-level Settings group list, not the updates card (see 6.3).
- **Header is crowded.** "Good afternoon" plus "Wednesday, 23 December 2026" in a right-aligned column next to the "Willow" wordmark. On long dates in German, Portuguese, Russian or Turkish this column wraps or squeezes the title.

**Fix**

Move off Today (all destinations named):
- Tip card → top of Learn ("Tip for today", the same phase tip). Today gets one calm screen and Learn gets a reason to be opened.
- Prediction basis card → becomes a collapsed one-row disclosure on Today: "How this is predicted · Steady estimate" with a chevron; tap expands the same card in place. Nothing is lost from Today, and nothing needs a new page.
- Cycle length source card → removed from Today. Its switch already lives in Settings > Logging ("Learn from my history"). On the Cycles sub-page it becomes a one-line caption in the summary card.
- My cycles card → removed from Today. Its three numbers and the Regular/Varies badge merge into the single summary card on the Cycles sub-page.
- "Log a past period" → removed from the daily log card. It lives on Calendar (next to "Today") and on the Cycles sub-page.
- Fertile window card → removed as a card. Its one new fact, "Most likely 26 – 28 Dec · ovulation around 29 Dec", becomes the second caption line of the Ovulation countdown card. The chance line stays once, in the hero. The safety note ("Fertile days are an estimate…") merges with the one footer line.

Merge:
- The two countdown cards and the fertile-window card become one "Next up" row of two compact cards (Next period, Ovulation). For goals without fertility, Next period takes the full width.
- The two daily log buttons become one primary button, "Log today" (or "Edit today's log" if something is logged).
- Header: greeting and date share one left-aligned line under the wordmark: "Good afternoon · 23 December". The wordmark keeps the left side.

**New Today, top to bottom**

1. **Header:** logo, "Willow", one line: greeting · date.
2. **Simple-mode "More screens" card** (simple mode only, unchanged).
3. **Slim update bar** (if an update is waiting): "Update 1.5.2 (build 142) is ready" + [Update] + ×. See 6.3.
4. **Tracking note strip** (only when set, unchanged).
5. **Hero card:** phase pill, "Chance of pregnancy: X" (fertility goals only), ring, legend, TTC message (TTC goal only).
6. **Daily log card:** icon, label, "How are you today?" or "Today's log", one line of helper text, chips when logged, **one** full-width primary button "Log today"/"Edit today's log". This is the only primary-coloured button on the page.
7. **Next up row:** *Next period* card (label, countdown, estimate range) and, when fertility is shown, *Ovulation* card (label, countdown, "Most likely 26 – 28 Dec", "ovulation around 29 Dec"). Short line under the row for contraception-only goals: "Fertile days and chance are hidden in this mode."
8. **"How this is predicted · Steady estimate"** disclosure row (collapsed by default; expands to the existing prediction basis content).
9. **Footer disclaimer:** one line.

Result: from 12 blocks to 6, from 2-3 screens before the main action to one tap away, and from 7 buttons to 3 ("Log today", the disclosure row, and the banner if it is there).

Pregnancy goal: header → slim banner → Pregnancy card (week, due date, appointments; one "Open Settings" button that opens Settings > Logging where the due date is set) → Daily log card (one button) → "How this is predicted" disclosure → footer.

**Acceptance checks (390dp phone, default font, light and dark system setting)**
- Main action ("Log today") is visible without scrolling on first open with no update banner, or after at most one small scroll when the banner is shown.
- Only one button on the page uses the filled primary colour.
- The words "Estimate" and the chance value each appear once on the page outside the expanded disclosure.
- "How this is predicted" opens and closes in place; the page keeps its scroll position.
- No "Log period" or "Log a past period" text remains on Today.
- With no logs at all, the page still shows the hero, the log button and the footer, nothing else broken.

### 6.2 Quick log and detailed log (`LogScreen.kt`, lines 66-1139)

**One job (quick view):** record today's flow in one tap; details are optional.
**One job (detailed view):** add any extra field the user wants.

**What is on the quick view today, top to bottom**

1. Top bar: back arrow, "Today", subtitle "Cycle day 1 · Period phase · Period day".
2. "Quick log" card: label, "23 December 2026", "Just the period. Add more details if you want them."
3. Saved/Undo row after a tap: sage card, "Medium saved for this day.", "Undo".
4. Period card: "PERIOD" label, 4 chips (Spotting, Light, Medium, Heavy), 3-line hint.
5. Add-details card: 3-line paragraph listing all the fields, [Add more details] button.
6. "Mark pregnant dates" centered text button (pregnancy colour).
7. "Delete this period" centered text button (red; only when the day is in a logged period).
8. Bottom bar: full-width primary "Save log" / "Save changes".

**What hurts**

- **Two save models on one screen.** Tapping a flow chip saves at once. The bottom "Save log" button also saves. After the one-tap save the card says "saved" while the biggest button on screen still says "Save changes". A user cannot know whether the tap was enough.
- **The date is shown twice.** The top bar says "Today"; the card below repeats "23 December 2026".
- **Six lines of instructions around one control.** The quick card subtitle, the 3-line flow hint and the 3-line "add details" paragraph all explain the screen. On a phone that is a third of a screen of text before the first chip.
- **A loose destructive action in the scroll**, right where the thumb travels to reach the bottom button. "Delete this period" is red, centered, and sits between the content and the primary button.
- **"Mark pregnant dates" appears twice in the detailed view** (a card with a text button, and a full-width text button near the bottom) and once more in the quick view. Three copies of a rarely used action.
- **The saved/Undo row pushes the chips down** exactly when the user has just tapped one. The chip under the finger moves.
- **The detailed view has 20+ stacked cards** (flow, pregnant, symptoms, mood, discharge, ovulation test, sex, water, temperature/weight, six optional groups, pregnancy appointment, note), a "Quick view" button at the top and a second "Back to quick view" button at the bottom. Nothing is collapsed, although Settings > Logging has a per-group favourite star that is not used for folding.
- **Temperature and Weight fields sit side by side.** At 390dp each field is about 163dp; with a suffix ("°C", "kg") and a translated label, long languages clip at default size and break at large font.

**Fix**

Quick view:
- Delete the "Quick log" card. Put the full date in the top-bar subtitle: "23 December 2026 · Cycle day 1 · Period phase". The relative title ("Today") stays as the title.
- Move the saved/Undo row below the Period card, so the chips never move when it appears. Keep it one row: message left, "Undo" button right.
- Shorten the flow hint to one line: "Tap to save. Spotting does not count as a period day." (new string key, 12 languages; the full explanation already exists in Help). Keep the chips at least 48dp tall (UX-16).
- Replace the 3-line "add details" paragraph with one row: title "Add details" plus subtitle "Symptoms, mood, note and optional groups". Keep the button full width: [Add details]. Tapping opens the detailed view.
- Replace the bottom "Save log" button with a bottom **Done** tonal button that closes the screen. In the quick view every choice already saved on tap, so there is nothing left to save. This makes the flow chips the one obvious primary action.
- Move "Mark pregnant dates" and "Delete this period" into a top-bar overflow menu (⋮, 48dp): "Mark pregnant dates" and, when the day is in a logged period, "Delete this period" (red). Both dialogs stay exactly as they are.

Detailed view:
- Top bar: same title and subtitle, same ⋮ menu (so both actions exist in both views).
- Remove the "Pregnant dates" card (duplicate of the menu item) and the bottom "Mark pregnant dates" text button and the bottom "Delete this period" text button.
- Keep all fields and all groups. Show favourite groups (the stars from Settings > Logging) expanded first, unchanged. Show the other enabled groups as collapsed rows ("Sleep & movement · 2 added", "Pain · none") that expand in place on tap. This keeps every field reachable with one extra tap and cuts the default scroll by about half.
- Keep the top "Quick view" text button; remove the duplicate bottom "Back to quick view" button.
- Stack Temperature and Weight vertically, full width.
- Keep the bottom "Save changes" primary button in detailed view only. Keep the "Period day" switch only in detailed view, as today.
- Keep the future-day amber card at the top unchanged.

**New quick view, top to bottom**

1. Top bar: back, "Today" / "23 December 2026 · Cycle day 1 · Period phase", ⋮ menu.
2. Future-day card (future dates only).
3. **Period card:** "PERIOD", four 48dp chips, one-line hint. Tapping saves at once.
4. Saved/Undo row (only right after a tap).
5. **Add details** row: [Add details] button with a one-line subtitle.
6. Bottom bar: **Done**.

**Acceptance checks**
- Quick view fits on one 390dp screen with no scrolling at default font (the four chips and the Add details button are visible together).
- Tapping a flow chip saves and shows the Undo row below the Period card; the chip does not move.
- Undo restores the previous state and the Undo row disappears.
- There is no "Save log" button in the quick view. In detailed view the bottom button says "Save changes" and saves.
- ⋮ opens both "Mark pregnant dates" and "Delete this period"; both still work in quick and detailed views.
- In detailed view, collapsed groups expand in place and keep their values after expanding and collapsing.
- "Delete this period" no longer appears in the middle of the scroll.

### 6.3 Update banner (`TodayScreen.kt`, lines 142-171)

**One job:** tell the user an update is ready and get them to it in one tap.
**Today:** a full card under the header with a label ("UPDATE AVAILABLE"), a bold line ("Willow 1.5.2 (build 142) is ready."), a hint line ("Open Settings and tap Check for updates to download and install it."), and two buttons, "Not now" and "Update". "Update" calls `onOpenSettings`, which switches to the Settings tab at the group list. The actual "Check for updates" button is two taps deeper (Settings > About and diagnostics). "Not now" dismisses until the next check.

**What hurts:** the banner tells the user to go to Settings and find a button, which is three steps; its button opens the top of Settings, not the updates card; the card is as tall as a content card and pushes the hero down.

**Fix**
- Make the banner a slim bar directly under the header: "Update ready · 1.5.2 (build 142)" on the left, [Update] small filled button and a 48dp × close icon on the right. One line of text, no hint line, no label.
- [Update] opens Settings with the About and diagnostics group already open and the App updates card at the top (see UX-11 and UX-05 for the route parameter). From there one tap on "Check for updates" (or start the check automatically if `UpdateManager` allows it) downloads and installs. Do not start a download without the tap.
- × dismisses for this build (keep the existing dismiss behaviour).
- Delete the "Open Settings and tap Check for updates" hint string from the banner; keep it in the updates card.

**Acceptance checks:** banner is one line tall; "Update" lands on the App updates card with the group title "About and diagnostics" at the top; × removes the banner until the next update; no change to the update check itself.
### 6.4 Calendar (`CalendarScreen.kt`, lines 51-470)

**Note for the 1.5.2 chat:** this screen is being changed right now for the calendar fix. Apply the changes below on top of that fix; do not start from 1.5.1's file. Everything else in this review is independent of Calendar.

**One job:** see this month's period, predicted and fertile days, and tap a day to log it.
**Primary action today:** none clear. The most prominent button above the calendar is an outline button, "Mark pregnant dates".

**What is on the page today, top to bottom**

1. Header: "Calendar", "Tap any past or present day to open its log.", "Today" text button.
2. Full-width outlined **"Mark pregnant dates"** button above the calendar (pregnancy blue).
3. Month card: month header with two 48dp arrows, weekday row, 6 week rows, legend of 7 swatches in up to 3 lines (Period, Predicted, Fertile, Range, Ovulation, Today, Pregnant).
4. Pregnant ranges card (only when ranges exist).
5. "This month" card (pink): "5 predicted period days and 6 fertile days in December 2026." A full card saying what the grid above already shows.
6. "Coming up" card: label, "Next predicted periods", three rows of two lines each ("Wed 20 Jan – Sun 24 Jan" and "Estimate … · ovulation around …").

**What hurts**

- **A rare action sits in the best spot.** "Mark pregnant dates" is the first button under the title, before the month grid, always visible for every user and every goal. It pushes the calendar down by about 70dp. Most users never use it.
- **The legend is 7 items.** On a 390dp phone the legend wraps to 2-3 lines of 12sp text under the grid. "Range", "Today" and "Pregnant" are rare states; "Today" is also a button in the header.
- **"This month" is a card that repeats the grid.** Remove the card; the two numbers are useful as a one-line caption.
- **"Coming up" is dense.** Three rows with a second line that includes both the estimate range and the ovulation estimate; the ovulation estimate is already on Today and in the ring.
- **Day cells are about 40dp** (cell about 46dp minus 3dp padding on each side), slightly under the 48dp target. Cells are small on a 390dp phone; a mistap opens the wrong day's log. Keep the visual size, make the whole cell tappable including its padding.

**Fix**

- Move **"Mark pregnant dates"** off the top: put it, together with "Log past period", in a quiet row of two text buttons directly under the month card. Long translations may wrap to two lines; that is fine.
- **Legend:** show the four common swatches (Period, Predicted, Fertile if shown, Ovulation if shown) and a "Legend ▾" text toggle that reveals Range, Today and Pregnant. State stays available; lines drop from 3 to 1-2.
- **This month:** replace the pink card with one caption line under the legend: "December: 5 predicted period days · 6 fertile days". Use the existing `calendar_month_summary` / `calendar_month_empty` strings.
- **Coming up:** keep the card and the three rows; trim the second line to "Estimate <range>" (drop "· ovulation around …" from the second line, since ovulation is not marked in future months on this grid).
- **Day cells:** make the tap target fill the full cell including the 3dp padding (move padding inside the clickable), and set a minimum touch size of 48dp via `Modifier.minimumInteractiveComponentSize()` or equivalent; check the 7-column row still fits at 390dp and at 200% font.
- **Pregnant ranges card** stays as is when ranges exist.

**New Calendar, top to bottom**

1. Header: "Calendar", subtitle, "Today" text button.
2. **Month card first:** month header, weekday row, day grid, legend (4 swatches + Legend toggle).
3. Caption line: "December: 5 predicted period days · 6 fertile days".
4. Quiet row: "Log past period" · "Mark pregnant dates".
5. Pregnant ranges card (when ranges exist).
6. "Coming up" card (3 rows, one estimate line).

**Acceptance checks**
- On first open the month grid starts within the top ~180dp of the screen (below the header); no full-width button sits between title and grid.
- "Mark pregnant dates" and "Log past period" both open their dialogs from the quiet row.
- The legend shows 4 swatches and the "Legend" toggle reveals the other 3.
- Tapping any day opens that day's log; the tap area of each day is at least 48dp in both directions; no day overlaps its neighbour's tap area.
- In German or Portuguese at default font, the quiet row and the legend do not overlap the Coming up card.

### 6.5 Charts tab (`CyclesScreen.kt` charts view, lines 69-167, 460-757)

**Note on names:** the bottom tab is labelled "Cycles", the screen title is "Charts", and the sub-page is "Your cycles" behind a button called "Cycles". Three labels, two ideas.

**One job:** see cycle length and period length at a glance and explore trends.
**Primary action today:** none on the content. The first row is two navigation buttons ([Cycles] filled, [Patterns] tonal).

**What is on the page today**

Header ("Charts", "Charts from your logged days."); a row of two 48dp buttons, Cycles and Patterns; then eight chart cards in one column: Cycle length, Period length, Flow mix, Symptom by cycle day, Sleep, Temperature, Weight, Pain; then a footer line.
Every card renders even with no data: a new user sees eight empty cards, each with a label and "No data yet". Screen `14-charts-lower.png` shows the lower half of that stack.

**What hurts**

- **Eight cards is a long scroll, and most are empty early on.** Charts that need optional data (Sleep, Temperature, Weight, Pain) show empty boxes instead of hiding.
- **Sleep and Pain charts duplicate the Patterns screen**, which has a sleep average/chart and a richer pain severity breakdown. Two homes for the same data.
- **Two navigation buttons take the top of the page.** Neither is the job of a charts page; they are links to other pages. The filled primary button ("Cycles") looks like the main action of a page whose content is charts.
- **Name mismatch** between tab, title and sub-page (see above).

**Fix**

- **Rename the bottom tab to "Charts"** (change `root_tab_cycles` to "Charts" in 12 languages). Tab = Charts, screen title = Charts, sub-page = "Your cycles". The sub-page becomes secondary by design.
- **Remove the two buttons from the top.** Put "Your cycles" as a text button on the right of the header row (same pattern as "Today" on Calendar). Put a single link row at the bottom: "Patterns — trends and insights ›" (opens the Patterns screen).
- **Keep on Charts only the four cycle charts:** Cycle length, Period length, Flow mix, Symptom by cycle day. Hide any chart card that has no data. If none has data, show one card: "Charts appear after you log your first period." with a text button "Log past period" (opens the same dialog that the Cycles sub-page has today; needs the dialog hoisted to this screen).
- **Move Temperature and Weight charts to Patterns** (new "Vitals" section, collapsed by default, see 6.7). Sleep and Pain stay only on Patterns; remove them from Charts.

**New Charts tab, top to bottom**

1. Header: "Charts", "Charts from your logged days.", "Your cycles" text button.
2. Cycle length chart (if data).
3. Period length chart (if data).
4. Flow mix chart (if data).
5. Symptoms by cycle day (if data).
6. One empty card if all four are empty.
7. Link row: "Patterns — trends and insights ›".
8. Footer.

**Acceptance checks**
- A brand-new install shows the header, one empty card and the Patterns link; no stack of empty chart cards.
- With three logged cycles, the page shows Cycle length and Period length first, then Flow mix only if flow was logged, then Symptoms only if symptoms or moods were logged.
- Tapping the tab says "Charts" and the title says "Charts". The sub-page title says "Your cycles".
- Sleep, Pain, Temperature and Weight are absent from Charts and present on Patterns.

### 6.6 "Your cycles" sub-page (`CyclesScreen.kt`, lines 168-458)

**One job:** averages and the full history of logged cycles.
**Primary action today:** a full-width filled button "Log past period" at the top (a data-entry action, not the job of the page).

**What is on the page today:** back arrow, "Your cycles", subtitle; [Log past period] full-width primary; Cycle length source card; Prediction basis card; Cycle summary card (three stats with captions + typical note); Regularity card (coloured surface with title and 2-line body); Cycle history card (one row per cycle: date, summary, a red "Delete" text button on every row, a "Now" pill on the current one); footer.
That is four cards of statistics before the list, and two of them state the same averages ("Cycle length source" and "Cycle summary"). Every history row carries a red Delete button.

**Fix**

- **Merge the four top cards into one summary card:** three stats (average cycle, average period, variation) with short captions; one status line with the coloured icon from the Regularity card ("Regular: cycles vary by 2 days" / "Cycles vary: …" / "Keep logging"); and one quiet line "Using your logged history (4 cycles) · Change in Settings" where the link opens Settings > Logging. The "Learn from my history" switch itself stays only in Settings > Logging.
- **"How this is predicted" disclosure row** directly under the summary card; tap expands the existing Prediction basis card in place. Same component as Today.
- **"Log past period"** moves from a full-width primary button to a text button on the right of the header row.
- **Cycle history:** remove the red text button from each row; each row gets a 48dp overflow icon (⋮) that opens a small menu with "Delete period" (red) → existing confirmation dialog. Row tap still opens that cycle's start day log.
- Keep every delete path and confirmation text.

**New order, top to bottom**

1. Header: back, "Your cycles", subtitle, "Log past period" text button.
2. Summary card: three stats, status line, "Using your logged history · Change in Settings".
3. "How this is predicted" disclosure (expands Prediction basis).
4. Cycle history card: rows with date, summary, "Now" pill, ⋮ menu.
5. Footer.

**Acceptance checks**
- Averages are shown once on the page.
- No red "Delete" text is visible until the ⋮ menu is opened.
- Deleting a cycle still asks for confirmation and removes the period days.
- "Change in Settings" lands on Settings > Logging.
- "Log past period" still opens the date dialog and saves a past period.

### 6.7 Patterns (`PatternsScreen.kt`, lines 55-472)

**One job:** plain-language insights and trends from the days logged.
**Primary action today:** the first button is "Clinician summary" (outlined, full width).

**What is on the page today:** header; no-data card if nothing is tracked; [Clinician summary] full-width; "Insights" title and subtitle; one card per insight (label, title, body, basis; cards without enough history render in a grey "not enough history" state); Cycle variation card; Sleep card (average + bar chart or hint); Exercise card; Pain severity card (three blocks with three bars each); Cravings & appetite card; Body card (skin, digestion, libido); Perimenopause signs card; footer. That is 12 or more cards, several of them long, and several empty.

**What hurts**

- **The export button is the first button on a trends page.** "Clinician summary" takes the best spot and duplicates the "Clinic PDF" button in Data and backup and the "Clinician summary" button in About and diagnostics.
- **Empty cards are shown instead of hidden.** With little data the page is a column of "Not logged yet" cards. The screenshot set has no Patterns capture (see section 11), but the code renders every card unconditionally.
- **Very long page.** Pain severity alone is three labelled blocks with three rows each; Cravings & appetite and Body hold 2-5 sub-blocks in single cards. The page is easily 6-8 screens.
- **Overlap with Charts:** sleep and pain are charted in both places.

**Fix**

- **Move "Clinician summary" to the bottom** as a single link row. Keep the export buttons in Data and backup ("Clinic PDF") and on this bottom row; remove the third copy from About and diagnostics.
- **Hide cards with no data.** Show a card only when its values exist. When none of the trend sections has data, show **one** card with the existing "no data" text plus one line naming what to log (sleep, exercise, pain, cravings, skin, digestion, libido, menopause signs) and keep the footer.
- **Insights first.** Show insight cards that have enough history; replace all "not enough history" cards with one placeholder row: "More insights after 2 logged cycles."
- **Top-level order:** Insights → Cycle variation → Sleep & movement (Sleep, Exercise) → Pain → **Vitals** (Temperature, Weight — moved from Charts as a collapsible section with the two bar charts) → **More trends** collapsible section: Cravings & appetite, Body, Perimenopause signs, each a collapsed row that expands in place and is shown only when it has data.

**New Patterns, top to bottom**

1. Header: back, "Patterns", subtitle.
2. One "no data" card (only when almost nothing is logged).
3. "Insights" title and subtitle + insight cards that have enough history (or the one placeholder row).
4. Cycle variation card.
5. Sleep & movement: Sleep card, Exercise card (each only if data).
6. Pain severity card (only if data).
7. "Vitals" accordion: Temperature, Weight (each only if data).
8. "More trends" accordion: Cravings & appetite, Body, Perimenopause signs (each only if data).
9. Link row: "Clinician summary ›".
10. Footer.

**Acceptance checks**
- With a fresh log (one day), the page is at most two screens long: header, one placeholder/insight line, the sections that have data, footer.
- No card shows an empty chart.
- "Clinician summary" is the last row and opens the same screen as before.
- Temperature and Weight charts appear under "Vitals" collapsed; expanding works in place.
### 6.8 Learn (`LearnScreen.kt`, lines 56-456)

**One job:** find a short health answer offline.
**Primary action today:** none; the page opens with a warning box.

**What is on the home today:** header (back, "Learn", "Short health articles and a simple guide. Works offline."); an amber box with the full 4-line disclaimer; "Ask the guide" card with a 2-line subtitle and four flow rows (title, summary, arrow); "Health library" card with "11 articles" and eleven rows (title, summary, arrow); a footer line listing every source name inline.

**What hurts**

- **The full disclaimer is the first thing on the page**, before any content, and the same amber box is shown again at the top of every article and every guide flow. Three screens repeat a four-line warning.
- **15 rows in two cards is a long scroll** (about 2.5 screens before the sources line). The four guide flows are the quick win and should not be followed by 11 article rows in an expanded list.
- **The article rows repeat a summary each**; the row summary duplicates the first lines of the article.

**Fix**

- Home: replace the amber disclaimer box with one quiet line at the top: "General information, not medical advice." (new short string, 12 languages). Keep the full disclaimer in the article view and in the guide outcome, once each.
- "Ask the guide": keep the four flows; shorten the subtitle to one line ("Four short questions. No AI, no internet.").
- "Health library": start collapsed as a single row: "Health library · 11 articles ▾". Tap expands the eleven article rows in place (same rows, same summaries).
- Keep the sources line and the footer.

**New Learn, top to bottom**

1. Header: back, "Learn", subtitle.
2. One-line note: "General information, not medical advice."
3. "Ask the guide" card: one-line subtitle, four flows.
4. Collapsed row: "Health library · 11 articles ▾" (expands to the eleven rows).
5. Sources line and footer.

**Acceptance checks:** home is at most 1.5 screens tall at default font; the library expands and collapses in place; every article and guide flow still opens; the full disclaimer is still visible in each article and guide outcome.

### 6.9 Settings top level (`SettingsScreen.kt`, lines 389-417)

**One job:** pick the group that holds the setting you want.
**What is there today:** "Settings", "Private by design. Everything stays on this phone.", then an extra line "Choose a group to open its settings.", then six cards, each with a title and a chevron and no other information.

**What hurts:** the page is visually calm but blind: six bare titles, no hint of what is inside or what the current state is. The clickable area is only the text row inside the card (about 30dp tall), not the whole card, so taps on the card padding do nothing. "Choose a group to open its settings." repeats what the chevrons say.

**Fix**
- Remove the "Choose a group…" line (or keep the string only if used elsewhere).
- Make each group card 64dp tall with **title plus a one-line grey summary of the current state**, and make the whole card clickable (48dp+ target). Summaries are composed from existing state and existing wording:
  - Logging: "Track my cycle · 28-day cycle"
  - Reminders: "No reminders on" (or "2 reminders on")
  - Privacy and lock: "App lock off · Health Connect off"
  - Data and backup: "Automatic backup on" (or "Automatic backup off")
  - Language and identity: "System default · Use \"you\" only"
  - About and diagnostics: "Version 1.5.1 (build 141)"
- Cards stay in the same order.

**Acceptance check:** tapping anywhere on a group card opens it; each card shows a state summary in the current language; the page still fits on one 390dp screen with six cards.

### 6.10 Settings > Logging (`SettingsScreen.kt` lines 430-565 + `SettingsTail.kt` log groups + `SettingsBatch3.kt` simple mode)

**One job:** set the cycle numbers and what you track.
**What is on the page today (one scroll):**
- Card 1 "CYCLE & GOAL": "Your goal" with 5 chips over three lines; goal description; divider; Cycle length stepper; Period length stepper; "Learn from my history" switch; Luteal phase stepper; "Last period started" row (opens calendar dialog); when goal is Pregnancy: due-date row and note; a mode note.
- Card 2 "SIMPLE MODE": switch, explainer, note.
- Card 3 "LOG GROUPS": label, text, seven rows each with a favourite star button, a label, a description and a switch, plus a footnote.
- Total: about 20 controls, 7 star buttons, 7 switches, 4 chip/stepper controls, three cards, four-plus screens.

**What hurts:** two different jobs share one page: "the numbers for my cycle" and "which optional log groups and stars". "Luteal phase" and "Learn from my history" are advanced prediction controls shown at the same level as the cycle length everyone edits. "Last period started" is a date, hidden as a row in the middle of a long card.

**Fix**

- **Card "Your cycle":** Goal chips; goal description; then the three everyday inputs: **Last period started** (row with edit icon, opened as today), Cycle length stepper, Period length stepper; when the goal is Pregnancy, the due-date row follows. Then a collapsed disclosure row **"Prediction settings"** that expands to hold "Learn from my history" switch and Luteal phase stepper with their existing subtitles.
- **Card "Log groups"** becomes one row: **"Log groups · 7 of 7 on ›"** opening a new sub-page inside Settings (same back-arrow pattern): header "Log groups", the explainer line, the seven star + label + description + switch rows exactly as today, and the footnote. All seven stars and switches keep working there.
- **Simple mode:** stays as the last, compact card on Logging: title, one-line explainer, switch; keep the note as one line.

**New order, top to bottom:** header "Logging" → Your cycle card (goal, goal description, last period started, cycle length, period length, [due date]) → "Prediction settings" disclosure (learn from history, luteal phase) → Log groups row → Simple mode card.

**Acceptance checks:** the default view shows no luteal phase stepper and no star rows; "Prediction settings" expands in place and both controls work; "Log groups" opens the sub-page, every switch and star still saves; Back returns to Logging with the scroll position kept.

### 6.11 Settings > Reminders (`SettingsTail.kt` lines 100-200 + `SettingsBatch3.kt` FlexibleRemindersCard)

**One job:** choose which reminders are on and when they fire.
**What is on the page today:** two cards, both labelled "REMINDERS".
- Card 1 (legacy, `SettingsTail.kt`): "Daily log reminder" switch; "Period coming soon" switch; a 1–7 day stepper when period reminder is on; "Notification detail" title, subtitle, three chips, description, a two-line local-notifications note.
- Card 2 (`SettingsBatch3.kt`): "Quiet, flexible reminders" title, explainer, bullet summary ("• No reminders are on."), "Silence all" button; "Period expected" switch + time button + seven weekday chips + a row of 1/2/3 "days before" chips; "Daily log nudge" switch + time button + weekday chips + "skip if already logged" switch; "Pill or contraception" switch + time + weekday chips; "Appointment" switch + time + weekday chips; "Backup reminder" switch + time + weekday chips; "Quiet hours" switch + from/to buttons.
- Everything is visible (some only when switched on), but both cards start with switches for the same daily and period reminders, and the "days before" choice exists twice (stepper 1–7 and chips 1/2/3), writing the same setting through two paths.

**What hurts:** this is the worst page in the app. Two headings called "Reminders", two different controls for the same two reminders, ten-plus switches and chips in one scroll, and a summary that repeats the switches. A user cannot tell which "Daily log reminder" switch is the real one.

**Fix**

- **Delete the legacy REMINDERS block in `SettingsTail.kt`** (the whole `if (section == "REMINDERS") item { … }` from `settail_daily_log_title` to `settail_reminders_local_note`). Keep the strings that `SettingsBatch3` still uses; the unused ones stay in the resources for translation safety.
- **Keep one card, "Reminders"** based on the existing FlexibleRemindersCard. Replace its title/explainer/summary block with one status line: "No reminders on" or "2 reminders on" (from `ReminderPlan.describe` first line or a count), plus the "Silence all" / "Turn on" button when relevant.
- **One row per reminder, collapsed when off:**
  1. Period expected — switch; when on: time button, weekday chips, **days before** stepper 1–7 (the existing stepper; remove the separate 1/2/3 chips).
  2. Daily log nudge — switch; when on: time button, weekday chips, "Skip if already logged" switch.
  3. Pill or contraception — switch; when on: time button, weekday chips.
  4. Appointment — switch; when on: time button, weekday chips.
  5. Backup reminder — switch; when on: time button, weekday chips.
- **"Quiet hours"** stays in the same card (no second "Reminders" heading): switch, then from/to buttons when on.
- **"Notification detail"** moves to **Privacy and lock** as its own card "Lock screen notifications" (three chips, description, the local-notifications note). It is a privacy choice and belongs next to App lock.
- Keep every time dialog, weekday chip behaviour, silence-all behaviour and `ReminderPlan` summary logic.

**New Reminders, top to bottom (default state, all off)**
1. Header "Reminders".
2. Status line ("No reminders on").
3. Period expected row (switch only).
4. Daily log nudge row (switch only).
5. Pill row (switch only).
6. Appointment row (switch only).
7. Backup row (switch only).
8. Quiet hours row (switch only).
The page fits on one screen when all reminders are off, instead of 4-5 screens.

**Acceptance checks:** only one switch controls the daily log reminder and one controls the period reminder; turning a reminder on reveals its time, days and (for period) days-before controls under its own row; the page is one screen tall with all reminders off; "Notification detail" is found on Privacy and lock and still changes lock-screen wording; "Silence all" still silences everything and "Turn on" restores.

### 6.12 Settings > Privacy and lock (`SettingsTail.kt` lines 230-420 + Privacy card, plus new notification card)

**One job:** lock the app, and decide what leaves the phone.
**What is on the page today:** Health Connect card (switch + two paragraphs, eight lines, + "how to turn it off" note); App lock card (switch + two-line hint, buttons "Lock now"/"Change PIN" when on); Privacy card (a sentence + full-width "Open privacy screen" button).

**What hurts:** Health Connect's long explanation takes the top of the page, before App lock; the two paragraphs repeat what the rationale dialog and the Privacy screen already say; the Privacy card is a paragraph plus a big button for a simple link.

**Fix**

- Order: **App lock** (switch, hint, and when on the existing lines and Lock now / Change PIN buttons) → **Lock screen notifications** (moved from Reminders) → **Health Connect** (switch + one-line subtitle; when on, the existing status line, "Sync now" button and last-sync message; a text link "What is shared? ›" opens the Privacy screen; remove the two long paragraphs, the wording already lives in the Health Connect rationale dialog and on the Privacy screen) → **Privacy** row: "Privacy screen — what stays on this phone ›" (no paragraph, no button).

**Acceptance checks:** App lock is the first card; the Health Connect switch still opens the rationale dialog before the permission screen; "What is shared?" lands on Privacy; the Privacy row opens the Privacy screen; notification detail chips work from here.

### 6.13 Settings > Data and backup (`SettingsTail.kt` lines 430-620 + Your data card, `SettingsBatch3.kt` StartFreshCard)

**One job:** back up and restore the data, and export something to share.
**What is on the page today:**
- Card "YOUR DATA": a 3-line intro; a 2×2 grid of buttons (Share, Save backup, Logs CSV, Cycles CSV); full-width "Restore from backup"; a row of two (Import, Clinic PDF); a **7-line paragraph** explaining every button; red text "Erase all data and start over".
- Card "ENCRYPTED LOCAL BACKUP": auto-backup switch; a 4-line paragraph; note.
- Card "START FRESH": label, explainer, outlined "Start fresh…" button (a second erase action with a typed-word dialog).

**What hurts:** ten buttons of equal weight and no grouping, a paragraph that describes buttons that are already labelled, two copies of "erase all data" (one with a confirm dialog, one with a typed-word dialog), and "Start fresh" and "Erase all data" mean the same thing.

**Fix**

- **Card "Backup":** **Save backup** (filled, primary) and **Restore from backup** (outlined) side by side or stacked; one line under them: "Plain JSON file. Restore replaces everything on this phone." Then the "Automatic encrypted backup" switch; when on, keep the interval chips, last-backup line, "Share latest backup" button and the short note. Backup error text stays.
- **Card "Share and export":** five list rows with a chevron instead of the 2×2 grid and outlined buttons: Share summary, Logs CSV, Cycles CSV, Clinic PDF, Import. One short line at the top of the card: "Make a file and send it with the phone's share sheet." Each row keeps its current action.
- **Card "Erase":** one red text row "Erase all data and start over" with the **typed-word confirmation** (reuse the StartFreshCard dialog). Delete the second "Start fresh" card and the "Erase all data" text button inside the data card. Delete the Diagnostics copy (6.17).
- Remove the 7-line paragraph; keep the short per-card lines.

**New order, top to bottom:** header "Data and backup" → Backup card (Save backup, Restore, Auto encrypted backup + details) → Share and export card (5 rows) → Erase card (one red row).

**Acceptance checks:** only one erase entry exists in Settings; Save backup still opens the file picker; Restore still asks before replacing; every export row still shares its file; the auto-backup switch and passphrase dialog work as before; the page is about two screens long instead of four.

### 6.14 Settings > Language and identity (`SettingsScreen.kt` lines 419-460 + `SettingsBatch3.kt` Identity card)

**One job:** pick the language and how Willow talks to you.
**What is there today:** Language card with 13 chips in four rows; Identity card with heading "How Willow refers to you", explainer, then the same heading again as a sub-heading, four pronoun chips, Hide gendered words switch, description and example, divider, Who is tracking chips, description and note.

**What hurts:** the identity card says "How Willow refers to you" twice in a row (card title and field title). Thirteen chips dominate the first screen; on a 390dp phone four rows of chips is a wall. Long language names wrap in some translations.

**Fix**
- **Language:** replace the 13 chips with one row: "App language — System default ›". Tap opens a single-choice dialog with the 13 options in a scrollable list (radio rows, 48dp each). Same `AppLanguage.setTag` call and recreate behaviour.
- **Identity:** keep one "How Willow refers to you" heading (remove the duplicate sub-heading); pronoun chips; Hide gendered words; "Who is tracking" section. No other change.

**Acceptance checks:** changing language from the dialog restarts the app in the new language; the current language shows on the row; the duplicate heading is gone; pronouns and tracking-for still save.

### 6.15 Settings > About and diagnostics (`SettingsTail.kt` Learn/Updates/About + `SettingsBatch3.kt` Help card)

**One job:** app version and updates, with links to help.
**What is on the page today:** Learn card ("Open Learn" filled, "Patterns" tonal); App updates card (version + build, explainer, "Check for updates", update info); About card (logo, name, "Version 1.5.1", 3-line paragraph, amber "Important" box, no-account note); Help and diagnostics card (three full-width stacked buttons: Open Help, Clinician summary, Open diagnostics).

**What hurts:** the order is upside down: Learn first, About third. The page is a stack of seven full-width buttons; "Patterns" and "Clinician summary" are put here a second and third time; the version appears twice ("1.5.1 (build 141)" in App updates and "Version 1.5.1" in About).

**Fix**
- Order: **About** → **App updates** → **Help and diagnostics** → **Learn**.
- About card: logo, name, version and build once here; short paragraph; Important amber box; no-account note. Remove the separate "Version 1.5.1" line only if the updates card keeps its own "Willow version 1.5.1 (build 141)" — one per card is fine; do not show two inside About.
- App updates card: unchanged (version line, explainer, "Check for updates", update details and Update button). This is the card the banner in 6.3 opens.
- Help and diagnostics card: three **list rows** with chevrons: Help, Diagnostics. Remove "Clinician summary" (it lives in Data and backup and at the bottom of Patterns).
- Learn card: one **row**: "Learn — health articles and the guide ›". Remove the Patterns button (Patterns lives on the Charts tab and the Perimenopause card).

**Acceptance checks:** About is the first card; App updates is the second; "Clinician summary" and "Patterns" buttons are gone from this page; each remaining row opens its screen; version is not printed twice in the About card.
### 6.16 Privacy screen (`PrivacyScreen.kt`, lines 37-217)

**One job:** say in plain words what stays on the phone and what uses the internet.
**What is there today:** header (no status-bar padding: see 3.2); a sage intro strip with logo and text; six cards with bullet lists: "Stays on this phone" (5), "The internet" (4), "Health Connect" (6), "Notifications" (3), "App lock" (3), "Backup" (4); then an "App updates" card with a line, a full-width "Open app updates" button and a "Back to settings" text button. The internet card also has an "Open app updates" text button. So the page has two buttons with the same label and the same wrong destination (they only pop back to the Settings group list).

**What hurts:** six long bullet cards (25 lines of bullets) is a document, not a screen; the detailed bullets repeat the settings pages; "Open app updates" appears twice and does not open app updates; "Back to settings" duplicates the back arrow.

**Fix**
- Keep the intro strip.
- First two cards unchanged: "Stays on this phone" and "The internet". In the internet card, replace the text button with one link row that actually opens **Settings > About and diagnostics** (route parameter, see UX-11). If that is not possible in the same release, remove the link row and leave the sentence that names where updates live.
- Collapse the other four cards (Health Connect, Notifications, App lock, Backup) into a single "More detail" accordion: four collapsed rows (title + one-line hint) that expand in place to the existing bullet lists. Nothing is removed.
- Remove the bottom "App updates" card and the "Back to settings" button; the back arrow returns to Settings.

**New order:** header → intro strip → "Stays on this phone" card → "The internet" card (with one link) → "More detail" accordion (Health Connect, Notifications, App lock, Backup).

**Acceptance checks:** header clear of the clock; "Open app updates" appears once and lands on the App updates card; each collapsed row expands to the same text as before; page is about two screens long at default font.

### 6.17 Diagnostics (`DiagnosticsScreen.kt`, lines 47-206)

**One job:** give a support-ready report, kept on the phone.
**What is there today:** header (overlaps the status-bar clock in `20-diagnostics.png`); "Diagnostics report" card with a plain text block of about 20 lines (app version, Android, device, database version, row counts, simple mode, lock, backup, Health Connect block, reminders block, recent errors); "Share diagnostics" primary button; "Clear error log" text button; "What Willow stores" sage card (same statement as Help and Privacy); "Start fresh" card with a second erase action (typed-word dialog).

**What hurts:** the title sits under the clock; the page carries a third copy of "Start fresh" and a third copy of the storage statement; the report is one dense block of equal-weight lines with no grouping.

**Fix**
- Add status-bar padding (UX-10).
- Keep the report card, Share diagnostics and Clear error log.
- Replace the "What Willow stores" card with one quiet link row: "What Willow stores — read in Privacy ›".
- Remove the "Start fresh" card and its dialog. Erase lives once in Data and backup (6.13).
- Inside the report card, make the section names ("Health Connect", "Reminders", "Recent errors") `titleSmall` headings and keep values at `bodySmall`, so the block scans.

**New order:** header → report card → Share diagnostics → Clear error log → "What Willow stores ›" link row.

**Acceptance checks:** title clear of the clock; Share shares the same text; Clear error log still clears; there is no erase button on Diagnostics; the link opens Privacy.

### 6.18 Help (`HelpScreen.kt`, lines 44-169)

**One job:** answer a question.
**What is there today:** header (no status-bar padding); search field; count line; accordion cards (good pattern: collapsed question, expand answer); a sage "What Willow stores" card at the bottom; spacer.
**Fix:** add status-bar padding; remove the bottom storage card (same text is on Privacy) or keep one line "Stored on this phone only · Read more in Privacy ›". The rest is already the calm pattern other pages should copy. No other change.
**Acceptance check:** header clear of the clock; search still filters; tapping a card still expands it.

### 6.19 More screen (simple mode hub, `MoreScreen.kt`)

**What is there today:** header (no status-bar padding); seven full-width **filled** buttons of 64dp, each with a title and a subtitle in pale text ("Calendar", "Cycles", "Patterns", "Clinician summary", "Learn", "Help", "Diagnostics"). Seven solid plum blocks look like seven primary buttons.
**Fix:** status-bar padding; change the seven buttons to plain list rows (icon or chevron, title, subtitle, no plum fill), keeping the order and the 64dp height. Fix the subtitle for "Cycles" ("Cycle history, averages and past periods" — still correct) and the title "Cycles" → "Charts"? In simple mode this hub lists "Calendar", "Cycles", "Patterns"… If the tab is renamed "Charts" (UX-03), label this row "Charts" too, pointing to the Charts tab; the "Your cycles" sub-page stays reachable from the Charts header.
**Acceptance check:** header clear of the clock; rows are no longer filled primary; every row still opens its screen.

### 6.20 Import (`ImportScreen.kt`, 345 lines) and Clinician summary (`ClinicianSummaryScreen.kt`, 339 lines)

**Import:** header row (no status-bar padding) inside a Scaffold with `imePadding`; a column of steps and a LazyColumn; actions at the bottom. It is a task screen with its own flow and is not a "too much" page. Fix only the header inset; check that the bottom action stays reachable when the keyboard is open on a 390dp phone.
**Clinician summary:** header (no status-bar padding) and LazyColumn of summary cards; it is a reading/document screen. Fix only the header inset.

### 6.21 Onboarding (`OnboardingScreen.kt`, 478 lines)

Four steps. Step 1: progress "Step 1 of 4", logo, "Willow" (42sp), tagline, intro, three promise chips, "What brings you here?", five goal cards, fixed bottom "Get started". Steps 2-4: date picker, two steppers with a preview, summary card with seven rows and a disclaimer, fixed bottom button.
It is already one job per step with one primary button fixed at the bottom reachable by thumb. No calm-up needed. Two small changes:
- The fixed bottom button covers the fifth goal card on first open (`02-onboarding-goal.png` shows "Perimenopause & menopause" half hidden). Add bottom content padding to the scroll so the last card can scroll fully above the button.
- "Get started" on step 1 selects the default goal; "Continue" on steps 2-3; "Start using Willow" on step 4. That is fine, but step 1 should scroll to the goal question and the button could say "Continue" for consistency. Optional.

### 6.22 Dialogs and lock screen

- **Pregnant dates dialog** (`PregnantRangeDialog.kt`): already scrolls, has a full month picker, a "Still pregnant" switch, Save and Cancel. On a 390dp phone it takes almost the whole screen height plus the status bar. Works, but check at 200% font that the scroll reaches Save. No layout change.
- **Log past period dialog** (`LogPastPeriodDialog.kt`): scrolls; fine.
- **Time picker dialogs, passphrase dialog, PIN dialog, restore dialog, delete-cycle dialog**: each has one job and two buttons; passphrase and PIN dialogs scroll. Fine.
- **App lock screen** (`AppLockScreen.kt`): has status-bar padding; single PIN field or biometric prompt. Fine.

### 6.23 Undo card (`LogScreen.kt`, lines 300-320)

Covered in 6.2: the card is good; it only needs to sit below the flow chips so the chips do not move, and it should announce itself to TalkBack (`liveRegion = Polite`) so a screen-reader user hears "saved".

## 7. Cross-cutting fixes

### 7.1 UX-10 Status-bar inset on sub-pages

Files: `PatternsScreen.kt`, `LearnScreen.kt` (Home, ArticleView, GuideFlowView), `PrivacyScreen.kt`, `DiagnosticsScreen.kt`, `HelpScreen.kt`, `MoreScreen.kt`, `ImportScreen.kt`, `ClinicianSummaryScreen.kt`.
Behaviour: every top header row gets `.statusBarsPadding()` before its `top` padding, as Today, Calendar, Charts and Settings already do. Alternative single fix: give the `NavHost` in `WillowRoot.kt` a top window inset for all routes, or apply `Modifier.statusBarsPadding()` on each screen's root `LazyColumn`; pick one and do it in one place if possible. Do not add top padding to screens that are inside the tab Scaffold without checking Today/Calendar/Charts/Settings (they already have it; adding it twice would push those titles down). Simplest safe route: add `.statusBarsPadding()` to the eight sub-page headers listed above.
Acceptance: on Android 14 and 15, open each sub-page; the title starts below the clock and battery row; no double gap on the four tabs.

### 7.2 UX-16 Touch targets and contrast

- **Chips:** `ChoiceChip` in `components/Common.kt` is about 40dp tall (label 20dp + 10dp padding top and bottom). Raise the vertical padding to 12dp or set `Modifier.heightIn(min = 48.dp)`; keep the same look. This affects Log, Settings (goal, pronouns, language, reminders day chips, intervals), onboarding-free and Learn guide chips.
- **Settings group rows:** the clickable area is the inner text row (about 30dp) inside a 24dp-padded card. Make the whole `WillowCard` clickable (or set the row's `min height = 56.dp`) so the tap area covers the card. Same for the "Last period started" row and the "due date" row in Logging: give them at least 56dp and click the full row.
- **Water stepper** in the detailed log uses 40dp buttons (`LogScreen.kt` `size(40.dp)`); raise to 48dp. The `Stepper` in `Common.kt` is already 48dp.
- **Calendar day cells:** about 40dp; see 6.4.
- **Contrast** (computed with the WCAG formula, light theme):
  - Rose `#D94A78` on white: **4.04:1** (below 4.5). Used for 11sp section labels "PERIOD", "QUICK LOG", "DAILY LOG", "Next period" label, and the "Period" card label on Log. Use a darker rose for text, or keep Rose for fills and use `Plum`/`Rose` darkened to at least 4.5:1 for labels. Rose on RoseSoft `#FCE1E8` is **3.28:1** (the "Period phase" pill, 14sp semibold): fails. Darken the pill text.
  - Amber `#B97A12` on AmberSoft `#FFE9C2`: **3.02:1** (the "Luteal phase" pill and the amber "Varies" badge). Fails. Darken the amber text to about `#7A4E00` or use `Plum` text on amber soft.
  - Sage `#2F7D6B` on SageSoft `#CDEFE5`: **4.00:1** (the "Ovulation phase" pill, "Not enough history" note). Slightly low; darken sage text by about 10%.
  - Fine already: Muted `#6F5A63` on white 6.33 / on cream 6.06; Plum on PlumSoft 6.88; white on Plum 8.83; Ink on Cream 15.7; Pregnancy on PregnancySoft 5.16.
  - Target: normal text 4.5:1, large text 3:1. Only text colours change; fills and rings stay the same so charts and the calendar keep their meaning.

### 7.3 UX-18 Dark theme

Not started in the app: no dark colour scheme, hard-coded `Color.White` in `WillowCard`, `ChoiceChip`, `CycleRing` backgrounds, `NavigationBar`, dialogs, onboarding cards. Proposal (separate change, after the layout work):
- Add `darkColorScheme` with a warm near-black background (`#171114`), surface `#21181D`, Ink-inverse text `#F4ECEF`, Muted `#C3B4BB`, the same Plum/Rose/Sage/Amber hues lightened for dark backgrounds so contrast stays above 4.5:1, Line `#3A2C33`, PlumSoft/SageSoft/AmberSoft replaced by dark tints.
- Replace `Color.White` uses with `MaterialTheme.colorScheme.surface` / `onPrimary` / theme colours; replace `WillowColors.Cream` and `WillowColors.Ink` with `colorScheme.background` and `colorScheme.onBackground`; replace `WillowColors.Muted` text with `colorScheme.onSurfaceVariant`. Keep `WillowColors` names but map them through a CompositionLocal or a `WillowTheme` object so screens do not change one by one.
- `MainActivity`: choose light or dark system bar style from `isSystemInDarkTheme()`; `themes.xml`: add `values-night/themes.xml` with a Dark parent and the dark window background.
- Charts and the ring: their pale track colours (`0xFFF4E6DD`, `0xFFFBE4EE`, `0xFFE6F6F1`) are hard-coded; give them dark equivalents.
- Acceptance: switch the phone to dark; every screen (all 6 Settings groups, quick and detailed log, Calendar with a pregnant range, Charts, Patterns, Learn, Privacy, Diagnostics, dialogs, onboarding, lock screen) is readable with no white cards, no dark text on dark background, and the status-bar icons switch to light. Section 11 asks for dark screenshots.

### 7.4 UX-19 Translations and long text

- New strings in this review are short one-liners; add them to all 12 `values-*` folders or fall back to English through the existing `AppStrings` mechanism. Do not hard-code English in Kotlin.
- Check the new one-line summaries (Today, Settings groups, Patterns links) in German, Portuguese (Brasil), Russian and Turkish at default font: they are the longest.
- In RTL (Arabic): the new back/chevron icons must use `AutoMirrored` as the existing ones do; the calendar grid and the stepper order already mirror.

### 7.5 UX-11 Navigation parameters (one source for the wrong-destination bugs)

Three links open the wrong place today: Today's banner "Update" (opens Settings group list), Privacy's "Open app updates" (pops back to Settings group list), Today's "View cycle history" (opens Charts, removed by this review). Add one small route argument: `settings?group={name}`; `WillowRoot` passes it to `SettingsScreen` as `initialGroup`. Use it for the banner ("ABOUT_DIAG") and Privacy ("ABOUT_DIAG", and in privacy screen pass `onOpenUpdates` as `navigate("settings?group=ABOUT_DIAG")`). When the user leaves Settings, clear the parameter. This one change fixes both remaining wrong destinations and makes the banner and Privacy link honest.

## 8. Looks that should stay

Willow's visual language is not the problem. Keep: the cream canvas, the plum/rose/sage palette, the serif headings, the ring on Today, the one-tap flow chips, the Undo row, the big rounded cards, the "Today" button on Calendar, the expandable question cards on Help, the fixed bottom primary button pattern on Onboarding and Log. The changes above only move, merge, collapse and group what is already there.
## 9. Build-ready changes

Each change lists where it lives, the exact behaviour, new or changed strings, and acceptance checks on a 390dp phone at default font. Do them in this order. UX-12 (Calendar) depends on the 1.5.2 calendar fix; every other change is independent of it. Keep every existing feature, setting, dialog and export; move, merge or collapse only.

### UX-01 Today: one job, one primary action

**Where:** `ui/TodayScreen.kt` (TodayScreen, DailyLogPromptCard, MyCyclesCard, TipCard, UpdateBanner, TodayHeader), `ui/WillowRoot.kt` (Today route).
**Behaviour:**
1. Header: logo + "Willow" on the left; below it one left-aligned line "greeting · short date" (e.g. "Good afternoon · 23 Dec"). Remove the right-aligned two-line column.
2. Order of `LazyColumn` items: TodayHeader → (simple mode) SimpleMoreCard → slim update bar (UX-11) → TrackingNoteCard → HeroCard → DailyLogPromptCard → "Next up" Row (CountdownCard "Next period" + CountdownCard "Ovulation" when `goal.showsFertility`; otherwise Next period full width) → one-line note for `Goal.CONTRACEPTION_ONLY` → collapsed "How this is predicted" row → footer.
3. HeroCard: keep phase pill, "Chance of pregnancy: X" (fertility goals), ring, legend, TTC box. Nothing else.
4. DailyLogPromptCard: one full-width primary `Button` (height 48dp): text `today_edit_todays_log` when logged else `today_log_today`. Delete the `FilledTonalButton` `action_log_period` and the `TextButton` `today_log_past_period`. Keep the logged-chips FlowRow unchanged. Keep the card right under the hero.
5. Delete `FertileWindowCard`. Show its "Most likely <range> · ovulation around <date>" as a second `bodySmall` caption in the Ovulation `CountdownCard`; show the chance only in the hero.
6. Delete `TipCard`, `CycleLengthSourceCard` and `MyCyclesCard` from Today (they move to UX-13 and UX-03). Keep the composables reachable elsewhere.
7. New collapsed disclosure row (a `WillowCard` with `clickable` and a chevron, 56dp, or a `TextButton` row): title `R.string.prediction_basis_label`, trailing `prediction.certainty.label`. Tap toggles `showBasis`; when true render the existing `PredictionBasisCard` content inside the same card (do not navigate). Collapsed by default; state in `rememberSaveable`.
8. Footer: keep `today_footer` once.
9. Pregnancy goal: TodayHeader → banner → PregnancyCard → DailyLogPromptCard → forecast disclosure → footer. PregnancyCard's "Open Settings" button navigates to Settings > Logging (UX-11 route).
**Strings:** new `today_header_line` ("%1$s · %2$s"); reuse `prediction_basis_label`, `today_edit_todays_log`, `today_log_today`. No deletions from resources.
**Acceptance:** the filled button "Log today" is visible without scrolling when no update banner is shown, and at most one small scroll when it is; exactly one filled primary button on the page; "Estimate" and the chance word appear once outside the disclosure; the disclosure expands and collapses in place; no "Log period"/"Log a past period" on Today; logged state still shows up to 8 chips; TTC, contraception, perimenopause, pregnancy and simple-mode variants all still render and keep their buttons.

### UX-02 Reminders: one card, one control per reminder

**Where:** `ui/SettingsTail.kt` (delete the `if (section == "REMINDERS")` block), `ui/SettingsBatch3.kt` (FlexibleRemindersCard, ReminderRow), `ui/SettingsScreen.kt` (the notification-detail card moves out with UX-08).
**Behaviour:**
1. Delete the legacy REMINDERS block in `SettingsTail.kt` entirely. Do not delete the strings; unused ones can stay.
2. Keep exactly one "Reminders" card from FlexibleRemindersCard: `SectionLabel("REMINDERS")`, one status line built from the existing `ReminderPlan.describe` first line or "No reminders on"/"N reminders on", plus the existing `Silence all` / `Turn on` button when relevant. Delete the second heading, the "Quiet, flexible reminders" title and the multi-line explainer.
3. Rows in this order, each collapsed to one `SwitchRow`-style row when off and expanded to its controls when on: Period expected (existing time button, weekday chips, and the **days-before stepper 1–7** — delete the separate 1/2/3 `ChoiceChip` FlowRow), Daily log nudge (time, weekday chips, skip switch), Pill or contraception, Appointment, Backup reminder (each: time, weekday chips). Quiet hours row last: switch, then From/To buttons when on.
4. Keep all existing `viewModel.updateReminderSettings` calls, time dialogs and `ReminderPlan` logic.
5. Move the "Notification detail" title, subtitle, three `ChoiceChip`s, description and local-note to the new card in Privacy and lock (UX-08).
**Strings:** new `reminders_status_none` ("No reminders on") and `reminders_status_on` ("%1$d reminders on"); keep existing titles.
**Acceptance:** one switch for daily log, one for period; with all reminders off the whole page (header, status, five rows, quiet hours) fits one 390dp screen with no scroll; turning "Period expected" on reveals time, weekday chips and the 1–7 stepper under that row only; day selection and time changes still persist and reschedule notifications; Silence all / Turn on still work; "Notification detail" is gone from this page.

### UX-03 Charts tab and Your cycles

**Where:** `ui/CyclesScreen.kt` (whole file), `ui/WillowRoot.kt` (tab label), `ui/PatternsScreen.kt` (receives TemperatureChart and WeightChart), `res/values*/strings*` (`root_tab_cycles`).
**Behaviour:**
1. Rename the bottom tab: `root_tab_cycles` → "Charts" in `values/strings_ui_shell.xml` and all 11 translated files. Tab text = Charts, screen title = Charts, sub-page title = "Your cycles".
2. Charts view:
   - Header row: title `charts_title`, subtitle `charts_subtitle`, and a `TextButton` "Your cycles" (`cycles_title`) on the right, 48dp tall.
   - Delete the old two-button row (`charts_cycles_button`, `cycles_patterns`).
   - Render only: `CycleLengthChart`, `PeriodLengthChart`, `FlowMixChart`, `SymptomByCycleDayChart`. Each composable returns early (or the item is not added) when its data list is empty. A user with no flow logs sees no Flow card; no symptoms/moods sees no Symptom card.
   - If all four are empty: one `WillowCard` with `charts_empty` text and a `TextButton` `cycles_log_past_period` that opens the existing `LogPastPeriodDialog` (hoist `showPastDialog` and the dialog above the view switch so it works on the Charts view and the sub-page).
   - Delete `SleepChart`, `TemperatureChart`, `WeightChart`, `PainChart` calls from Charts. Move the `TemperatureChart` and `WeightChart` composables to `PatternsScreen.kt` (or a shared file) and show them in Patterns (UX-13). `SleepChart` and `PainChart` are dropped because Patterns already shows sleep and pain severity.
   - Add one link row at the bottom: "Patterns — trends and insights ›" calling `onOpenPatterns` (replaces `cycles_patterns` button here; new string `charts_patterns_link`). Keep footer.
3. Your cycles sub-page:
   - Header: back, `cycles_title`, `cycles_subtitle`, and a `TextButton` "Log past period" on the right (replaces the full-width filled button).
   - One **SummaryCard**: the three `InsightStat`s from `CycleSummaryCard` (average cycle, average period, variation) with short captions; then one status row using the `RegularityCard` title/body and icon; then one quiet line: "Using your logged history (N cycles) · Change in Settings" when `prediction.usingHistory`, or "Using your settings · Change in Settings" — tapping opens Settings > Logging (UX-11). The `CycleLengthSourceCard` is no longer rendered here. Captions come from `prediction.insights` as today.
   - Collapsed "How this is predicted" row, same component as Today/UX-01, expanding `PredictionBasisCard` in place; delete the always-open `PredictionBasisCard` item.
   - `CycleHistoryCard`: keep rows; remove the `TextButton` "Delete" from each row; add an `IconButton` (48dp, ⋮) at the row end opening a `DropdownMenu` with one red item "Delete period" that sets `pendingDelete`; keep the existing confirmation `AlertDialog` and the row-tap `onOpenLog`. Keep the "Now" pill.
**Strings:** `root_tab_cycles` → "Charts"; new `charts_patterns_link` ("Patterns — trends and insights"); new `cycles_using_history_link` ("Using your logged history (%1$d cycles) · Change in Settings") and `cycles_using_settings_link` ("Using your settings · Change in Settings"); reuse `cycles_delete`.
**Acceptance:** tab label, screen title and sub-page title are distinct ("Charts", "Charts", "Your cycles"); fresh install shows one empty card and a Patterns link, no empty chart stack; three logged cycles show Cycle length → Period length → Flow mix (if any) → Symptoms (if any); "Your cycles" opens the sub-page with one summary card, the disclosure and history; averages appear once; no red Delete visible until ⋮ is tapped; deleting still confirms; Log past period works from Charts empty state and sub-page header; Sleep/Pain/Temperature/Weight absent from Charts.

### UX-04 Quick log and detailed log

**Where:** `ui/LogScreen.kt` (LogScreen, PeriodFlowCard), `ui/WillowRoot.kt` (log route — no change needed).
**Behaviour (quick view):**
1. Delete the "Quick log" date card (`log_quick_title`, `log_quick_subtitle` and the `DateMath.formatFull(date)` Text). Put the date at the start of the top-bar subtitle: "23 December 2026 · Cycle day 1 · Period phase" (build with existing subtitle parts; add full date first).
2. Keep Period card: SectionLabel "PERIOD", four 48dp flow chips (UX-16), one-line hint. Replace the 3-line `log_flow_one_tap_hint` text with new short `log_flow_one_tap_short` ("Tap to save. Spotting does not count as a period day."). On tap, `quickFlowTap(level)` as today.
3. Move the saved/Undo row so it renders **after** the Period card item (still a list item, visible only when `undoBefore != null`; "Light saved for this day." + "Undo"). Mark it `liveRegion = Polite` for TalkBack.
4. Replace the add-details card's 3-line paragraph with one short line, keep button: title `log_add_details`, subtitle new `log_add_details_short` ("Symptoms, mood, note and optional groups"), FilledTonalButton full width 48dp. Tapping sets `detailed = true`.
5. Delete the centered `pregnant_button` TextButton and the centered `log_delete_period_button` TextButton from the quick view.
6. Bottom bar: in quick view show a tonal/outlined full-width **Done** button (`action_done`, new string "Done") that calls `onBack`. Do not show "Save log"/"Save changes" in quick view. Keep the bottom bar and 54dp button only in detailed view (label `log_save_changes` if `existing?.hasAnything == true` else `log_save_log`; for future days still disabled in detailed view as today).
7. Add a top-bar overflow: `IconButton` (48dp, ⋮) in `TopAppBar` `actions` with a `DropdownMenu`: item "Mark pregnant dates" (or "Edit" if `pregnantRangeHere != null`) → `openPregnantDialog()`; and when `periodRun.isNotEmpty()` a red item `log_delete_period_button` → `showDeletePeriodDialog = true`. Present in both quick and detailed views.
**Behaviour (detailed view):**
8. Delete the "Pregnant dates" `WillowCard` item and the bottom `pregnant_button` TextButton and bottom `log_delete_period_button` TextButton (now in ⋮).
9. Delete the bottom `log_back_to_quick` TextButton; keep the top `log_quick_view` TextButton.
10. Favourites (`state.privacy.favouriteLogGroups`) stay first and expanded. For the other enabled groups in `shownGroups`, render one collapsed `WillowCard` row per group: group label + summary ("2 added" or "None"), chevron; tap expands the existing group card content in place. Keep local `expandedGroups` state (`rememberSaveable`). Keep all six cards and every field and value.
11. Temperature and Weight `OutlinedTextField`s: stack vertically (`Column`, `fillMaxWidth`) instead of the side-by-side `Row`.
**Strings:** new `log_flow_one_tap_short`, `log_add_details_short`, `action_done`, `log_group_none` ("None"), `log_group_added` ("%1$d added"); keep old strings in resources.
**Acceptance:** quick view fits one 390dp screen at default font (top bar, Period card, hint, Add details, Done); no "Save log" in quick view; tapping Light saves and the Undo row appears below the chips without moving them; Undo restores; Done returns to the previous screen; ⋮ shows both actions in both views and both dialogs still work; detailed view's non-favourite groups are collapsed and expand in place with values kept; temperature and weight fields are full width; "Save changes" still saves in detailed view.

### UX-05 Settings top level: summaries and full-card tap

**Where:** `ui/SettingsScreen.kt` (group list branch, lines 389-417), `ui/Theme`/`components/Common.kt` only if a list-row helper is added.
**Behaviour:**
1. Delete the extra "Choose a group to open its settings." item (`settings_groups_subtitle`).
2. Each group card: `WillowCard` with `Modifier.clickable { openGroup = group.name }` on the card (or `Surface(onClick=…)`), content: title (`titleMedium`) + one-line summary (`bodySmall`, `WillowColors.Muted`) + chevron. Minimum height 64dp; whole card tappable.
3. Summaries (compose from state and existing strings where possible):
   - LOGGING: `<goal title> · <effectiveCycleLength>-day cycle` (when `usingHistory`: `… · from logs` optional; keep short: use `set_your_goal` goal title + `set_cycle_length_title` value string).
   - REMINDERS: count of enabled reminders (period, daily, pill, appointment, backup): "No reminders on" or "%1$d reminders on".
   - PRIVACY_LOCK: "App lock off/on · Health Connect off/on".
   - DATA_BACKUP: "Automatic backup on/off".
   - LANGUAGE_IDENTITY: "<current language name> · <pronoun label>" (e.g. "System default · Use \"you\" only").
   - ABOUT_DIAG: "Version 1.5.1 (build 141)" using the existing version/build string.
**Strings:** new: `settings_summary_reminders_none`, `settings_summary_reminders_on`, `settings_summary_lock_off`, `settings_summary_lock_on`, `settings_summary_hc_off`, `settings_summary_hc_on`, `settings_summary_backup_off`, `settings_summary_backup_on`; reuse existing labels with " · ".
**Acceptance:** tapping the card padding opens the group; each card shows a summary that updates after changing that group's setting; all six groups still open; the page still fits one screen.

### UX-06 Settings > Logging: everyday first, advanced and log groups folded

**Where:** `ui/SettingsScreen.kt` (LOGGING block, lines 430-565), `ui/SettingsTail.kt` (log groups item), `ui/SettingsBatch3.kt` (simple mode card).
**Behaviour:**
1. "Your cycle" card order: goal `ChoiceChip`s + goal description → **Last period started** row → Cycle length stepper → Period length stepper → (goal PREGNANCY) due-date row + note. Use a 56dp tappable row for the date rows (UX-16).
2. Add a collapsed disclosure row "Prediction settings" (`set_prediction_advanced`, new string) with a chevron, 56dp. Expanded (in place): `SwitchRow` "Learn from my history" + existing subtitle; `SettingStepper` "Luteal phase" + existing subtitle. Collapsed by default.
3. Replace the LOG GROUPS card with one tappable card row: "Log groups" + "N of M on" (count of `privacy.logGroups` among `LogGroup.entries`, excluding perimenopause when goal != PERIMENOPAUSE? count as displayed) + chevron. Tap sets a local `showLogGroups = true`; render a sub-page inside Settings (same header pattern with back arrow, title "Log groups"): the existing explainer line, the seven star + label + description + switch rows exactly as today, and the footnote. `BackHandler` and back arrow set `showLogGroups = false`. Keep `toggleFavouriteLogGroup` and `setLogGroupVisible`.
4. Simple mode card stays last, compact: title, one-line explainer (`settings_simple_explainer` already short), switch; keep note line.
**Strings:** new `set_prediction_advanced` ("Prediction settings"), `set_log_groups_row` ("Log groups"), `set_log_groups_count` ("%1$d of %2$d on").
**Acceptance:** default Logging view shows goal, last period date, cycle length, period length, the Prediction settings row, the Log groups row and Simple mode; no luteal stepper and no star rows visible until opened; disclosure expands in place; Log groups sub-page opens, every switch and star saves, back returns; changing goal to Pregnancy shows the due date row; date dialogs still open.

### UX-07 Settings > Data and backup: three cards, one erase

**Where:** `ui/SettingsTail.kt` (Your data card + encrypted backup card), `ui/SettingsBatch3.kt` (StartFreshCard).
**Behaviour:**
1. Card **Backup**: `Button` Save backup (existing `exportLauncher`) and `OutlinedButton` Restore from backup (existing `restoreLauncher`), stacked full width 46-48dp; one line `settail_backup_short` ("Plain JSON file. Restore replaces everything on this phone."); then the auto-backup `SwitchRow`; when on, the interval chips, last-backup line, Share latest backup button and the short note; keep `state.backupError` line.
2. Card **Share and export**: one line `settail_share_short` ("Make a file and send it with the phone's share sheet."); five tappable list rows (56dp, title + chevron, optional icon): Share summary, Logs CSV, Cycles CSV, Clinic PDF, Import — calling the same lambdas as today.
3. Card **Erase**: label `start_fresh_label`, `start_fresh_explainer`, one red `TextButton`/row "Erase all data and start over" (`settail_erase_all`) that opens the typed-word dialog from StartFreshCard (`viewModel.startFresh()`, existing strings `start_fresh_dialog_text`, `start_fresh_confirm`). Delete the second "Start fresh" card and the "Erase all data and start over" TextButton inside the old data card.
4. Delete the 7-line `settail_data_note` sentence from the page (keeping the string resource).
**Strings:** new `settail_backup_short`, `settail_share_short`; reuse the rest.
**Acceptance:** two cards plus Erase; Save backup and Restore work; one erase entry in the whole Settings tree (typed word required); the five export rows all share their file; auto-backup switch, passphrase dialog and "Share latest backup" work; page is about two screens long.

### UX-08 Settings > Privacy and lock: App lock first, Health Connect collapsed

**Where:** `ui/SettingsTail.kt` (Health Connect, App lock and Privacy items), `ui/SettingsScreen.kt` (notification-detail card moved in from Reminders).
**Behaviour:**
1. Order: App lock card → new **Lock screen notifications** card (title `settail_notification_detail`, subtitle `settail_notification_detail_sub`, three `ChoiceChip`s `NotificationStyle`, description, one-line local note) → Health Connect card → Privacy row.
2. Health Connect card: `SwitchRow` + one-line subtitle (keep `settail_hc_sync_sub`), then when on: status line, Sync now, message, busy row as today. Delete the two long paragraphs (`settail_hc_shared_note`, `settail_hc_off_note`) from the card; add one `TextButton` "What is shared? ›" (`settail_hc_what_shared`) calling `onOpenPrivacy`. Keep the rationale dialog (`showHealthRationale` with `HealthRationaleList`) unchanged; that is where the sharing detail is explained before enabling.
3. Privacy card: replace the paragraph + filled button with one tappable row: "Privacy screen" + one-line subtitle "What stays on this phone, and what uses the internet" + chevron, calling `onOpenPrivacy`. 56dp.
**Strings:** new `settail_hc_what_shared` ("What is shared?"), `settail_privacy_row_sub` ("What stays on this phone, and what uses the internet").
**Acceptance:** App lock is first; notification detail chips work here and lock-screen wording changes; turning Health Connect on still opens the rationale dialog first; "What is shared?" opens Privacy; the Privacy row opens Privacy; layout fits without long paragraphs.

### UX-09 Settings > Language and identity; About and diagnostics

**Where:** `ui/SettingsScreen.kt` (LANGUAGE block lines 419-460), `ui/SettingsBatch3.kt` (Identity card, Help card), `ui/SettingsTail.kt` (Learn, Updates, About cards).
**Behaviour — Language:**
1. Replace the 13-chip `FlowRow` with one tappable row (56dp): "App language" + current language name + chevron. Tap opens a dialog with the 13 options as radio rows in a scrollable list (48dp each; the current one selected). On pick: same `AppLanguage.setTag`/`applyDefaultLocale`/`AppStrings.useAndroid`/`recreate()` calls as today. Keep `set_language_system` and all language names.
**Behaviour — Identity:**
2. Remove the duplicate "How Willow refers to you" sub-heading (keep the card title `settings_identity_title`); keep the rest as is.
**Behaviour — About and diagnostics:**
3. Order of items: About card → App updates card → Help and diagnostics card → Learn card.
4. About card: logo, name, version+build once (`settail_version_build`), `settail_about_text`, amber `settail_important` box, `settail_no_account_note`. Remove the second "Version 1.5.1" line inside the card.
5. Help and diagnostics card: replace the three stacked buttons with three list rows (56dp, chevron): Help (`action_open_help`), Diagnostics (`action_open_diagnostics`). Remove the Clinician summary button.
6. Learn card: one row: "Learn" + subtitle "Health articles and the simple guide" + chevron (`onOpenLearn`). Remove the Patterns button.
**Strings:** new `set_language_row` ("App language"), `set_learn_row_sub` ("Health articles and the simple guide"); reuse the rest.
**Acceptance:** language dialog lists all 13 options, picking one restarts the app in that language; one "How Willow refers to you" heading; About is first and App updates second; no Patterns or Clinician summary buttons on the page; Help, Diagnostics, Learn, Check for updates and the update flow all still work.

*(UX-10 to UX-19, the new strings list and the phone checks follow in section 9b below.)*
### 9b. Build-ready changes (continued)

### UX-10 Header insets on sub-pages

**Where:** `ui/PatternsScreen.kt`, `ui/LearnScreen.kt` (LearnHome, ArticleView, GuideFlowView), `ui/PrivacyScreen.kt`, `ui/DiagnosticsScreen.kt`, `ui/HelpScreen.kt`, `ui/MoreScreen.kt`, `ui/ImportScreen.kt`, `ui/ClinicianSummaryScreen.kt`.
**Behaviour:** add `.statusBarsPadding()` to each screen's header `Row`/`Column` before its existing `padding(top = 10.dp …)`, the same way `CyclesScreen.kt` and `PrivacyScreen`'s sibling tab screens already do. Do not touch Today, Calendar, Charts, Settings or AppLock (they already pad). Do not add the padding to the root `LazyColumn` unless you remove it from the header, or the title will be pushed down twice.
**Acceptance:** on Android 14 and 15, open Patterns, Learn (home, article, guide), Privacy, Diagnostics, Help, More, Import and Clinician summary; every title starts below the clock/battery row; the four tabs look unchanged.

### UX-11 Update banner and the settings route

**Where:** `ui/WillowRoot.kt` (NavHost, Today `onOpenSettings`, privacy `onOpenUpdates`), `ui/TodayScreen.kt` (UpdateBanner), `ui/SettingsScreen.kt` (signature + list state), `ui/PrivacyScreen.kt`.
**Behaviour:**
1. Add a route `settings?group={group}` (optional arg, default null). `SettingsScreen(initialGroup: String? = null, scrollToUpdates: Boolean = false, …)`.
2. In `SettingsScreen`: `LaunchedEffect(initialGroup) { if (initialGroup != null) openGroup = initialGroup }`. Keep `openGroup` on `rememberSaveable`. When `scrollToUpdates` is true, after the group opens use `LazyListState` to scroll to the App updates item index (so the card is at the top of the screen).
3. Today's banner `onUpdate` navigates to `settings?group=ABOUT_DIAG&focus=updates` (add a `focus` arg or fold into a second route); `onOpenSettings` for `PregnancyCard` navigates to `settings?group=LOGGING`; the Cycles/Pregnancy/Perimenopause "See patterns"/"Change in Settings" links use `settings?group=LOGGING`.
4. Privacy's `onOpenUpdates` navigates to `settings?group=ABOUT_DIAG` instead of `popBackStack()`.
5. Redesign `UpdateBanner` in `TodayScreen.kt`: one slim `Surface`/card row, height 48-56dp: left text "Update ready · <version> (build <build>)" (`titleSmall`), right `TextButton` "Update" (small filled `Button` 36-40dp height) and a 48dp × icon button calling `onDismiss`. Remove the label, hint line and "Not now" text button (`today_update_hint`, `action_not_now` stay in resources; `today_update_available`/`today_update_ready_build` reused or replaced by new `today_update_bar`).
**Strings:** new `today_update_bar` ("Update ready · %1$s (build %2$d)").
**Acceptance:** banner is one line tall; "Update" opens Settings with the header "About and diagnostics" and the App updates card visible; × removes the banner until the next update check; the Privacy "Open app updates" link opens the same card; after leaving Settings and returning to the tab, the group list shows (the route parameter does not stick).

### UX-12 Calendar (apply on top of the 1.5.2 calendar fix)

**Where:** `ui/CalendarScreen.kt`.
**Behaviour:**
1. Delete the full-width `OutlinedButton` "Mark pregnant dates" above the month card. Add, directly under the month card, a `FlowRow`/`Row` of two `TextButton`s: "Log past period" (opens `LogPastPeriodDialog`, `onLogPastPeriod` must be passed from `WillowRoot` to `CalendarScreen`; `showPastDialog` state + dialog) and "Mark pregnant dates" (existing dialog trigger). Both 48dp tall.
2. Legend: visible swatches = Period, Predicted, Fertile (if `showFertility`), Ovulation (if `showFertility`); the rest (Range, Today, Pregnant) appear when a "Legend" `TextButton` toggle is on. Keep all seven swatches and the same colours. Default: 3-4 swatches, one line.
3. Replace the pink `MonthNoteCard` with a single caption `Text` under the legend, same strings (`calendar_month_summary` / `calendar_month_empty`), `bodySmall`, `WillowColors.Muted`.
4. `ComingUpCard`: keep title and three rows; second line uses only `calendar_estimate` with the estimate range (when fertility is shown today's string `calendar_estimate_fertility` adds "· ovulation around …"; use `calendar_estimate` instead).
5. `DayCell`: make the clickable cover the full cell including the 3dp padding (move `.padding(3.dp)` inside the clickable content or apply the padding inside the `Canvas`/text box), and ensure at least a 48dp touch area per cell where the grid allows (7 columns at 390dp minus 40dp margins = 50dp per cell; keep cells at full width with 2dp inner padding). Verify the visual circle does not grow.
**Acceptance:** month grid starts directly under the header; "Mark pregnant dates" is in the quiet row and opens the dialog; "Log past period" opens its dialog; legend default is one line, "Legend" reveals 3 more; month caption is one line; tapping a day's padding area opens that day; tapping the centre opens the same day; no day tap triggers a neighbour.

### UX-13 Patterns

**Where:** `ui/PatternsScreen.kt`, `ui/CyclesScreen.kt` (TemperatureChart, WeightChart moved).
**Behaviour:**
1. Header stays. Move the "Clinician summary" button from the top to a last link row ("Clinician summary ›", `OutlinedButton` or row, calls `onOpenClinicianSummary`).
2. Hide empty cards: render Sleep card only if `Trends.sleepPoints(logs)` is not empty; Exercise only if points; Pain severity only if any `severityDays > 0`; the "More trends" rows only if they have data. When `!Trends.hasData(logs)`, show the single no-data card (`patterns_no_data_title/body`) and none of the trend cards.
3. Insights: show cards where `card.hasEnough`. If some cards are not `hasEnough` and none is shown, show one grey row "More insights after 2 logged cycles." (new string) instead of one card per missing insight.
4. Order: Insights (title, subtitle, cards/placeholder) → Cycle variation card → Sleep & movement (Sleep, Exercise) → Pain → **Vitals** collapsible section header (a 56dp toggle row "Vitals" with chevron) holding Temperature and Weight charts (moved here from CyclesScreen, same composables, same stats) → **More trends** collapsible header holding Cravings & appetite, Body, Perimenopause signs cards (each hidden when empty). Collapsed by default for Vitals and More trends; expanded state in `rememberSaveable`.
5. Footer and `patterns_footer` stay.
**Strings:** new `patterns_vitals` ("Vitals"), `patterns_more_trends` ("More trends"), `patterns_insights_locked` ("More insights after 2 logged cycles.").
**Acceptance:** with one logged day, page ≤ 2 screens; no empty chart card; Temperature and Weight under Vitals expand in place; Clinician summary is the last row and opens the same screen; Sleep and Pain exist only here.

### UX-14 Learn

**Where:** `ui/LearnScreen.kt` (LearnHome, ArticleView, GuideFlowView).
**Behaviour:**
1. LearnHome: replace the amber `Surface` disclaimer with one `Text` line `learn_short_note` ("General information, not medical advice.") in `bodySmall`/Muted. Keep `HealthLibrary.DISCLAIMER` box in ArticleView and GuideFlowView.
2. "Ask the guide" subtitle: use new short `learn_ask_guide_short` ("Four short questions. No AI, no internet.") or the existing string if translation cost is a concern.
3. Health library: wrap the eleven article rows in a collapsed toggle. Header row (56dp, chevron): `learn_health_library` + `learn_article_count`. Default collapsed; tap expands the eleven `Row`s exactly as today; tap again collapses.
**Strings:** new `learn_short_note`, `learn_ask_guide_short`.
**Acceptance:** home ≤ 1.5 screens; library expands/collapses; all 4 flows and 11 articles open, source links open browser only on tap; disclaimer still in every article and guide.

### UX-15 Privacy screen and Diagnostics

**Where:** `ui/PrivacyScreen.kt`, `ui/DiagnosticsScreen.kt`, `ui/WillowRoot.kt` (`onOpenUpdates`), `ui/SettingsScreen.kt` (`onOpenPrivacy`).
**Behaviour — Privacy:**
1. Keep header, intro strip, "Stays on this phone" card and "The internet" card.
2. In the internet card keep one `TextButton` `privacy_open_updates` that navigates to `settings?group=ABOUT_DIAG` (via UX-11). Delete the bottom "App updates" card and the "Back to settings" button.
3. Replace the four cards (Health Connect, Notifications, App lock, Backup) with a single card holding four collapsed toggle rows (title + one-line hint + chevron, 56dp); tap expands the existing bullet list in place. Start collapsed. Keep all bullet strings.
**Behaviour — Diagnostics:**
4. (UX-10 adds the header inset.)
5. Replace the "What Willow stores" card with one row: title `help_storage_label`, subtitle "Read in Privacy ›", calls `onOpenPrivacy` (add callback from `WillowRoot`). Delete the sage card.
6. Delete the "Start fresh" card and its dialog from Diagnostics. Add a back arrow only.
7. Report card: render the report lines with section headings in `titleSmall` (Willow diagnostics; Health Connect; Reminders; Recent errors) and the rest in `bodySmall` — either split `viewModel.diagnosticsText()` by its blank lines into paragraphs and style the known headings, or keep the text as is and just add spacing between blank-line groups. Do not change the text content that Share sends.
**Acceptance:** Privacy: header clear of clock; one "Open app updates" link, lands on App updates card; four collapsed rows expand to full text; page ≤ 2 screens. Diagnostics: header clear of clock; no erase button; link opens Privacy; Share sends the same report text; Clear error log still clears.

### UX-16 Touch targets and contrast

**Where:** `ui/components/Common.kt` (ChoiceChip), `ui/SettingsScreen.kt` / `ui/SettingsTail.kt` / `ui/SettingsBatch3.kt` (rows), `ui/LogScreen.kt` (water stepper), `ui/CalendarScreen.kt` (DayCell), `ui/theme/Theme.kt` (text colours).
**Behaviour:**
1. `ChoiceChip`: raise to at least 48dp tall (`Modifier.heightIn(min = 48.dp)` on the `Surface`, or padding `vertical = 12.dp`). Keep the circle shape and wrap behaviour.
2. Every settings row that opens a dialog or page (group cards, Last period started, due date, log groups row, language row, link rows, accordions): 56dp minimum, whole row clickable. `SwitchRow`: keep switch 48dp; tapping the row text should also toggle (optional but recommended: `Modifier.clickable` on the row calling `onCheckedChange(!checked)` while keeping the switch).
3. Water stepper in `LogScreen.kt`: 48dp buttons.
4. Text colour tokens: add `RoseText = Color(0xFFA8234F)`, `AmberText = Color(0xFF7A4E00)`, `SageText = Color(0xFF236454)` in `WillowColors`. Use `RoseText` everywhere Rose was used as a text/label colour on white or RoseSoft (SectionLabels "PERIOD"/"QUICK LOG"/"DAILY LOG", "Next period" label, Period phase pill text); `AmberText` for the Luteal pill text and Amber badges/text on AmberSoft; `SageText` for the Ovulation pill, "Fertile window" label and sage badges on SageSoft. Measured: RoseText 6.96:1 on white, 5.66:1 on RoseSoft; AmberText 6.06:1 on AmberSoft; SageText 5.65:1 on SageSoft. Keep the original `Rose`, `Amber`, `Sage` for fills, rings, bars and the calendar.
5. Dark theme not included here (UX-18).
**Acceptance:** every chip is ≥ 48dp tall; in Settings every card/row responds to a tap on its text and padding; water +/- buttons are 48dp; a contrast check of the changed text pairs reads ≥ 4.5:1; charts, rings and calendar colours look unchanged.

### UX-17 Small screens: Help, More, Import, Clinician, Onboarding, Undo row

**Where:** `ui/HelpScreen.kt`, `ui/MoreScreen.kt`, `ui/OnboardingScreen.kt`, `ui/ImportScreen.kt`, `ui/ClinicianSummaryScreen.kt`, `ui/LogScreen.kt`.
**Behaviour:**
1. Help: (UX-10 inset); replace the bottom "What Willow stores" card with one row linking to Privacy (or keep one line). No other change.
2. More (simple mode): replace the seven filled `Button`s with plain list rows (title + subtitle + chevron, 64dp, no plum fill); label the second row "Charts" to match the tab; keep all seven destinations.
3. Onboarding: add `contentPadding`/bottom spacer to the scrollable page content so the last goal card scrolls fully above the fixed button (about 90dp bottom padding).
4. Import, Clinician: only UX-10; verify the bottom action stays above the keyboard on Import.
5. Undo row in LogScreen: add `Modifier.semantics { liveRegion = LiveRegionMode.Polite }`.
**Acceptance:** Help header clear of clock; More rows are not filled; on Onboarding step 1 the fifth goal card can be scrolled fully into view and selected; Import's action is reachable with keyboard open; TalkBack announces the saved message.

### UX-18 Dark theme (separate project after UX-01..UX-17)

**Where:** `ui/theme/Theme.kt`, `MainActivity.kt`, `res/values/themes.xml` + new `res/values-night/themes.xml`, every screen that uses `WillowColors.Cream`, `WillowColors.Ink`, `Color.White` or pale chart colours (`WillowCard`, `ChoiceChip`, `CycleRing`, `WillowRoot` NavigationBar, dialogs, onboarding, calendar legend swatch for Ovulation, charts track colours `0xFFF4E6DD`, `0xFFFBE4EE`, `0xFFE6F6F1`).
**Behaviour:**
1. Add `WillowDarkColors` with: background `#171114`, surface `#21181D`, Ink `#F4ECEF`, Muted `#C3B4BB`, Line `#3A2C33`, Plum `#D889B8` (for text/icons) with Plum fill `#8E3A6E` for buttons, RoseSoft `#4A2331`, SageSoft `#1F3B35`, AmberSoft `#43331A`, PregnancySoft `#1F3350`; check every text pair ≥ 4.5:1 on the dark surfaces.
2. `WillowTheme`: pick scheme from `isSystemInDarkTheme()`; make `WillowColors.Cream`/`Ink`/`Muted` read from the active theme (CompositionLocal or `MaterialTheme.colorScheme`), or replace their uses with `colorScheme.background`/`onBackground`/`onSurfaceVariant`.
3. Replace `Color.White` in cards/chips/nav bar/dialogs with theme surface colours; replace chart track colours with theme-aware values.
4. `MainActivity`: `SystemBarStyle.auto(...)` or pick light/dark from `isSystemInDarkTheme()`; `values-night/themes.xml` with a Dark parent and `willow_cream` dark window background.
**Acceptance:** phone in dark mode: all screens listed in section 11 render dark with readable text and no white cards; phone in light mode unchanged; toggling system theme while the app is open re-renders correctly.

### UX-19 Short strings in 12 languages

**Where:** `res/values*/strings*.xml` for all 12 languages (es, fr, de, pt-BR, hi, ar, in, zh-CN, ja, ru, tr, it — plus the default `values`).
**Behaviour:** every new key in section 10 is added to the default file first, then to each translated file. If a translation is not ready, the existing `AppStrings` fallback to English must be confirmed before release; do not ship a key that is missing from `values/`.
**Acceptance:** set each language in the language dialog and open Today, Settings (top and Logging, Reminders), Charts, the Cycles sub-page and the updated dialogs: no key shows as raw text, no one-line summary is cut off or overlaps a chevron.

## 10. New and changed strings

One row per key. Add to `values/strings*.xml` and all 12 `values-*` folders.

| Key | English text | Used by |
|---|---|---|
| `root_tab_cycles` (changed) | Charts | bottom tab (UX-03) |
| `today_header_line` | %1$s · %2$s (greeting · short date) | Today header (UX-01) |
| `today_update_bar` | Update ready · %1$s (build %2$d) | update bar (UX-11) |
| `reminders_status_none` | No reminders on | Reminders (UX-02) |
| `reminders_status_on` | %1$d reminders on | Reminders (UX-02) |
| `charts_patterns_link` | Patterns — trends and insights | Charts bottom link (UX-03) |
| `cycles_using_history_link` | Using your logged history (%1$d cycles) · Change in Settings | Your cycles summary (UX-03) |
| `cycles_using_settings_link` | Using your settings · Change in Settings | Your cycles summary (UX-03) |
| `log_flow_one_tap_short` | Tap to save. Spotting does not count as a period day. | quick log (UX-04) |
| `log_add_details_short` | Symptoms, mood, note and optional groups | quick log (UX-04) |
| `action_done` | Done | quick log bottom bar (UX-04) |
| `log_group_none` | None | collapsed log groups (UX-04) |
| `log_group_added` | %1$d added | collapsed log groups (UX-04) |
| `settings_summary_reminders_none` | No reminders on | Settings group summary (UX-05) |
| `settings_summary_reminders_on` | %1$d reminders on | Settings group summary (UX-05) |
| `settings_summary_lock_off` / `_on` | App lock off / App lock on | Settings group summary (UX-05) |
| `settings_summary_hc_off` / `_on` | Health Connect off / Health Connect on | Settings group summary (UX-05) |
| `settings_summary_backup_off` / `_on` | Automatic backup off / Automatic backup on | Settings group summary (UX-05) |
| `set_prediction_advanced` | Prediction settings | Logging disclosure (UX-06) |
| `set_log_groups_row` | Log groups | Logging row (UX-06) |
| `set_log_groups_count` | %1$d of %2$d on | Logging row (UX-06) |
| `settail_backup_short` | Plain JSON file. Restore replaces everything on this phone. | Data and backup (UX-07) |
| `settail_share_short` | Make a file and send it with the phone's share sheet. | Data and backup (UX-07) |
| `settail_hc_what_shared` | What is shared? | Privacy and lock (UX-08) |
| `settail_privacy_row_sub` | What stays on this phone, and what uses the internet | Privacy and lock (UX-08) |
| `set_language_row` | App language | Language dialog (UX-09) |
| `set_learn_row_sub` | Health articles and the simple guide | About and diagnostics (UX-09) |
| `patterns_vitals` | Vitals | Patterns (UX-13) |
| `patterns_more_trends` | More trends | Patterns (UX-13) |
| `patterns_insights_locked` | More insights after 2 logged cycles. | Patterns (UX-13) |
| `learn_short_note` | General information, not medical advice. | Learn home (UX-14) |
| `learn_ask_guide_short` | Four short questions. No AI, no internet. | Learn home (UX-14) |

Where a new key replaces an existing one (e.g. `today_update_ready_build`, `log_quick_title`, `log_quick_subtitle`, `log_quick_detail_note*`, `log_back_to_quick`, `settings_groups_subtitle`, `cycles_chart_amber_note` if hidden by UX-03), keep the old key in the files for now so translators and tests do not break; remove them in a later cleanup release.

## 11. Checks to add, and what I could not verify

**Screens I judged from code only (no screenshot in the artifact):** Patterns, Learn (home, article, guide), Privacy screen, Help, More (simple mode hub), the detailed log view, Import, Clinician summary. Before sign-off, add screenshots for these to `AppFlowTest.kt` (the emulator journey) so the next review sees them: `22-patterns-top`, `23-patterns-lower`, `24-learn-home`, `25-learn-article`, `26-privacy`, `27-help`, `28-more-simple-mode`, `29-log-detailed`, `30-log-detailed-lower`, `31-import`, `32-clinician-summary`.

**Device and theme:** all screenshots are Pixel 6 / API 34 / light. Mango's phone is a Galaxy S9 on a 390dp screen; add one emulator profile or screenshot pass at 360-390dp width, default font, and a dark-theme run after UX-18. Also capture: all reminders ON (to check the expanded Reminders page), one cycle logged vs three cycles logged vs no data (Charts and Patterns differ a lot), and a language render for German and Arabic (RTL).

**How to verify a change on the phone** (for each UX item above): build the debug APK, install on the S9, open the screen in light and dark system setting, and run the acceptance checks in the item; then set the language to German and check the new rows do not clip.

**What I could not verify:**
- Real scroll lengths on the S9: stated screen counts are computed from the Compose layout and the 1080x2400 screenshots, not measured on an S9.
- TalkBack and font-scale rendering (200%): the low-contrast labels and the 40dp chips were measured from the code and colours, not observed on a device.
- Notification scheduling after the Reminders merge: the screen only calls existing view-model methods, but the reminder behaviour itself should be re-tested on a phone after UX-02.
- Whether the screenshot test can navigate the new one-row layouts by their text labels (`AppFlowTest.kt` currently finds settings groups and buttons by label and section text); after UX-05/06/11 the labels stay the same, but the new collapsed rows need new steps and the stale `09-settings-health-connect.png` should be fixed there too.

## 12. What I need from Mango

1. **Which tab name he prefers:** "Charts" for the third tab (my recommendation; the sub-page stays "Your cycles"), or "Cycles" for the tab with the sub-page renamed "History".
2. **A decision on dark theme:** does he want Willow to follow the phone's dark mode? It is a real piece of work (UX-18) and is not part of the calm-up pass; I would ship UX-01..UX-17 first.
3. **A day on the S9 after the top four changes** (Today, Reminders, Charts, quick log): does "too much on one page" feel gone, or is any page still dense? A photo of the Today and Reminders screens is enough.
4. **Whether the phase tip belongs on Today or in Learn.** I moved it to Learn; if he misses it on Today, one compact line ("Tip for today ›") can sit above the footer.
5. **Words for the new one-line summaries** in his own voice, if he wants them in his tone rather than mine; the English drafts are in section 10.

## 13. One-page summary

- **Today** should be: ring, one "Log today" button, next-period and ovulation countdowns, one collapsed "How this is predicted" row, footer. Everything else already lives on another page.
- **Reminders** has two cards for the same switches; keep one card, one switch per reminder, and hide time/days until a reminder is on.
- **Charts** opens with navigation buttons and eight chart cards, most empty; keep four cycle charts, hide empties, rename the tab "Charts", and give "Your cycles" one summary card plus a clean history list.
- **Quick log** saves twice; tap-a-flow is the save, the bottom button becomes "Done", the date card goes, and the pregnant/delete actions move to the ⋮ menu.
- **Everywhere else:** one home for each duplicate, headers clear of the clock, 48dp chips, darker Rose/Amber/Sage text, then dark theme as its own project.
