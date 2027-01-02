package com.mangotini.willow.domain

/** One released version and its plain-English list of changes. */
data class ChangelogRelease(
    val version: String,
    val changes: List<String>
)

/**
 * The single bundled source for what changed in each Willow version.
 *
 * The in-app "What's new" screen reads [releases] directly, and the repository CHANGELOG.md is
 * generated from the same list by [markdown]. A unit test fails when the two drift apart.
 */
object Changelog {

    /** Newest version first. The first entry must match the app's versionName. */
    val releases: List<ChangelogRelease> = listOf(
        ChangelogRelease(
            version = "2.7.0",
            changes = listOf(
                "Encrypted partner share card: generate a card on the phone with cycle summary and fertility for today; symptoms, intimacy and notes only when you tick them on. Optional passphrase (AES-256-GCM, PBKDF2 600,000 iterations). Turn it off any time. No server, upload, account or telemetry.",
                "BBT chart in the TTC view: readings, the mean of the 4 to 6 before the shift, the 0.2 C threshold and the detected shift, on the same chart style. Sparse readings show no line and a plain note. No numeric chance."
            )
        ),
        ChangelogRelease(
            version = "2.6.0",
            changes = listOf(
                "APK size: split per ABI (arm64-v8a and armeabi-v7a), R8 with full resource shrinking, debug symbols stripped, and unused resources removed. Release APK is about half the previous size.",
                "Accessibility: a reduced motion setting stops animation, TalkBack labels on every calendar day and on the cycle ring, a 200% font scale pass with clipping fixed, and a full Arabic RTL pass.",
                "Docs: architecture, feature parity against Opencycle, roadmap and honest limits added under docs/.",
                "F-Droid: submitted with the fastlane metadata already in the repo; free only, no paid service."
            )
        ),
        ChangelogRelease(
            version = "2.5.0",
            changes = listOf(
                "The doctor report has date presets (last 3, 6 or 12 months, this year, custom) and opt-in section toggles for mood, sexual and intimacy, tests, plans, symptoms and cycles. The preview names what is left out and choices are not stored.",
                "Learn adds full-text search over every article with highlighted matches and matched counts, plus bookmarks: save an article, see saved ones in one list, and remove them. Search and bookmarks work in all 12 languages.",
                "The log adds an optional quick care check for very heavy bleeding with red flags, possible pregnancy with bleeding or pain and red flags, and thoughts of self-harm. Each routes to a care level with a named source, in a calm banner that never blocks logging. No match does not mean safe.",
                "Reminders add pill taken, pack change and weekly check-in kinds, quick presets, snooze actions from 5 minutes to 24 hours, and done and missed records per reminder. Lock-screen text never names a health term.",
                "Health Connect keeps per-field provenance (source, sample IDs and imported time) and shows it on the log. A manual edit drops provenance. A revoked permission is handled cleanly. You can delete imported Health Connect records only, without touching Willow data.",
                "New tests cover every date preset, each export toggle, each urgent match, reminder presets and snooze limits, lock-screen wording, Learn search and bookmarks, and each provenance rule."
            )
        ),
        ChangelogRelease(
            version = "2.4.0",
            changes = listOf(
                "Perimenopause mode adds a 28-day tracking-burden snapshot across five symptom domains (hot flushes, sleep, mood, cycle and body), a six-window trend, plain observations with no stage or prediction, and a relief notebook.",
                "Pregnancy dating now offers a method picker: clinician EDD (borrowed), last period plus 280 days, conception plus 266, IVF day-3 plus 263 and IVF day-5 plus 261 (all provisional). Each week has one original line in 12 languages and its own week guide.",
                "Leaving pregnancy mode is loss-safe: it keeps every date, asks no questions and plainly switches the mode. Contraception and medication plans record start, stop, days on and off, renewal interval and dose outcomes (taken, late, missed, next-day).",
                "A dated plan can be shown for any past day, and plans appear in the clinic summary and PDF report with dose counts. Onboarding adds an age gate, regularity, contraception method, conditions with prefer not to say, and baseline symptoms that feed the cycle context.",
                "Today adds three quick actions (How I feel, Period, Intimacy) beside the single main Log today button. Two people can share one phone and switch between their logs, and a short transfer code merges logs both ways with the original author kept.",
                "New rules and date calculations are covered by unit tests: perimenopause observations and burden, all five pregnancy dating offsets, plan schedules and renewal, onboarding context mapping, and transfer merge and code round trips."
            )
        ),
        ChangelogRelease(
            version = "2.3.0",
            changes = listOf(
                "The log now holds 32 symptoms (each with optional severity and an optional limited-my-routine flag), 14 moods, 9 discharge states in every mode, 12 intimacy events including drive levels, and period clots.",
                "New log groups: Digestion, Movement, Lifestyle, Sleep quality, Contraception and Care. Common items stay one tap from Today; everything else lives behind short grouped sections within two taps.",
                "Each logged day is now a complete or partial check-in. A filled dot marks complete days and a hollow ring marks partial days on the calendar and in the day detail.",
                "Only complete check-ins count in pattern analysis. Partial days are logged and shown, but are never treated as symptom-free and never enter the numbers.",
                "Patterns adds phase association (3+ occurrences across 2+ cycles, 35% or more above baseline rate, with rate and baseline shown), cycle-day clusters (IQR 4 days or less across 3+ cycles) and co-occurrence pairs.",
                "Every finding now shows an early, developing or established confidence label and a plain Why this appeared line, plus a symptoms-by-phase table with denominators. The missing-days caution line stays."
            )
        ),
        ChangelogRelease(
            version = "2.2.0",
            changes = listOf(
                "Trying to conceive now shows a TTC overview with today's fertility band, the test-plan date, temperature shift and OPK evidence lines, sex days in the estimated fertile window, and prenatal-vitamin days from the last 14 days.",
                "A sustained basal body temperature shift (3 consecutive readings at least 0.2 C above the mean of the 4 to 6 before, from 7 readings) can anchor the next period in TTC mode when the median luteal length is 9 to 18 days. Cycle-mode forecasts do not change.",
                "Positive OPK tests are shown as suggestive only and never confirm ovulation, and temperature shifts never claim to confirm it either. The calendar marks the test plan: the expected period date, or estimated ovulation plus 14, never an earlier date.",
                "Ovulation is now shown as a window 10 to 16 days before the next-period window, and the fertile range runs from 5 days before the earliest ovulation to the latest. Wording still says this is not contraception.",
                "The Low, Medium and High chance of pregnancy labels are gone. Today shows a qualitative band instead: higher-fertility estimate, possible, or outside window, with no numeric chance anywhere.",
                "New seeded fuzz test runs 600 generated histories through the predictor and fails on any broken rule: range contains the estimate, half-width 2 to 14 days, refusal rule, no forecast on stale history, no cycle day above 91."
            )
        ),
        ChangelogRelease(
            version = "2.1.0",
            changes = listOf(
                "The next-period forecast now uses the median of up to six cycles, and the range comes from how spread out those cycles are (1.4826 x MAD and the 80th-percentile residual, plus 2 days, between 2 and 14 days each side). Range-first wording stays the same.",
                "After 90 days without a logged period start, Willow withholds the cycle day and every forecast and asks for a new period date. The cycle day no longer counts on to 300 days. A forecast now expires 21 days after the latest possible period start instead of staying late forever.",
                "New Cycle context setting: irregular cycles, PCOS or perimenopause widens the range by 4, 5 or 6 days, capped at 14 days each side, and says why in the prediction reason. The forecast is still refused when cycles vary by more than 9 days.",
                "Encrypted backups now use PBKDF2-HMAC-SHA256 with 600,000 iterations. The backup screen says so. Older backups still open with the iteration count saved in the file.",
                "New plain caution lines: A late estimate is not a diagnosis, shown where the late state appears, and Missing days are never treated as symptom-free, shown on Patterns and in the Clinic PDF."
            )
        ),
        ChangelogRelease(
            version = "2.0.2",
            changes = listOf(
                "When you log a new period, Willow now recalculates the cycle from that period. A predicted period day no longer stays on or before the day the new period started, and the next predicted period and fertile days move to match the new cycle."
            )
        ),
        ChangelogRelease(
            version = "2.0.1",
            changes = listOf(
                "The calendar now scrolls as one continuous list of months from the past through today to future months. The Pregnant dates, This month and Coming up cards moved into a Coming up panel that opens from a new button beside Today. The button has a 48dp touch target and a clear label for screen readers.",
                "When you log the first day of a period, Willow now marks the following days of an average period as recorded period days, including days after today. You can still edit or remove any of those future days, and Undo removes the whole auto-filled run."
            )
        ),
        ChangelogRelease(
            version = "2.0.0",
            changes = listOf(
                "Added the GPL-3.0 licence at the repo root, a licence line and badge in the README, and a licence line in About. The repo had no licence before, so Willow was not legally open source until now.",
                "Import now reads real export files. Pick a Flo JSON file or a Clue ZIP file; Willow opens the ZIP on the phone, including the Clue password. Paste-and-map CSV stays as a fallback. The import screen says which files work and what to do when a file is not recognised.",
                "F-Droid preparation: fastlane listing with title, descriptions, changelog and screenshots, a signed release build, and no proprietary or tracking dependencies. INTERNET is still used only for the updater.",
                "Everything stays local and private: no server, no accounts, no analytics, no ads, no cloud. No dark theme."
            )
        ),
        ChangelogRelease(
            version = "1.9.0",
            changes = listOf(
                "One clinician summary: it stays in Data and backup under Share and export as Clinic PDF. The Patterns link and the simple-mode More button that led to a second summary are gone, and Help points to the one place.",
                "Save encrypted backup to a file you choose, such as a cloud drive or memory card, locked with a passphrase you set. Restore asks for that passphrase. The screen says plainly what is encrypted and that a lost passphrase cannot be recovered. Automatic backup on the phone still works.",
                "The in-app updater checks the downloaded APK signature against the installed app before it offers Install update. A different signing key is refused with a clear message and the installer is not opened."
            )
        ),
        ChangelogRelease(
            version = "1.8.0",
            changes = listOf(
                "Pill pack: set a start date and pack size, mark Took it or Skipped once a day, and see an honest pack summary and streak.",
                "Contraception renewals: add an implant, IUD or coil, injection, patch or ring with the date it needs renewing, and get a reminder 7 days before. Willow never guesses how long a method lasts.",
                "Hygiene reminders for a cup, pad, tampon or disc with your own interval. Tampon reminders always show the toxic shock safety line and a source link.",
                "A sex note you can add to the detailed log beside Protected, Unprotected and Solo.",
                "A home screen calendar widget with recorded days and estimated period and fertile days. It shows no estimates when a forecast is refused, and no period or fertile words in discreet mode.",
                "Discreet notifications: switches for neutral wording and hiding content on the lock screen now apply to every notification."
            )
        ),
        ChangelogRelease(
            version = "1.7.0",
            changes = listOf(
                "One continuous calendar you can scroll through months, with sticky month headers, a Month/Year switch and a Today jump.",
                "Earlier months without a logged period show the estimated period, fertile window and ovulation days. Recorded days always win, and no estimates appear when the forecast is refused.",
                "Year view shows recorded and estimated day counts for each month and opens that month when tapped.",
                "New calendar text in all 12 languages."
            )
        ),
        ChangelogRelease(
            version = "1.6.0",
            changes = listOf(
                "The database on the phone is now encrypted, with a random key sealed by the Android keystore. Installs from 1.5.4 or earlier are converted in place and keep every row.",
                "Screenshot and app-switcher blocking switch, on by default.",
                "Predictions lead with a date range and label days as Recorded or Estimated. When there is not enough history, Willow says so plainly instead of showing a date.",
                "Custom symptoms and moods you can add, rename, reorder, hide or delete."
            )
        ),
        ChangelogRelease(
            version = "1.5.4",
            changes = listOf(
                "New cycle insight cards on Patterns and a clinician summary you can share as text or as a one-page PDF.",
                "A new Privacy and lock settings group with an optional app lock and a plain privacy page.",
                "Language, identity and accessibility settings, including a language picker for the app.",
                "Better contrast, larger touch targets and cleaner header spacing."
            )
        ),
        ChangelogRelease(
            version = "1.5.3",
            changes = listOf(
                "A calmer Today screen with one main log button and a shorter header.",
                "A Reminders card with one switch per reminder and quiet hours.",
                "The Charts tab with Your cycles inside it.",
                "A quick log with one-tap flow buttons and Undo.",
                "Settings organised into short groups."
            )
        ),
        ChangelogRelease(
            version = "1.5.2",
            changes = listOf(
                "Every month in the calendar now shows all logged history for its own dates, including months before the latest period.",
                "Past months show flow levels, spotting, symptoms, moods and other logs."
            )
        ),
        ChangelogRelease(
            version = "1.5.1",
            changes = listOf(
                "A cleaner Settings top level.",
                "The update check now compares the build number, so a newer build of the same version is offered too.",
                "Each version gets its own release and APK name, and android-latest keeps pointing at the newest APK."
            )
        )
    )

    fun markdown(): String = buildString {
        appendLine("# Changelog")
        appendLine()
        appendLine("Willow Period Tracker changes, newest first.")
        appendLine()
        for (release in releases) {
            appendLine("## ${release.version}")
            appendLine()
            for (change in release.changes) {
                appendLine("- $change")
            }
            appendLine()
        }
    }
}
