package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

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

    val STORAGE_STATEMENT: String
        get() = AppStrings.get(R.string.help_content_storage)

    private fun entry(
        id: String,
        questionRes: Int,
        answerRes: Int,
        keywordsRes: Int,
        vararg answerArgs: Any?
    ): HelpEntry = HelpEntry(
        id = id,
        question = AppStrings.get(questionRes),
        answer = AppStrings.get(answerRes, *answerArgs),
        keywords = AppStrings.get(keywordsRes)
    )

    val entries: List<HelpEntry>
        get() = listOf(
            entry(
                "predictions",
                R.string.help_predictions_question,
                R.string.help_predictions_answer,
                R.string.help_predictions_keywords
            ),
            entry(
                "import",
                R.string.help_import_question,
                R.string.help_import_answer_v2,
                R.string.help_import_keywords
            ),
            entry(
                "backup",
                R.string.help_backup_question,
                R.string.help_backup_answer,
                R.string.help_backup_keywords
            ),
            entry(
                "health-connect",
                R.string.help_health_connect_question,
                R.string.help_health_connect_answer,
                R.string.help_health_connect_keywords
            ),
            entry(
                "modes",
                R.string.help_modes_question,
                R.string.help_modes_answer,
                R.string.help_modes_keywords
            ),
            HelpEntry(
                id = "stored",
                question = AppStrings.get(R.string.help_stored_question),
                answer = STORAGE_STATEMENT,
                keywords = AppStrings.get(R.string.help_stored_keywords)
            ),
            entry(
                "reminders",
                R.string.help_reminders_question,
                R.string.help_reminders_answer,
                R.string.help_reminders_keywords
            ),
            entry(
                "identity",
                R.string.help_identity_question,
                R.string.help_identity_answer,
                R.string.help_identity_keywords
            ),
            entry(
                "clinic",
                R.string.help_clinic_question,
                R.string.help_clinic_answer,
                R.string.help_clinic_keywords
            ),
            entry(
                "simple",
                R.string.help_simple_question,
                R.string.help_simple_answer,
                R.string.help_simple_keywords
            ),
            entry(
                "diagnostics",
                R.string.help_diagnostics_question,
                R.string.help_diagnostics_answer,
                R.string.help_diagnostics_keywords
            ),
            entry(
                "start-fresh",
                R.string.help_start_fresh_question,
                R.string.help_start_fresh_answer,
                R.string.help_start_fresh_keywords,
                START_FRESH_WORD
            ),
            entry(
                "not-medical",
                R.string.help_not_medical_question,
                R.string.help_not_medical_answer,
                R.string.help_not_medical_keywords
            )
        )

    /** Case-insensitive search over question, answer and keywords. Blank query returns every entry. */
    fun search(query: String): List<HelpEntry> {
        val all = entries
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        val words = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return all.filter { entry ->
            val haystack = (entry.question + " " + entry.answer + " " + entry.keywords).lowercase()
            words.all { it in haystack }
        }
    }
}
