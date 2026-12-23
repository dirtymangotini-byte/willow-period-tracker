# Willow vs the cycle-tracking market

**Current-build review and top-10 scan**

Edition 2 · 23 December 2026  
Companion to Edition 1 (the earlier review, not in this repository). This edition replaces Edition 1's Willow baseline and feature plan with what the public repo contains now (commit `b4f655b`, version 1.4.0).

**Scope:** read the current Willow repo, scan the ten most popular standalone cycle-tracking apps, check 2026 reviews and Reddit/forum discussion, and compare Willow with the wider market. No app code was changed.

---

## 1. Short answer

**Willow has moved from a clean basic tracker to a feature-rich, private alternative.** Since Edition 1, the public repo has added prediction ranges and reasons, five life-stage modes including pregnancy and perimenopause, a detailed optional log, an offline health library with a rule-based guide, patterns and a clinician summary, encrypted local backup, app lock, discreet notifications, inclusive-language settings, flexible reminders and a full Health Connect round trip. Most of Edition 1's list exists now in some form.

**The biggest remaining gaps are not more features. They are five fixes:**

1. **Import is not real yet for the top competitors.** Willow accepts pasted CSV with date, flow and note columns. Flo exports JSON/TXT, Clue exports a password-protected JSON ZIP, and Apple Health exports PDF or an XML ZIP. The app's text says these exports can be pasted, and that is not true for typical files. This is the main barrier for a Flo or Clue switcher.
2. **Some prediction copy still fights the honest-predictions design.** Today still shows "Chance of pregnancy: Low/Medium/High" and "X late". The range is the shortest-to-longest recent cycle, and a fertile window still appears when cycles are flagged as irregular. The reasons and certainty badge are good; the remaining labels undercut them.
3. **Automatic backup is on the same phone.** Encrypted scheduled backups are a strong improvement, but they do not survive loss, theft or a broken phone unless the user manually shares a copy. There is no file picker or user-chosen backup folder.
4. **The updater is a hobby-grade trust path.** It checks only that the download is a Willow APK, not a hash or signature. The APK is a debug build signed with a keystore committed to the public repo with a known password. Android therefore trusts any APK signed with that key as an update. The daily update check also has no off switch in Settings.
5. **The health library is source-cited, not visibly clinician-reviewed, and the guide has no general red-flag interrupt.** There is no named reviewer or review date. Only a positive pregnancy test sets the urgent flag; heavy bleeding with dizziness or severe one-sided pain do not get an emergency route.

**On the market:** the loudest truth is that **star ratings do not measure trust**. Period Calendar (about 4.9 from 4.9M Play ratings) is one of the top download apps, but Mozilla scored it 6/10 for privacy and found it sending device details to ad systems from launch. Maya and My Calendar have millions of users and heavy price/ads complaints. Flo has about 80 million monthly users and a new Google Health partnership, but also a long billing-complaint trail and a 2025 data-sharing settlement. Clue is the strongest big-app privacy and content player, but its users complain about pop-ups and its own import gap. Euki, an open-source, no-account tracker, scored 10/10 in Mozilla's 2026 test; Drip and Perla are smaller privacy-first options.

**Willow's position is real but narrow:** it is for Android users who want Flo-level logging and life-stage features without an account, ads, a subscription or a cloud store. It does not need an AI chat to compete. It does need to make migration, recovery and prediction safety as strong as its privacy story.

---

## 2. How I checked Willow

I read the public repository at commit `b4f655b` (23 December 2026, version 1.4.0, versionCode 5). I read the README, manifest, Gradle build, prediction and import logic, backup and passphrase code, health library and guide flows, identity and reminder logic, update manager, workflow and the main UI screens.

I did **not** run the APK or execute the test suite in this chat, and no app code was changed. Code references below are to the public repo's `app/src/main` files. The repo README says updates publish a debug APK to GitHub Releases; the workflow and signing config confirm that.

---

## 3. What Willow has now

| Area | Current build (`b4f655b`) | Assessment |
|---|---|---|
| Account, ads, cloud | No account, no ads, no analytics. Local Room database, DataStore, `allowBackup="false"`. INTERNET permission exists only for the GitHub updater. | Still Willow's clearest advantage. The updater is the one exception and needs the fixes in section 8. |
| Prediction | Range around next period and fertile window; certainty label; plain-English reason; irregular/long-cycle note; learned cycle and period lengths from the last six valid cycles; missed-log outlier handling. | Strong direction. But Today still shows "Chance of pregnancy: Low/Medium/High", counts "X days late", and shows a narrower "most likely" fertile range even when certainty is irregular. The range is min-to-max, not a trimmed estimate. |
| Life-stage modes | Five: Track my cycle, Trying to conceive, Contraception reminder only, Pregnancy, Perimenopause & menopause. Mode changes Today cards, log fields and content. Pregnancy mode adds week, trimester, due date and appointments. | More than most competitors in a free app. Missing: irregular/PCOS mode, no-period/symptom journal for hormonal contraception or after surgery, postpartum/loss, and a proper teen mode. Simple mode is separate. |
| Logging | Flow, 13 symptoms, 8 moods, discharge, sex, ovulation test, water, temperature, weight and note, plus optional groups for sleep, exercise, cravings, appetite, headache/back pain/breast tenderness severity, skin, digestion, libido, medication text, evening temperature, perimenopause signs and appointments. Quick log is flow-first. | Good depth without forcing it. Gaps against Flo, Clue and Fertility Friend: no custom tags; no severity for cramps or pelvic pain; no contraception method (only a pill reminder); medication is free text; LH test is only negative/positive. |
| Mode gating | Discharge, sex and ovulation test appear **only** in Trying to conceive. | This is too narrow. A user tracking their cycle may want to log discharge, sex or an LH test without declaring a pregnancy goal. It also hides fields that existed in the earlier build. |
| Learn and guide | Eleven short articles bundled offline with NHS, WHO, ACOG and NICE links; four fixed flows: late period, heavy bleeding, irregular cycle, bad period pain. No AI model, no network. | Good base. No named clinical reviewer or review date is stored with the articles. Only the positive-pregnancy-test outcome sets `urgent`; heavy bleeding and pain flows do not route to urgent care for emergency signs. Missing topics include emergency contraception, ectopic pregnancy, miscarriage, first periods/teens and mental health. |
| Import | Settings → Your data → Import. Paste CSV text (200,000 character cap), pick date/flow/note columns, preview and merge. | **Major gap.** No file picker; no JSON, XLSX or XML; no symptom import. The on-screen text says to export from Flo, Clue, Apple Health or Google Health History and paste the CSV. Flo's official export is TXT or JSON; Clue's is a JSON ZIP; Apple's Cycle History export is PDF, and its full export is XML in a ZIP. This will fail for most real switchers. |
| Backup and export | Plain JSON backup; encrypted backup (PBKDF2-HMAC-SHA256, AES-256-GCM); scheduled automatic encrypted backup in app-private storage (every 1, 3, 7 or 30 days, newest three kept); "Share latest encrypted backup" through the share sheet; CSV logs/cycles; clinic PDF; clinician summary text. | Good local protection and good export variety. Automatic backup stays on the same phone, so it does not protect against phone loss. The passphrase is sealed with an Android keystore key on that phone so the schedule can run. Sharing a copy is manual. |
| Clinic report | One-page A4 PDF with cycle history, averages, variation, certainty, symptom/mood counts, notes and a disclaimer; clinician summary screen with date range and notes toggle. | Useful and better than most free apps. No charts; temperature and weight are summarised as counts/ranges only. No BBT or weight chart in Patterns. |
| Reminders | Off by default. Period expected, daily log, pill/contraception, appointment and backup reminders. Per-reminder days, time and quiet hours. Silence-all control. | Strong. Notifications are discreet by default. No streak or guilt wording was found. |
| Privacy controls | Optional PIN or biometric app lock with 1/5/15-minute background timing; discreet notifications with three detail levels; privacy screen listing what stays local and the one network use. | Good. Source does not set `FLAG_SECURE`, so Android's recent-apps thumbnail can still show the last screen. No auto-lock screenshot hiding. |
| Health Connect | Optional. Reads and writes period flow, spotting, discharge, ovulation test, sex, basal body temperature (both readings), weight, water, sleep and exercise. Stable record IDs for round trips. | Solid. Temperature data is stored and synced but is not charted or used in predictions. |
| Patterns and insights | Cycle charts, trend cards, symptom-to-phase patterns, "period arrived outside range" card, sleep/exercise/pain/tenderness/cravings/skin/digestion/libido/perimenopause charts. | Good plain-English design. No temperature chart, weight chart or medication timeline. |
| Updates | Checks GitHub Releases at app start, at most once a day, plus a manual check. Shows release notes and an Update button. Downloads APK to cache; installs only after a tap. | Convenient. Auto-check always runs; no Settings toggle. Download checks package name only. Debug keystore is public. See section 8. |
| Identity and language | Pronouns (neutral, she/her, he/him, they/them), Hide gendered words, Who is tracking (my own cycle, partner, after hormones, after surgery or menopause). Applied to Today, Learn, clinician summary and notifications. | Good intent. README admits the pronoun rewrite is partial. Many old strings are still hard-coded English. |
| Accessibility and localisation | New screens use string resources, heading semantics, content descriptions and 48dp targets. Simple mode scales text 1.2× and reduces Today cards. README says older screens are not fully localised or audited at 200% font. | Honest but incomplete. The current UI has about 110 hard-coded `Text("…")` calls and 172 string resources; no second language ships. |
| Help and diagnostics | Offline searchable Help; diagnostics with app/Android/database version, row counts, Health Connect grant state, reminder state and a local error log with no cycle details; shareable text; Start fresh requires typing `ERASE`. | Good self-service design and consistent with no telemetry. |

