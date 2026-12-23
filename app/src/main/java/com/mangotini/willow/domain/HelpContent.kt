package com.mangotini.willow.domain

/** One question and answer on the offline Help screen. */
data class HelpEntry(
    val id: String,
    val question: String,
    val answer: String,
    val keywords: String = ""
)

/** Offline help text and the plain statement of what Willow stores. No network is used. */
object HelpContent {

    const val START_FRESH_WORD = "ERASE"

    const val STORAGE_STATEMENT: String =
        "Willow stores everything in this app on this phone: your daily logs, cycle settings, " +
            "reminders, app-lock PIN hash, backup settings and a short error log. Nothing is " +
            "uploaded, sold or shared. There is no Willow account and no Willow server. The only " +
            "feature that uses the internet is the update check, and only when you open the app " +
            "or tap Check for updates. Learn, the guide, modes, patterns, reminders and Health " +
            "Connect all work offline."

    val entries: List<HelpEntry> = listOf(
        HelpEntry(
            id = "predictions",
            question = "How do predictions work?",
            answer = "Willow looks at the first day of each period you log and the time between them. " +
                "With 2 or more complete cycles it averages your last 6 cycles. Without enough history it " +
                "uses the cycle length in Settings. Every estimate has a range and a reason. Predictions are " +
                "estimates, not medical advice, and Willow is not contraception.",
            keywords = "predict estimate average cycle period late range confidence"
        ),
        HelpEntry(
            id = "import",
            question = "How do I import from another tracker?",
            answer = "Go to Settings, Your data, then Import. Paste a CSV exported from Flo, Clue, Apple Health, " +
                "Google Health History or any CSV with a date and a flow column. Willow guesses the columns, you " +
                "check them, see a preview, then confirm. Days you already logged keep their details. Everything is " +
                "read on the phone.",
            keywords = "import csv flo clue apple health google history paste move transfer"
        ),
        HelpEntry(
            id = "backup",
            question = "How do I back up and restore?",
            answer = "Settings, Your data, Save backup creates a plain JSON file through the share sheet. Restore from " +
                "backup opens a plain or encrypted file and asks before it replaces anything. For automatic backups, " +
                "turn on Encrypted local backup in Settings: it writes an encrypted file on this phone every 1, 3, 7 " +
                "or 30 days. Keep your passphrase safe: Willow cannot recover it.",
            keywords = "backup restore export json encrypted passphrase save file move phone"
        ),
        HelpEntry(
            id = "health-connect",
            question = "What does Health Connect share?",
            answer = "Health Connect is off by default. When you turn it on and allow it, Willow reads and writes: " +
                "period flow and period days, spotting, discharge, ovulation tests, sex, basal body temperature " +
                "(both temperature readings), weight, water, sleep and exercise sessions. Symptoms, moods and notes " +
                "stay in Willow. Health Connect lives on this phone, so nothing goes to the internet.",
            keywords = "health connect sync permission share temperature weight sleep exercise"
        ),
        HelpEntry(
            id = "modes",
            question = "How do I switch modes?",
            answer = "Go to Settings, Your cycle and goal, then pick your goal: Track my cycle, Trying to conceive, " +
                "Contraception reminder only, Pregnancy, or Perimenopause and menopause. Today and the log change to " +
                "fit the mode. All modes use the same logs, so switching never loses or hides your data.",
            keywords = "mode goal switch pregnancy trying conceive contraception perimenopause menopause hormones"
        ),
        HelpEntry(
            id = "stored",
            question = "What is stored, and where?",
            answer = STORAGE_STATEMENT,
            keywords = "stored data privacy where local phone account cloud server internet"
        ),
        HelpEntry(
            id = "reminders",
            question = "How do reminders work?",
            answer = "Reminders are off by default. In Settings you can turn on: period expected, a daily log nudge, " +
                "a pill or contraception reminder, an appointment reminder and a backup reminder. Each has its own " +
                "time, days of the week and quiet hours. A nudge is skipped when you already logged that day. " +
                "Notifications are discreet by default: no cycle details on the lock screen. Use "Silence all" to " +
                "stop every reminder in one tap.",
            keywords = "reminder notification pill alarm quiet hours discreet lock screen silence time"
        ),
        HelpEntry(
            id = "identity",
            question = "How do I change how Willow refers to me?",
            answer = "Go to Settings, Identity and wording. You can pick she/her, he/him, they/them or a plain "you" " +
                "style, hide gendered words, and say who is tracking (your own cycle, a partner, after hormones, or " +
                "after surgery or menopause). The choice changes wording on Today, in Learn, in the clinic summary " +
                "and in notifications.",
            keywords = "pronouns gender identity wording inclusive she he they partner hormones surgery menopause"
        ),
        HelpEntry(
            id = "clinic",
            question = "How do I make a summary for my GP?",
            answer = "Open Cycles, Patterns, then Clinician summary. Pick a date range, choose whether to include " +
                "your notes, then share it as text or as a one-page PDF. The file is made on the phone and only " +
                "leaves it when you share it.",
            keywords = "clinic gp doctor appointment pdf summary report share timeline"
        ),
        HelpEntry(
            id = "simple",
            question = "What is simple mode?",
            answer = "Simple mode makes text bigger, shows fewer cards on Today, and keeps the quick log to flow only. " +
                "Extra screens sit behind one "More" button. Turn it on or off in Settings. Your data is the same " +
                "in both modes.",
            keywords = "simple mode bigger text accessibility easier large font fewer cards"
        ),
        HelpEntry(
            id = "diagnostics",
            question = "What does Diagnostics show?",
            answer = "Diagnostics shows the app version, Android version, database version and row counts, whether " +
                "Health Connect is granted, the reminder state, and a short recent error log kept on this phone " +
                "only. You can share the text with a developer. It contains no cycle details. You can also use " +
                "Start fresh there to erase all local data after typing a confirmation.",
            keywords = "diagnostics error log bug report version database rows start fresh erase wipe"
        ),
        HelpEntry(
            id = "start-fresh",
            question = "How do I start fresh?",
            answer = "Settings, then Start fresh (also in Diagnostics). Willow asks you to type the word " +
                "${START_FRESH_WORD} first. It then deletes every log, cycle record and setting on this phone, " +
                "including reminders and the backup passphrase. This cannot be undone. Make a backup first if you " +
                "may want the data again.",
            keywords = "start fresh erase delete wipe reset all data clean"
        ),
        HelpEntry(
            id = "not-medical",
            question = "Is Willow medical advice?",
            answer = "No. Willow is a personal tracker. Learn articles and the guide contain general information, " +
                "not medical advice. Predictions are estimates. For heavy bleeding, severe pain, bleeding between " +
                "periods or missed periods, talk to a GP or clinic.",
            keywords = "medical advice doctor gp diagnosis emergency urgent help pcos endometriosis"
        )
    )

    /** Case-insensitive search over question, answer and keywords. Blank query returns every entry. */
    fun search(query: String): List<HelpEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return entries
        val words = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return entries.filter { entry ->
            val haystack = (entry.question + " " + entry.answer + " " + entry.keywords).lowercase()
            words.all { it in haystack }
        }
    }
}