---

## 4. The ten most popular standalone cycle apps

"Most popular" is not one number. Some companies publish monthly users; others only show installs, cumulative sign-ups or app-store counts. The ranking below uses the best public scale evidence I could find, in this order: monthly active users, worldwide download ranking, then store installs. It is a scale ranking, **not a quality or privacy ranking**. Ratings are rounded and were checked in December 2026. Counts and prices change by country and promotion.

| # | App | Best public scale evidence | Store ratings (iOS / Google Play) | Price |
|---|---|---|---|---|
| 1 | [Flo](https://apps.apple.com/us/app/flo-cycle-period-tracker/id1038369065) | **80M+ monthly users** (Google Health, Oct 2026); 100M+ Play installs; 570M cumulative downloads reported | 4.7 / 2.1M; 4.8 / 5.25M | Free core. Premium IAP $1.99–$92.99, common annual offers about $48–$60. No single list price. |
| 2 | [Clue](https://apps.apple.com/us/app/clue-period-cycle-tracker/id657189652) | **10M monthly users** (last company figure, 2025); 1M paid subscribers (2025); 50M+ Play installs | 4.8 / 410K; 4.6 / 1.52M | Free core. Clue Plus $9.99/mo or $39.99/yr in the US. |
| 3 | [Period Calendar – Period Tracker](https://play.google.com/store/apps/details?id=com.popularapp.periodcalendar) | **#2 worldwide period-app downloads, H1 2026** (Statista, values paywalled); 100M+ Play installs; ~230M Android installs (AppBrain estimate) | 4.9 / 175K; 4.9 / 4.9M | Free with ads. IAP including $2.99 remove-ads and weekly/monthly/yearly premium tiers. |
| 4 | [My Calendar / Period Tracker and Calendar](https://play.google.com/store/apps/details?id=com.lbrc.PeriodCalendar) | 10M+ Play installs; about 34M Android installs (AppInsider estimate, Dec 2026) | 4.8 / ~53K; 4.9 / 552K | Free with ads. Optional premium subscription; cloud backup optional. |
| 5 | [Maya](https://play.google.com/store/apps/details?id=in.plackal.lovecyclesfree) | 10M+ Play installs; company says 10M+ users; large review base in India | 4.8 (US); Play 4.5–4.8 / ~250K | Free with ads. Paid plan; reviews in 2026 cite rises to about $25/year and an 800% increase for some users. |
| 6 | [Eve by Glow](https://apps.apple.com/us/app/glow-eve-period-tracker/id1002275138) | Company claims 25M+ users across Glow apps; 1M+ Play installs; 114K iOS ratings | 4.7 / 114K; 4.1 / 27.7K | Free with ads. Glow Premium $69.99/yr; $99.99 lifetime. |
| 7 | [Stardust](https://apps.apple.com/us/app/stardust-period-tracker/id1495829322) | 1M+ Play installs; 123K iOS ratings; no published active-user number | 4.8 / 123K; 4.5 / 23.6K | Free core. Stardust Super $6.99/mo; annual around $30. |
| 8 | [Natural Cycles](https://apps.apple.com/us/app/natural-cycles-birth-control/id765535549) | 6M+ cumulative users; 1M+ Play installs; FDA-cleared contraceptive | 4.8 / 31K; 4.4 / 23.6K | $21.99/mo or $149/yr. Needs a basal thermometer or compatible wearable. |
| 9 | [Ovia](https://apps.apple.com/us/app/ovia-cycle-pregnancy-tracker/id570244389) | 22M+ women and families supported since 2012 (company, cumulative); 82K Play ratings | 4.8 / 91K; 4.6 / 82K | Free. Funded by employer and health-plan customers. |
| 10 | [Fertility Friend](https://apps.apple.com/us/app/fertility-friend-ff-tracker/id443919067) | "Millions" of users (company, no MAU); 1M+ Play installs; long-running TTC charting community | 4.8 / 7.4K; 4.5 / 18.3K | Free charting. VIP $45.99/yr, $10.99/30 days or $21.99/90 days; no auto-renewal. |

**Ranking confidence.** Positions 1–4 are well supported by company figures, store install counters and download studies. Positions 5–8 sit in a similar install band; swapping them would be reasonable. Positions 9–10 depend on cumulative claims and single-store estimates. No audited active-user number is available for Period Calendar, My Calendar, Maya, Eve, Stardust, Ovia or Fertility Friend. Sources for this table: [Google Health–Flo partnership](https://blog.google/products-and-platforms/products/google-health/commitment-womens-health-flo-health-partnership/), [Clue scale](https://helloclue.com/articles/about-clue/clue-reaches-1-million-paid-subscribers-cementing-position-as-leading-data-driven-women-s-health-intelligence-platform), [Statista download ranking](https://www.statista.com/statistics/1307702/top-period-tracker-apps-worldwide-by-downloads), [AppBrain Period Calendar](https://www.appbrain.com/app/period-calendar-period-tracker/com.popularapp.periodcalendar), [Natural Cycles](https://www.naturalcycles.com/about), [Ovia](https://www.oviahealth.com/blog/ovia-health-by-labcorp-expanding-the-future-of-womens-health-2). Store links are in the app names.

### 4.1 Large platforms and privacy-first niche apps

Apple, Samsung, Google and the wearable makers are not standalone period apps, so they are excluded from the ten above. They still matter to Willow because they own the phone and the sensor data.

| Product | Scale and ratings | Price | Why it matters to Willow |
|---|---|---|---|
| [Apple Cycle Tracking](https://support.apple.com/en-us/120356) (inside Apple Health) | Health app about 3.0 / 9.3K US ratings; cycle feature has no separate rating | Free; Apple Watch needed for wrist temperature | The privacy and calm-design benchmark. Watch temperature, PDF cycle history, cycle-deviation alerts and menopause stages. iPhone only. |
| [Samsung Health](https://www.samsung.com/us/support/answer/ANS10004563) | Reported at 77M+ monthly users (Apr 2026, third-party); whole-app Play rating varies from about 3.1 to 4.0 by region; iOS 4.7 / 36K | Free | Android-only cycle tracking; Galaxy Watch 5+ or Ring gives skin-temperature predictions; delete-all-cycle-data control. Tied to a Samsung account. |
| [Google Health](https://play.google.com/store/apps/details?id=com.fitbit.FitbitMobile) (formerly Fitbit) | Whole app Play 3.6 / 1.34M; iOS about 4.5 / 689K | Cycle feature free; Premium adds AI coach | Works without a device. Partner sharing and pregnancy pause. Google account required. Migration complaints are severe. |
| [Oura](https://apps.apple.com/us/app/oura/id1043837948) | About 5M paid members (S-1, Jun 2026); 4.9 / 336K iOS; 4.7 / 42.7K Play | Ring from $349 plus $5.99/mo or $69.99/yr; Cycle Insights needs Gen3+ and membership | Passive temperature and heart-rate data; six-month report; strong trends. Expensive and membership-gated. |
| [Garmin Connect](https://play.google.com/store/apps/details?id=com.garmin.android.apps.connectmobile) | About 45M active users (third-party estimate); 4.4 / 61K iOS; 4.7–4.8 / 1.12M Play | Free cycle tracking; Connect+ optional | Cycle types include perimenopause, no period and irregular; watch logging. Users say the charts and temperature view are barebones. |
| [Euki](https://eukiapp.com/), [Drip](https://dripapp.org/) | Small, privacy-first; Euki scored **10/10** in Mozilla's 2026 test | Free / donation | The closest peers to Willow's privacy promise. Euki is open source, local and needs no account. Drip is open source, local, Germany-based and inclusive. |
| [Perla](https://perlaapp.com/), [Hormona](https://www.hormona.io/), [Premom](https://premom.com/) | Small or mid-size; Perla new, Hormona tests, Premom large in TTC | Perla $2.99/mo–$49.99 lifetime; Hormona app + paid urine tests; Premom free + paid strips | Perla shows local on-device AI; Hormona shows test-plus-AI; Premom shows LH-strip demand. Premom faced a 2023 FTC action. |

### 4.2 What changed in the market in 2025–2026

- **Big platforms are buying into cycle data.** On 12 October 2026, Google Health announced a multi-year partnership with Flo. It promises opt-in sync between Flo and Google Health from early 2027, per-type consent, and no use of Flo data for ads or sale to other developers. Google Health Coach integration is Premium-only. Flo's data scale and Google's sensor data together raise the bar for what "personalised" means ([Google](https://blog.google/products-and-platforms/products/google-health/commitment-womens-health-flo-health-partnership/)).
- **The Fitbit name is disappearing.** The Fitbit app became the Google Health app on 19 May 2026. A Google account is now required, and Fitbit account support ended. This is connected to some of the most serious data-loss complaints in section 6 ([Google Help](https://support.google.com/googlehealth/answer/17068213?hl=en)).
- **AI chat is now standard in big apps; safeguards are the differentiator.** Clue's "Chat With Your Data" is optional, off without consent, uses Anthropic on AWS inside the EU, and forbids training on user data. Clue says high-risk topics are filtered and clinical experts review outputs ([Clue](https://helloclue.com/articles/about-clue/how-clue-is-approaching-ai-technology)). Flo, Google Health Coach, Oura Advisor, Garmin Connect+ Active Intelligence and Glow Coach all sell or bundle AI insight. Perla shows AI can run on the phone, but only on supported iPhones. Willow's fixed-guide approach is a valid choice, not a failure to copy.
- **Privacy enforcement continues.** Google and Flo agreed to pay $56M to settle a class action about health data used for targeted advertising ([Reuters](https://www.reuters.com/sustainability/boards-policy-regulation/google-flo-health-pay-56-million-period-tracking-app-privacy-case-2025-09-25)). Mozilla's July 2026 test scored Euki 10/10, Clue 8/10, Flo 7/10, Period Calendar 6/10, Spot On 5/10 and Stardust 2/10 ([Mozilla](https://www.mozillafoundation.org/en/nothing-personal/period-ovulation-trackers/)). Ad-supported download leaders can hold 4.9-star ratings and still send device data to ad systems from launch.
- **Passive temperature is the accuracy frontier, and hardware is how companies sell it.** Natural Cycles added new band and ring hardware in late 2026; Oura, Samsung, Apple and Garmin all use wrist or ring temperature. Willow cannot match a sensor it does not own. Its honest route is to read Health Connect, chart the data clearly and never pretend a calendar is a temperature algorithm.
- **Perimenopause is now mainstream; irregular and "no period" users are still uneven.** Flo, Clue, Apple, Garmin, Natural Cycles and Oura all have perimenopause or menopause content or modes. Garmin's cycle types are the clearest example of designing for people without a regular cycle. Willow has a perimenopause mode now, but no irregular/PCOS mode and no no-period journal.

---

## 5. What reviewers and users say in 2026

I checked recent App Store and Google Play review excerpts, Reddit threads and official user forums from 2025–2026. Store-review extracts often hide the individual star value, so most quotes are tied to the app's overall rating and date. Reddit and forums are self-selected: people post when they are angry, and a rare problem can look common in a complaint thread. The "how common" column is a judgement across the sources I sampled, not a measured rate.

### 5.1 Complaint themes, ranked

| Rank | Theme | How common | Severity | What the 2026 evidence shows |
|---|---|---|---|---|
| 1 | **Upsell, ads and price increases** | Very high | High | Clue users report 2–4 pop-ups per session. Flo users describe "relentless" discount offers. Maya reviewers report jumps from $4.99 to $24.99/year and one called it an "800% price increase". Natural Cycles users report £39.99 → £89.99 and $119 → $149. Free apps carry ads. |
| 2 | **Billing, auto-renewal and cancellation** | High | High | Flo reviews describe duplicate charges and a six-page cancel flow. Oura users say annual membership renewed even after cancelling. Eve users say a $2.99 offer became about $35. Flo's BBB record showed 24 complaints in three years, six about billing. |
| 3 | **Prediction errors and false "late" alarms** | Very high | High | Flo marks 90 days late while its calendar shows logged periods; Flo still sends late alerts to a user who entered the pill. Clue told a postpartum user her period was "440 days late". Fitbit rejects a second period log in perimenopause. Oura ignores logged cycles in perimenopause. Garmin cannot keep a 28-day cycle. |
| 4 | **Privacy and data-sharing distrust** | High | High | Mozilla's 2026 tests, Privacy International's 2025 research and the Flo settlement keep this live. Period Calendar, My Calendar and Maya run ad/analytics SDKs. Some user claims overstate current Flo sharing; the kernel of distrust is real. |
| 5 | **Poor fit for irregular cycles, PCOS, perimenopause, postpartum and contraception** | High | High | Apps push "could you be pregnant" prompts at PCOS users, fertility prompts at menopausal users, and late alerts at users on hormonal birth control. Clue has no way to record a pregnancy loss or birth; that produces impossible late counts. Fitbit, Oura, Garmin and Stardust all failed users with long or irregular cycles in 2025–2026 threads. |
| 6 | **Data loss and migration on phone change or rebrand** | Medium-high | High | Samsung Health users lost period history after a phone change. Fitbit→Google Health users reported missing or unusable history. Eve's merge into Glow lost years for some users. Clue accounts opened empty after a phone switch. Flo users say there is no way to move history to another app. |
| 7 | **Logging burden, clutter and feature regressions** | Medium-high | Medium | Flo added Duolingo-style streak pressure. Clue's pop-ups block logging. Oura only lets users log period days one at a time. Eve's redesign removed features users relied on. Some users want custom fields; others want fewer prompts. |
| 8 | **AI quality, support and refund friction** | Medium | High when it happens | Flo reviewers say the assistant waits until the paywall to answer. Oura users say the Advisor lost access to useful data and support is "only an AI chat bot". Natural Cycles' 14-day return window can close before its algorithm has learned a cycle. |
| 9 | **Notification tone and timing** | Medium | Medium | Oura users report getting 8–20 notifications at once. Late and "something is off" alerts frighten users in pregnancy or perimenopause modes. Fitbit's "period too close" error blocks correct logging. |
| 10 | **Inclusion, partner support and cross-device gaps** | Medium | Medium | Partner users say Flo and Stardust show too little useful information. Samsung cycle tracking is Android-only, Apple is iPhone-only, Oura needs its ring and subscription. Reddit recommends Drip and Euki for privacy and inclusive language. |

### 5.2 Quotes from 2025–2026

**Paywall and price**

> "I had to close 4 individual popups where they insisted I buy premium. Literally just trying to put the data in and I open the app: 'HEY! DO U WANNA GIVE US MONEYYYY…?'"
> — Clue user, [r/TwoXChromosomes, 17 Sep 2025](https://www.reddit.com/r/TwoXChromosomes/comments/1njfk58/deleting_clue_because_they_sold_their_soul_to/)

> "I've been a Natural Cycles subscriber for 10 years, but this year will be cancelling. It's going up from £39.99 to £89.99 per year. A £50 increase is unjustifiable."
> — Natural Cycles user, [r/NaturalCyclesBC, 17 May 2025](https://www.reddit.com/r/NaturalCyclesBC/comments/1kotcsi/price_increase)

> "I have enjoyed using this app for 10yrs and I bought the subscription plan at $4.99/yr. Now they want to up the charge to $24.99/yr?!!!!?!!!"
> — Maya user, [Google Play, 23 Oct 2026](https://play.google.com/store/apps/details?id=in.plackal.lovecyclesfree)

> "I received a notification that as a reward for over 10 years of use, I had access to an exclusive offer of $2.99/month subscription to premium… To my surprise, I was charged ~$35 + a processing fee."
> — Eve user, [App Store review, 22 Oct 2025](https://apps.apple.com/us/app/glow-eve-period-tracker/id1002275138?see-all=reviews)

> "First, the relentless premium membership advertising is exhausting. Every time I open the app, there's another 'limited-time only' offer for 85% off. You can decline it a hundred times, and somehow it's still there the next time you open the app."
> — Flo user, [r/Periods, recent thread](https://www.reddit.com/r/Periods/comments/1xr1rru/flo_app_alternatives/)

**Prediction, "late" and life stage**

> "I recently got on the pill and even though I changed my Flo settings to indicate that I'm using the pill, it doesn't update any of the calculations for my cycle. It keeps pinging me saying my period is late etc."
> — Flo user, [r/birthcontrol, 3 Jan 2025](https://www.reddit.com/r/birthcontrol/comments/1hsxqku/flo_app_not_accounting_for_the_fact_that_im_on)

> "every single month flo tells me that I'm 90 days late on my period, And that I have no periods logged. but when I look at the calendar, they're logged accurately."
> — Flo user, [r/TwoXChromosomes, 5 Feb 2026](https://www.reddit.com/r/TwoXChromosomes/comments/1qw6yuj/flo_app_keeps_telling_me_im_90_days_late)

> "'Your period is 440 days late…' … And the worst part of this app: there's no function for recording the end of a pregnancy! No miscarriage, but also, NO BIRTH!"
> — Clue user, [r/beyondthebump, 19 Feb 2025](https://www.reddit.com/r/beyondthebump/comments/1isze0p/your_period_is_440_days_late_learn_about_late/)

> "'You logged a period too close to this period date. Update or delete you previous log to add another.' WTF FitBit?"
> — Fitbit user in perimenopause, [r/Perimenopause, 12 May 2025](https://www.reddit.com/r/Perimenopause/comments/1kl0eyq/fitbit_doesnt_understand_peri)

> "I logged each day of her stay in the app and the app just…ignored the inputs… the app is like 'hey, did you start bleeding yet?!' Yes, on day 14 gotdamn it."
> — Oura user, [r/ouraring, 20 May 2025](https://www.reddit.com/r/ouraring/comments/1kr84hw/oura_wont_recognize_irregular_menstrual_cycle)

> "The app appears to be unable to correctly calculate a simple 28-day cycle. This honestly makes me question the reliability of Garmin's health features as a whole."
> — Garmin user, [Garmin Forums](https://forums.garmin.com/apps-software/mobile-apps-web/f/garmin-connect-mobile-ios/438920/incorrect-menstrual-cycle-callendar)

> "It feels certain enough that my period should start on a certain day to bombard me with 'could you pregnant???' messages just a day later."
> — User with PCOS, [r/PCOS, 18 Mar 2025](https://www.reddit.com/r/PCOS/comments/1jei2v3/are_there_any_period_trackers_that_can/)

> "My current app keeps cheerfully telling me my period is '3 months late!' (No kidding, Sherlock) or asking me if I want to track my fertility (hahahahaha… after 3 kids absolutely not!)."
> — Menopausal user, [r/Menopause, 23 Mar 2025](https://www.reddit.com/r/Menopause/comments/1ji1o0d/looking_for_a_perimenopause_tracking_app_that)

**Privacy, data loss and migration**

> "I used to use Ovia but then was made aware ovia tracks and shares user data. I switched to stardust because of this."
> — User, [Peanut forum, 10 Jun 2025](https://www.peanut-app.io/posts/4ho3v-45a/can-anyone-recommend-a-good-period-tracker). This shows how users reason about privacy; Mozilla's 2026 test later scored Stardust 2/10 and Ovia was not among the six tested.

> "It has deleted it all saying I have never had a period any help is welcomed"; follow-up: "I got a new phone around a month ago but the data has always been there."
> — Samsung Health user, [Samsung EU Community, 17 Apr 2025](https://eu.community.samsung.com/t5/other-smartphones/period-tracking-gone/td-p/12151594)

> "All of my cycle information since 2018 is deleted with this 'upgrade'… It was a calendar for when I had my miscarriage, a visible view of my pregnancy and post partem journey. It's all gone."
> — Eve user, [Google Play review, Dec 2024](https://play.google.com/store/apps/details?id=com.glow.android.eve)

> "I've been using Flo for years and i wish their was a way to sync the data to a new app but I haven't found one yet."
> — Flo user, [r/Periods, 21 Sep 2026](https://www.reddit.com/r/Periods/comments/1wksniq/flo_sucks)

> "Heads up Fitbit users who migrated data to google in order to 'preserve' it -- The data they give you back when you download it in order to look at your history is garbage data."
> — Fitbit user, [r/fitbit, 4 Aug 2025](https://www.reddit.com/r/fitbit/comments/1mhns8v/google_download_of_fitbit_data_give_absolute)

**Logging, AI and support**

> "Why are we suddenly copying Duolingo? Daily check-ins, streak maps and notifications counting down the hours until your streak expires? Seriously?"
> — Flo user, [r/Periods](https://www.reddit.com/r/Periods/comments/1xr1rru/flo_app_alternatives/)

> "For some bizarre reason (am I being dumb?) I can only log the start date - Oura has me down as having only a one day period." Oura support reply: "Currently, in the Oura app, you can only log period days individually."
> — [r/ouraring, 24 Jun 2025](https://www.reddit.com/r/ouraring/comments/1lj6p0s/logging_full_period_on_oura/)

> "I tried reaching Oura support, but that was a fool's errand - no phone numbers, only an AI chat bot."
> — Oura user, [r/ouraring, 23 Oct 2025](https://www.reddit.com/r/ouraring/comments/1oe932z/beware_of_the_oura_health_panel_fiasco)

> "When I contacted customer support, they told me the algorithm needs multiple full cycles to 'work properly.' But their return window closes in 14 days so you can't even finish one full cycle."
> — Natural Cycles user, [r/NaturalCyclesBC, 18 Dec 2025](https://www.reddit.com/r/NaturalCyclesBC/comments/1pq3dg5/review_of_the_natural_cycles_band_their_customer)

### 5.3 What users recommend instead

- **Fertility Friend** for BBT charting, TTC and irregular cycles. It is the most common "serious tracker" recommendation. Users accept its dated interface for the chart depth.
- **Premom** for LH strip tracking and TTC. It also faces privacy and paywall criticism.
- **Stardust** for tone, design and younger users. This is a privacy risk: Mozilla scored it 2/10. Users often choose it on vibes, not evidence.
- **Clue** for perimenopause and science content, usually with a complaint about pop-ups.
- **Apple Health** for a free, private iPhone default, even with prediction bugs.
- **Drip and Euki** for privacy-first and inclusive tracking. Both are closer to Willow's model than Flo is.
- **Period Calendar / My Calendar** for a free, simple, no-login calendar. Users tolerate ads; privacy researchers do not.

### 5.4 Limits of this scan

- Reddit has no denominator. A broken migration or a billing dispute is visible because the person posted; it does not show the share of users affected.
- Billing claims and "data selling" claims are user assertions. Mozilla's 2026 test did not find Flo sharing logged health data with ad partners; it did find AppsFlyer contacted at launch even when tracking was denied. The $56M settlement covers earlier conduct (2016–2019).
- I found little 2025–2026 Reddit volume on Ovia and almost none on Period Calendar or My Calendar; most of their complaint evidence comes from store reviews, app-review analyses and privacy research.
- I found no direct trans or non-binary user thread. The inclusion evidence is mostly research and product-policy evidence.
- Several store-review quotes cannot be tied to an individual star value. Dates on Reddit are as shown by the search index; a few are relative ("7d ago") rather than absolute.

---

## 6. Willow compared with the market

### 6.1 Against the ten most popular standalone apps

| App | What it does better than Willow | What Willow does better | Verdict for a switcher |
|---|---|---|---|
| **Flo** | Scale and polish. 80+ symptoms, 100+ experts' content, AI assistant, perimenopause suite, TTC and pregnancy content, partner mode, Secret Chats, wearable and Google Health integration. | No ads, no subscription, no account, no cloud. Local encrypted backup, app lock, discreet notifications, offline library, free clinic PDF, no upsell or streak pressure. | Flo wins on breadth and convenience. Willow wins on cost, privacy and calm. Willow needs real Flo JSON import to make switching realistic. |
| **Clue** | Strong science library, Chat With Your Data, perimenopause/pregnancy/TTC modes, wearable integrations, granular consent and good inclusive language. | Free, no pop-ups, no account, offline, local backup, app lock and privacy screen. Willow's library is smaller but bundled; Clue's import is also impossible. | Closest values competitor. A Clue user who leaves over pop-ups or data processing is Willow's best prospect; import and content depth are the gaps. |
| **Period Calendar** | Huge simple free calendar, local core, no account needed, themes, long history of use. | No ads or ad SDKs, explainable ranges, health library and guide, life-stage modes, clinic PDF, encrypted backup, app lock, richer logging. | Period Calendar wins on simplicity and habit. Willow wins on privacy, safety wording and depth. This is the app Willow must beat for "free and simple". |
| **My Calendar** | Very large user base, optional cloud backup, simple calendar, themes, cross-device recovery when backup is on. | No ads, no account, local encryption, no ad ID sharing, clinic PDF, evidence-cited library, more detailed modes and explanations. | Willow wins on privacy and features. My Calendar wins on effortless cloud backup and mainstream polish. |
| **Maya** | Multi-device cloud backup, partner sync, biometric lock, pregnancy mode, large regional user base. | No account, no ads, no server, no price hikes, local backup, no ad SDKs, more transparent privacy and no fertility upselling. | Maya wins if a user wants free cloud sync across phones. Willow wins on trust and no-cost ownership. |
| **Eve by Glow** | Community, sexual-wellness content, GlowGPT, larger content set and partner features. | No ads, no account, no AI upsell, local data, offline library, app lock, encrypted backup, no forced redesign or merger risk. | Eve wins on community and extras. Willow wins on privacy and stability. |
| **Stardust** | Playful brand, astrology and moon features, friend and partner sharing, large social appeal with younger users. | Real privacy (no network for health data), evidence-cited content, honest ranges and safety copy, no ad/analytics SDKs, no subscription. | Stardust wins on personality. Willow wins on substance. Mozilla's 2/10 score gives Willow a clear contrast to explain. |
| **Natural Cycles** | The only FDA-cleared contraceptive here; temperature-based algorithm, wearable, all life-stage modes, regulated claims and clinical reporting. | Free, no hardware, no subscription, local-only, deeper symptom/mood logging, offline library and guide. | Natural Cycles wins on temperature-based birth control. Willow should never compete on that claim. It can compete for users who want awareness without a subscription or wearable. |
| **Ovia** | Free breadth across cycle, TTC, pregnancy, postpartum and menopause content; employer and health-plan coaching; no consumer paywall. | Local-only, no account, no employer/health-plan data link, no de-identified data sharing, no seven-year retention policy, no AI/LLM data use, stronger data controls. | Ovia wins on free breadth. Willow wins clearly on privacy and data ownership. |
| **Fertility Friend** | Deepest charting, custom fields, BBT/CM/OPK, two ovulation detectors, FAM support, chart gallery, 30-day trial with no auto-renewal. | No account, no subscription, local data, modern plain-language UI, offline library, encrypted backup, clinic PDF, life-stage modes. | Fertility Friend wins for serious TTC charters. Willow wins for privacy, modern design and cost. Adding custom tags and a BBT chart would close the main feature gap. |

### 6.2 Against the platforms and privacy-first peers

| Product | Their edge | Willow's edge | Why it matters |
|---|---|---|---|
| **Apple Cycle Tracking** | Watch temperature, retrospective ovulation estimates, cycle-deviation alerts, menopause stages, PDF history, free, end-to-end encrypted iCloud option. | Android, much richer logging, offline health library and guide, life-stage modes, no Apple hardware lock-in. | Apple is the privacy and calm-design benchmark. Willow is the closest thing on Android, but it cannot match passive sensor data without a watch. |
| **Samsung Health** | Free, deep Galaxy Watch/Ring integration, skin-temperature predictions, all-day health ecosystem. | Works on any Android phone, no Samsung account, local-only, richer explanations and export, more control over data. | Samsung wins on hardware convenience; Willow wins on privacy and portability. |
| **Google Health** | Works without a device, partner sharing, pregnancy pause, Google Health Coach (Premium), huge ecosystem, Flo partnership. | No account, no cloud, no Google data linking, no AI coach subscription, local backup and PDF. | Google wins on AI and integration. Willow wins on data minimisation. Google Health's migration problems are a warning for any cloud account. |
| **Oura** | Sensor-driven predictions, six-month report, cycle phases, recovery and sleep context, strong trends. | Free, no ring or membership, no subscription, local data, permission-free core, more symptom breadth. | Oura wins for passive data and coaching. Willow can use Health Connect to borrow some of that data without becoming a hardware product. |
| **Garmin Connect** | Free, watch logging, cycle types including perimenopause, no period and irregular, activity and sleep context. | Better cycle explanations, BBT and symptom depth, PDF/clinician summary, no account, local data, no subscription. | Garmin's cycle-type breadth is a good model. Its users complain about missing charts and poor predictions; Willow can beat it on those. |
| **Euki / Drip** | Euki: open source, local, no account, Mozilla 10/10. Drip: open source, on-device, Germany-based, inclusive. | More features: modes, detailed logging, encrypted backup, clinic PDF, library and guide, reminders. | These are the true privacy peers. Willow is not the most private app in the category because of its updater; it is the most feature-rich local-first app. |
| **Perla / Hormona / Premom** | Perla: on-device AI on iPhone. Hormona: at-home hormone tests plus app. Premom: LH strips and TTC community. | Android, free core, no paid hardware/tests, no cloud AI, no strip scanning, no affiliate funnel. | Willow should not copy paid tests, strip scanning or on-device LLM. It can borrow Hormona's perimenopause content depth and Premom's LH logging detail. |

### 6.3 Gap scorecard

| Area | Market best | Willow now | Gap |
|---|---|---|---|
| **Import and switching** | No one is good. Natural Cycles syncs Apple Health on iOS; Clue says imports are impossible. | CSV paste only, date/flow/note. Flo JSON, Clue JSON ZIP and Apple XML/PDF cannot be used. | **Large.** This is the biggest blocker for a Flo or Clue switcher. |
| **Backup that survives phone loss** | Flo, Clue, Ovia, My Calendar, Fertility Friend use cloud accounts. | Encrypted scheduled backup on the same phone; manual share of latest copy; plain and encrypted restore. | **Medium.** Good encryption, wrong failure mode. |
| **Prediction honesty and safety** | Natural Cycles displays explicit red days when unsure; Apple labels ovulation estimates retrospective and not for contraception. | Ranges, reasons, certainty badge, irregular note. Still shows Low/Medium/High "chance", "X late" and a fertile window in irregular mode; range is min/max. | **Medium and safety-critical.** |
| **Life-stage fit** | Flo, Clue, Natural Cycles, Ovia, Garmin cover more stages. | Five modes; strong perimenopause signs; pregnancy week/due date. No irregular/PCOS mode, no no-period journal, no postpartum/loss mode, no teen mode. | **Medium.** |
| **Logging depth** | Flo, Clue, Fertility Friend have custom tags, severity, medication detail and more. | Rich optional groups, but no custom tags, no cramps/pelvic pain severity, no contraception method, medication is free text, sex/discharge/OPK hidden outside TTC. | **Medium.** |
| **Temperature / BBT** | Natural Cycles, Oura, Apple, Samsung and Garmin use temperature in predictions; Fertility Friend charts it deeply. | Health Connect reads/writes BBT; no BBT chart; no temperature use in predictions or insights. | **Medium.** |
| **Health content and guided safety** | Flo, Clue and Ovia have broad libraries; Clue and Google route high-risk questions carefully. | 11 offline articles with good public sources; 4 fixed flows. No named reviewer or review date; no emergency red-flag interrupt except "positive pregnancy test". | **Medium to large** for a health app. |
| **AI and data questions** | Flo assistant, Clue Chat With Your Data, Google Health Coach, Oura Advisor. | No AI. Fixed rules and articles; no natural-language questions about your own data. | **Deliberate.** Do not copy a cloud LLM. Consider later on-device summaries or better structured "ask your data" queries. |
| **Privacy and update security** | Euki and Apple are stronger on pure on-device/no-network; Clue has granular consent. | No account, no ads, no analytics, local DB, app lock. But auto update check has no off switch; debug signing key is public; updater verifies package name only. | **Small build, critical trust gap.** |
| **Clinic report** | Flo (premium PDF, 6 cycles), Clue (paid report), Apple (PDF), Oura (6-month report). | Free one-page PDF and text summary with chosen date range and notes; no charts; temperature and weight only as counts/ranges. | **Small to medium.** |
| **Notifications** | Most apps have reminders; few are discreet or flexible. | Per-reminder days, quiet hours, snooze-ish controls, pill, appointment, backup, no streak. | **At parity or ahead.** |
| **Inclusion and identity** | Clue language policy; Garmin cycle types for everyone. | Pronouns, gender-word hiding, who-is-tracking settings, neutral copy. Partial application; no non-binary identity field; many hard-coded strings. | **Small to medium.** |
| **Accessibility and localisation** | Flo and Clue localise widely. | New screens accessible; README admits older screens not audited; no second language; about 110 hard-coded UI strings. | **Medium.** |
| **Community and partner** | Flo Secret Chats, Stardust friends, Clue Connect, partner modes. | None. Manual share and clinic export only. | **Out of scope live; small manual option.** |

---

## 7. What Willow should do next

**Build-ready prompt for priorities 1–3:** [Willow build prompt](willow-build-prompt.md). It turns real Flo/Clue/Apple import, safer prediction wording and off-phone encrypted backup into one brief with exact UI copy and acceptance tests.

These are ordered for user impact, safety and trust. Sizes are rough: **S** about 1–2 weeks, **M** about 3–5 weeks, **L** more than 6 weeks for one developer. Every item fits the no-account, local-only model.

### 1. Make migration import real (P0, Large)

- **What.**
  - Replace paste-only CSV with a **system file picker** and support files, not just pasted text. Keep paste as an option.
  - Add parsers for the formats the biggest competitors actually provide: **Flo JSON/TXT** and **Clue JSON ZIP**. Add **Apple Health XML** from `export.zip` with streaming and a date/type filter if time allows; Apple's full XML can be hundreds of megabytes. Google Health/Fitbit CSV/JSON and generic CSV remain supported.
  - Import more than flow: period start/end, flow level, symptoms, moods, discharge, sex, ovulation test, notes and, where present, temperature and weight. Let the user map columns or review parsed counts before saving. Keep the merge rule: existing days keep their details; imported values fill gaps.
  - **Fix the copy immediately.** Today the Import and Help screens say to export CSV from Flo, Clue or Apple Health. They do not. Flo's official export is TXT or JSON; Clue's is a JSON ZIP; Apple's cycle history export is PDF and its full export is XML. Say that plainly until the parsers exist.
  - Do not upload anything. Parse on the phone, with sensible file-size limits and clear errors for damaged files.
- **Why.** Import is the top barrier for a Flo or Clue switcher and the one area where Willow currently overpromises. Flo's help page says TXT or JSON; Clue says JSON in a ZIP and that data cannot be imported back into Clue; Apple's support page says Cycle History PDF, while the all-data export is XML. This is also a direct win against every top-10 app, because none of them offers painless import.
- **Offline fit.** Complete. Use the Android file picker and local parsers; no server.
- **Done when.** A synthetic Flo JSON, a Clue JSON ZIP and an Apple Health XML export each import without upload, with a preview and a clear report of skipped rows. Re-importing the same file does not duplicate days. The UI no longer calls these CSV.

### 2. Fix the remaining prediction labels and irregular-cycle safety (P0, Medium)

- **What.**
  - Remove the Low/Medium/High **"Chance of pregnancy"** label from Today and the fertile-window card. Willow cannot estimate a person's chance of pregnancy from a calendar. Replace it with plain facts: "These are estimated fertile days. Willow cannot tell whether you can get pregnant today."
  - Replace "X days late" with neutral status: "Period not logged yet. The estimate was [range]." Do not count late days on Today; keep a short note in the prediction card. Offer a "start period" action.
  - When certainty is **IRREGULAR** or there are too few cycles, do not show a "most likely" fertile window or an ovulation estimate. Show the broad historical range and a clear "too variable to estimate" note. Make the range robust: use a trimmed range or interquartile-style middle span instead of raw shortest-to-longest, so one outlier does not widen every future prediction.
  - Make the fertile window wording consistent: "estimated, not contraception" everywhere, including calendar, export, clinician summary and notifications.
- **Why.** The current build gets the hard part right (reasons, certainty, ranges) and then undercuts it with a pseudo-probability and a late counter. Edition 1's evidence still applies: 46.2% of app users reported a two-day error more than 10 times a year (JMIR 2024); a calendar left at least one fertile day marked safe in 67% of cycles (medRxiv 2026); and users report severe anxiety from "late" and "could you be pregnant" prompts (section 5). Natural Cycles shows more red days when unsure; Apple labels its estimate retrospective and not for contraception. "Chance: Low" implies a level of certainty the method does not have.
- **Offline fit.** Complete.
- **Done when.** No screen shows a pregnancy probability. A user with variation above 7 days sees no single ovulation date and no "most likely" fertile window. A late period never increments a visible counter. The prediction basis explains how the range was trimmed and which cycles were excluded. Tests cover high variation, one outlier, missing logs and a late period.

### 3. Make encrypted backup survive phone loss (P0, Medium)

- **What.**
  - Add a **user-chosen backup location** through Android's folder picker: a Documents folder, removable storage or a synced local folder. Offer to write each scheduled encrypted backup there. Keep the app-private copy as a convenience, not as the only copy.
  - Add a **"Restore from file"** path that uses the file picker directly, separate from the plain backup import. Test restore on a clean install with the phone offline.
  - Show backup age and destination in plain words: "Last backup: today. Copies: this phone only" or "this phone + Documents/Willow". Warn after missed backups. Keep "Share latest encrypted backup" for manual transfer.
  - State clearly in the UI that an on-phone backup dies with the phone; a shared file does not.
- **Why.** Automatic encryption is good, but the current backup stays in app-private storage. If the phone is lost, stolen or broken, the backup is gone, and the user may not know until it is too late. Google Health's migration loss, Samsung's phone-change loss and Clue's empty-account reports show the damage. Cloud backup is the usual fix, but Willow can use a user-controlled folder instead of an account.
- **Offline fit.** Complete. Uses the system file picker and local encryption. No cloud SDK. If the user chooses a folder that a cloud app syncs, that is their choice; Willow should not assume it.
- **Done when.** A backup written to a chosen folder restores on a second phone from the file picker. A wrong passphrase leaves current data untouched. The UI says where the copy is stored. If the chosen folder becomes unavailable, the app shows a warning and keeps the last good local copy.

### 4. Harden the updater and make the privacy boundary true (P0, Small to Medium)

- **What.**
  - Stop shipping a debug-signed APK with a public debug keystore. Use a **private release signing key**, store it outside the repo, and publish APKs signed with it. Keep the debug key only for local debug builds.
  - Verify the downloaded APK before handing it to Android: publish a SHA-256 digest in the release notes and check it, and/or compare the APK signing certificate with the pinned Willow release certificate. The package-name check alone only proves the file is some Willow build.
  - Add an **automatic update check** switch in Settings. The user should be able to choose "check daily" or "manual only". If auto-check stays on by default, say so at first run. Do not send identifiers; use a fixed User-Agent with no device details.
  - Consider `FLAG_SECURE` as an option to block screenshots and recent-apps previews of health screens, or at least hide the app preview when app lock is on.
  - Keep the privacy screen honest: "No health data leaves the phone. Willow contacts GitHub Releases for updates."
- **Why.** Willow asks users to trust it with intimate health data. The current updater path has three weak points: the signing key is public, the download is checked only by package name, and the daily network call cannot be turned off in Settings. This is not an attack in progress; it is a trust gap that is easy to fix before the user base grows. The health-data comparison is otherwise strong against Flo, Stardust, Maya and the ad-supported calendars.
- **Offline fit.** The app stays offline except for this one endpoint. A manual-only setting lets a user make it fully offline after install.
- **Done when.** A release APK is signed with a private key, an update signed with the old debug key is rejected, a modified APK fails the hash check, auto-check can be turned off, and a packet capture during normal logging and browsing shows no requests beyond the update check.

### 5. Close the logging and mode-gating gaps that switchers will notice (P1, Medium)

- **What.**
  - Make **sex, discharge and ovulation test logs available in Track my cycle** as optional fields, not only in Trying to conceive. Keep them behind the detailed view so simple users are not overwhelmed. A user tracking their cycle can still want these data.
  - Add a **contraception method** field with start/stop dates (including "none" and "prefer not to say"). Do not give advice or doses. Add **cramps and pelvic pain severity** (mild/moderate/severe) and a "pain stops daily activity" flag. Add **LH faint/positive/negative**, not only negative/positive.
  - Add **custom tags** with a type (yes/no, severity, value) and archive support. Add structured medication (name, optional dose, start/stop) instead of one free-text line.
  - Add a local **"Ask my data"** query menu later if useful: for example, "Which symptoms most often appear in the three days before my period?" This is a fixed query over local data, not an LLM.
- **Why.** Flo advertises 80+ symptoms, Clue has 12 categories, and Fertility Friend has custom fields. The existing detailed log is already good; these gaps are why a power user from those apps still finds Willow thin. Hiding sex/discharge/OPK outside TTC is inconsistent with showing a fertile window in Track my cycle. A contraception field also makes the "Contraception reminder only" mode more coherent. Pain severity matters for endometriosis and clinic conversations; Fertility Friend's custom fields are a proven need.
- **Offline fit.** Complete.
- **Done when.** A user in Track my cycle can log discharge, sex or an LH test without switching mode. A user can add a custom tag, mark cramps as severe, add a contraception method and stop it on a date. Old logs still open; exports include the new fields; no field affects predictions unless explicitly stated.

### 6. Add irregular/PCOS, no-period and postpartum/loss modes (P1, Large)

- **What.**
  - **Irregular cycles / PCOS:** show median and spread, not a single average; hide or clearly withhold fertile-window and ovulation estimates when variation is high; let users log PCOS-related signs (acne, extra hair growth, weight change, fatigue) and see them in Patterns; include PCOS-specific content and GP questions.
  - **No period / symptom journal:** for people on hormonal contraception, after surgery or in menopause. Hide period predictions and fertile windows; keep logging for flow, symptoms, mood, medication, temperature, sleep and notes. Change Today to a journal home.
  - **Pregnancy ended / postpartum:** add a simple event for "pregnancy ended" (miscarriage, termination, birth) that closes the pregnancy and avoids impossible late counts. A full postpartum mode can come later, but the data model must not trap users in "440 days late".
  - **Perimenopause depth:** already has signs, but add bleeding-pattern tracking (flooding, clots, spotting between periods), HRT or hormonal medication, and clinician-visit prompts. Avoid fertility nudges unless the user chooses them.
  - **Teen / first periods:** a simple mode exists; add first-period content and lighter wording. Do not build parental surveillance.
- **Why.** Section 5 shows the exact failures: a Clue user told her period was 440 days late after birth; Fitbit rejecting a second log in perimenopause; Oura ignoring a logged cycle; Flo still sending late alerts to a pill user. Garmin's cycle types and Clue/Apple's life-stage modes show the market direction. Willow has five modes now, but the exclusion of irregular, no-period and postpartum users is still a hole for a health app that wants to be inclusive. The research on app design for "typical" users and the 2025 audit finding no built-in perimenopause support in 50 free apps remain relevant.
- **Offline fit.** Complete.
- **Done when.** An irregular user is never shown a confident ovulation date; a pill user can use a no-period journal and sees no countdown; ending a pregnancy stops pregnancy/late prompts; perimenopause users can log bleeding patterns and medication; every mode uses the same logs and switching loses nothing.

### 7. Put safety guardrails and clinical review into Learn and the guide (P1, Medium plus content)

- **What.**
  - Add a named clinical reviewer, review date and version to every article. State whether the article was reviewed by a clinician or only checked against public sources; today it is the latter. Do not call it "clinician-reviewed" until it is true.
  - Add a red-flag interrupt before or inside each flow: for example, soaking a pad or tampon every 1–2 hours with dizziness or fainting; severe sudden one-sided pelvic pain with a missed period (possible ectopic pregnancy); fever with pelvic pain; heavy bleeding after menopause; positive pregnancy test with severe pain or heavy bleeding. Say "seek urgent care" and offer no home treatment plan.
  - Change the positive-pregnancy-test outcome from the red "urgent" style to a calm "book antenatal care" card, unless red-flag symptoms are also present. Only red flags should look like emergencies.
  - Add articles/flows for emergency contraception, ectopic pregnancy, miscarriage and pregnancy loss, first periods/teens, mental health with cycles, and postpartum warning signs. Add "what to tell your GP" checklists that link to the user's own clinician summary.
  - Include crisis or safeguarding signposts where the content mentions self-harm or abuse. Keep every claim tied to a public health source.
- **Why.** The current library has good sources (NHS, WHO, ACOG, NICE) and avoids AI. That is a strong foundation. But health content without a reviewer/date and without consistent urgent-care routing is risky when it looks like personalised guidance. The 2026 JMIR review of commercial symptom checkers found variable quality and weak safety; Clue and Google now route high-risk questions away from generic answers. Willow's fixed flows are safer than an LLM if the red flags are complete. Today only one outcome sets `urgent`, which is not enough.
- **Offline fit.** Complete. Content is bundled; red-flag rules are local. Use a clinical reviewer under a clear contract; no server.
- **Done when.** Every article shows reviewer and date. A test suite covers red-flag answers for each flow. A positive pregnancy test without warning signs is not shown as an emergency. All urgent paths tell the user to seek urgent care. At least the listed gaps (emergency contraception, ectopic, loss, teen, mental health) have a page or flow.

### 8. Chart temperature and weight, and use them carefully (P2, Medium)

- **What.**
  - Add a **BBT chart** in Patterns for manually logged and Health Connect temperatures. Show gaps; do not connect missing days. Add a coverline or phase hint only when there are enough readings; label it retrospective and "not a contraceptive".
  - Add a **weight chart** and include BBT/weight charts and a medication/contraception list in the clinician PDF. Keep the one-page option and add a two-to-three-page option with charts.
  - If temperature is used in insight text, say "your temperature was higher after the estimated ovulation" rather than claiming it confirms ovulation. Never use temperature to label a day safe.
- **Why.** Temperature is the main accuracy edge that Natural Cycles, Oura, Apple, Samsung and Garmin sell. Garmin users specifically complain that temperature is not charted usefully. Fertility Friend wins TTC users with BBT charts. Willow already reads and writes BBT through Health Connect, but the data is nearly invisible, which wastes that integration. A clear chart is a realistic offline win without a sensor or a regulated claim.
- **Offline fit.** Complete. Uses manual entries and Health Connect only.
- **Done when.** A BBT chart shows real dates and gaps, and a weight chart shows logged weights. A cycle with too few temperatures shows no ovulation hint. Every temperature insight says "not a contraceptive". The clinic PDF can include both charts.

### 9. Finish accessibility and localisation (P2, Medium to Large)

- **What.**
  - Move all user-facing strings to resources, including the roughly 110 hard-coded `Text("…")` calls in UI files. Make date, number and unit formats locale-aware.
  - Audit every screen for 200% font scaling, screen-reader labels for charts and the cycle ring, colour-blind-safe charts, reduced motion and 48dp targets. README admits older screens are not audited.
  - Ship one additional language after user research, with human translation of health articles, not machine translation. Test RTL layout if adding a right-to-left language.
- **Why.** Accessibility is a basic quality bar and matters more for older and perimenopause users. Flo and Clue localise widely; Willow does not. Inclusive wording is already a differentiator, but if the UI is English-only and clips at large font sizes, the inclusion promise is partial. This is also a prerequisite for growth beyond the current small user base.
- **Offline fit.** Complete.
- **Done when.** Every user-visible string is in resources; all screens pass a 200% font check; charts have text alternatives; one new language ships with reviewed health content; TalkBack can complete log, prediction and restore flows.

### What not to build

| Tempting feature | Why not now |
|---|---|
| Cloud account and sync | Breaks the core promise, adds breach and migration risk. Use user-chosen encrypted backup instead. |
| Ads, sponsorships or affiliate offers | Directly conflicts with the trust position and the privacy evidence. |
| Real AI chat or LLM symptom checker | Needs a server or large model, adds safety risk and cost, and invites the same complaints Flo's assistant gets. Keep fixed, cited guidance. |
| Live community or partner sync | Needs accounts, moderation and identity. Offer an export or a read-only partner summary instead. |
| Hormone strip scanning or paid tests | Hardware/validation business, not an offline app feature. |
| Telehealth or clinician messaging | Identity, licensing and server work. A clinic PDF is enough for now. |
| Chasing Period Calendar or Maya on ads and free volume | Their scale comes from ad-funded simplicity. Willow should not trade privacy for installs. |

---

## 8. Bottom line

Willow now has enough features to compete with any top-10 app on the core experience. It has the cleanest privacy model of the feature-rich apps, the best free clinic export, a real offline library, and thoughtful details such as discreet notifications, encrypted backup, app lock and identity settings. The top-10 scan does not reveal a missing mystery feature. It reveals three practical failures that would stop a Flo or Clue user from staying: **they cannot bring their history, they cannot move a backup off a lost phone, and the app still uses some labels that sound more certain than its own method.** The guidance and update trust path need the same care as the privacy claims.

**Recommended order for the next build:**

1. Real import from Flo JSON, Clue JSON ZIP and Apple Health XML (Large). Fix the CSV copy now.
2. Remove "Chance of pregnancy" and "X days late"; suppress fertile estimates when cycles are too irregular (Medium).
3. Back up to a user-chosen folder; restore from file; make phone-loss risk clear (Medium).
4. Private release signing, APK hash/signature check, automatic update check off switch (Small–Medium).
5. Sex/discharge/OPK access outside TTC, contraception method, cramps severity, custom tags (Medium).
6. Irregular/PCOS, no-period, postpartum/loss and deeper perimenopause modes (Large).
7. Named clinical review, red-flag routing and missing urgent topics (Medium plus content).
8. BBT and weight charts, and a charted clinician report (Medium).
9. Accessibility and one more language (Medium–Large).

If only three can start now: **real import, prediction safety wording, and off-phone encrypted backup**. The update hardening is small and should ship with them, because every other promise rests on it.

---

## 9. Evidence notes and limits

- **Willow source:** [public repo](https://github.com/dirtymangotini-byte/willow-period-tracker), commit `b4f655b`, 23 Dec 2026. Files read include `README.md`, `AndroidManifest.xml`, `app/build.gradle.kts`, `CyclePredictor.kt`, `TrackerImport.kt`, `ImportScreen.kt`, `HealthLibrary.kt`, `GuideFlows.kt`, `EncryptedBackup.kt`, `UpdateManager.kt`, `UpdateCheck.kt`, `TodayScreen.kt`, `ClinicSummary.kt`, `Insights.kt`, `PatternsScreen.kt`, `Identity.kt`, `MainViewModel.kt`, `SettingsTail.kt` and `.github/workflows/android.yml`. I did not run the APK or tests.
- **Export formats:** [Flo data copy help](https://help.flo.health/hc/en-us/articles/360054973811-How-do-I-get-a-copy-of-my-data) (TXT/JSON); [Clue data copy help](https://support.helloclue.com/hc/en-us/articles/17320910724125-How-do-I-get-a-copy-of-my-Clue-data) (JSON ZIP) and [Clue import help](https://support.helloclue.com/hc/en-us/articles/21540631889181-Can-I-import-my-data-to-the-Clue-app) (no import); [Apple cycle history export](https://support.apple.com/en-us/120356) (PDF) and Apple Health's all-data XML export.
- **Market changes:** [Google–Flo partnership, 12 Oct 2026](https://blog.google/products-and-platforms/products/google-health/commitment-womens-health-flo-health-partnership/); [Google Health replaces Fitbit](https://support.google.com/googlehealth/answer/17068213?hl=en); [Clue AI approach, 29 Oct 2026](https://helloclue.com/articles/about-clue/how-clue-is-approaching-ai-technology); [Samsung cycle tracking help](https://www.samsung.com/us/support/answer/ANS10004563).
- **Privacy and enforcement:** [Mozilla 2026 period-tracker summary](https://www.mozillafoundation.org/en/nothing-personal/period-ovulation-trackers/) (Euki 10, Clue 8, Flo 7, Period Calendar 6, Spot On 5, Stardust 2); [Mozilla Period Calendar review](https://www.mozillafoundation.org/en/nothing-personal/period-calendar-privacy-review/); [Privacy International Period Calendar](https://privacyinternational.org/long-read/5562/period-tracker-simple-design-research-findings) and [Maya](https://privacyinternational.org/long-read/5564/maya-research-findings) findings (May 2025); [Flo/Google settlement](https://www.reuters.com/sustainability/boards-policy-regulation/google-flo-health-pay-56-million-period-tracking-app-privacy-case-2025-09-25); [Flo 2021 FTC order](https://www.ftc.gov/news-events/news/press-releases/2021/06/ftc-finalizes-order-flo-health-fertility-tracking-app-shared-sensitive-health-data-facebook-google); [Premom 2023 FTC](https://www.ftc.gov/news-events/news/press-releases/2023/05/ovulation-tracking-app-premom-will-be-barred-sharing-health-data-advertising-under-proposed-ftc).
- **Scale and ratings:** store listings linked in section 4; [Statista download ranking](https://www.statista.com/statistics/1307702/top-period-tracker-apps-worldwide-by-downloads); [Google–Flo partnership](https://blog.google/products-and-platforms/products/google-health/commitment-womens-health-flo-health-partnership/) for Flo's 80M+ monthly users; [AppBrain Period Calendar](https://www.appbrain.com/app/period-calendar-period-tracker/com.popularapp.periodcalendar); Oura's S-1 via SEC; Samsung and Garmin figures as cited in section 4.1.
- **Other sources used in Edition 1** for prediction accuracy, inclusion and previous market context remain linked there: [JMIR 2024 prediction survey](https://www.jmir.org/2024/1/e53146), [RBMO 2024](https://www.rbmojournal.com/article/S1472-6483(23)00698-3/fulltext), [medRxiv 2026 fertile-window analysis](https://www.medrxiv.org/content/10.64898/2026.02.12.26346180v1.full), [BMC Women's Health 2025 app audit](https://link.springer.com/article/10.1186/s12905-025-03812-1), [Massey 2025](https://www.massey.ac.nz/about/news/do-hugely-popular-menstruation-tracking-apps-help-their-users).

**Read with care:** ranking "top ten" by scale is approximate; many companies do not publish monthly users. Store ratings are whole-app and can be high even when privacy testing is poor. Reddit and store complaints show salience, not prevalence. Dates and quotes from store reviews and forums are as shown by the sources; some review stars are not exposed. Nothing here is medical advice.

