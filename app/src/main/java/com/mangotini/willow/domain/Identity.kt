package com.mangotini.willow.domain

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings

/** How Willow refers to the user in sentences that need a pronoun. */
enum class Pronouns(private val labelRes: Int, private val sampleRes: Int) {
    NEUTRAL(R.string.identity_pronouns_neutral_label, R.string.identity_pronouns_neutral_sample),
    SHE_HER(R.string.identity_pronouns_she_label, R.string.identity_pronouns_she_sample),
    HE_HIM(R.string.identity_pronouns_he_label, R.string.identity_pronouns_he_sample),
    THEY_THEM(R.string.identity_pronouns_they_label, R.string.identity_pronouns_they_sample);

    val label: String get() = AppStrings.get(labelRes)
    val sample: String get() = AppStrings.get(sampleRes)

    companion object {
        fun fromName(name: String?): Pronouns = entries.firstOrNull { it.name == name } ?: NEUTRAL
    }
}

/** Who is tracking, so wording on Today and in Learn can fit without assumptions. */
enum class TrackingFor(
    private val labelRes: Int,
    private val descriptionRes: Int,
    private val todayNoteRes: Int
) {
    MYSELF(
        R.string.identity_tracking_myself_label,
        R.string.identity_tracking_myself_desc,
        0
    ),
    PARTNER(
        R.string.identity_tracking_partner_label,
        R.string.identity_tracking_partner_desc,
        R.string.identity_tracking_partner_note
    ),
    AFTER_HORMONES(
        R.string.identity_tracking_hormones_label,
        R.string.identity_tracking_hormones_desc,
        R.string.identity_tracking_hormones_note
    ),
    AFTER_SURGERY_OR_MENOPAUSE(
        R.string.identity_tracking_surgery_label,
        R.string.identity_tracking_surgery_desc,
        R.string.identity_tracking_surgery_note
    );

    val label: String get() = AppStrings.get(labelRes)
    val description: String get() = AppStrings.get(descriptionRes)
    val todayNote: String get() = if (todayNoteRes == 0) "" else AppStrings.get(todayNoteRes)

    companion object {
        fun fromName(name: String?): TrackingFor = entries.firstOrNull { it.name == name } ?: MYSELF
    }
}

/**
 * Small, sober helpers for inclusive wording. Nothing here guesses the user's gender: the
 * default copy is written in the second person ("you"), and the helpers below only change
 * sentences that need a pronoun or that use a gendered word.
 */
object Identity {

    /** Rewrites gendered pronouns and nouns in [text] to match [pronouns]. */
    fun rewrite(text: String, pronouns: Pronouns, hideGendered: Boolean = false): String {
        if (text.isBlank()) return text
        var out = text
        if (pronouns != Pronouns.NEUTRAL) {
            out = replaceWord(out, "she", pronouns.subject)
            out = replaceWord(out, "he", pronouns.subject)
            // "her" is possessive before a word ("her period") and an object otherwise ("saw her").
            out = replaceWordBeforeNoun(out, "her", pronouns.possessive)
            out = replaceWord(out, "her", pronouns.objectWord)
            out = replaceWord(out, "him", pronouns.objectWord)
            out = replaceWord(out, "hers", pronouns.possessivePronoun)
            out = replaceWord(out, "his", pronouns.possessive)
            out = replaceWord(out, "herself", pronouns.reflexive)
            out = replaceWord(out, "himself", pronouns.reflexive)
        }
        if (hideGendered || pronouns != Pronouns.NEUTRAL) {
            out = replaceWord(out, "woman", "person")
            out = replaceWord(out, "women", "people")
            out = replaceWord(out, "female", "person")
        }
        return out
    }

    /** True when the text has a gendered word Willow tries to avoid when asked. */
    fun containsGenderedWord(text: String): Boolean =
        Regex("\\b(woman|women|female|she|her|hers|herself|he|him|his|himself)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(text)

    private val Pronouns.subject: String
        get() = when (this) {
            Pronouns.NEUTRAL -> "you"
            Pronouns.SHE_HER -> "she"
            Pronouns.HE_HIM -> "he"
            Pronouns.THEY_THEM -> "they"
        }

    private val Pronouns.objectWord: String
        get() = when (this) {
            Pronouns.NEUTRAL -> "you"
            Pronouns.SHE_HER -> "her"
            Pronouns.HE_HIM -> "him"
            Pronouns.THEY_THEM -> "them"
        }

    private val Pronouns.possessive: String
        get() = when (this) {
            Pronouns.NEUTRAL -> "your"
            Pronouns.SHE_HER -> "her"
            Pronouns.HE_HIM -> "his"
            Pronouns.THEY_THEM -> "their"
        }

    private val Pronouns.possessivePronoun: String
        get() = when (this) {
            Pronouns.NEUTRAL -> "yours"
            Pronouns.SHE_HER -> "hers"
            Pronouns.HE_HIM -> "his"
            Pronouns.THEY_THEM -> "theirs"
        }

    private val Pronouns.reflexive: String
        get() = when (this) {
            Pronouns.NEUTRAL -> "yourself"
            Pronouns.SHE_HER -> "herself"
            Pronouns.HE_HIM -> "himself"
            Pronouns.THEY_THEM -> "themself"
        }

    /** Words that are never a noun after "her", so "saw her yesterday" is an object, not a possessive. */
    private val NOT_A_NOUN_FOLLOWER = setOf(
        "yesterday", "today", "tomorrow", "now", "then", "there", "here", "back", "home", "again",
        "too", "alone", "out", "in", "on", "at", "to", "for", "with", "from", "by", "about",
        "and", "or", "but", "so", "not", "when", "if", "is", "was", "are", "were", "has", "had",
        "have", "will", "can", "could", "would", "should", "did", "does", "do", "down", "up", "off",
        "over", "very", "already", "just", "still", "first", "later", "early"
    )

    /** Replaces whole words that are followed by a noun, for example "her" in "her period". */
    private fun replaceWordBeforeNoun(text: String, word: String, replacement: String): String {
        val regex = Regex("\\b${Regex.escape(word)}\\b(?=\\s+(\\w+)(?:\\W|$))", RegexOption.IGNORE_CASE)
        return regex.replace(text) { match ->
            val next = match.groupValues[1].lowercase()
            if (next in NOT_A_NOUN_FOLLOWER) {
                match.value
            } else {
                val found = match.value
                if (found.first().isUpperCase()) replacement.replaceFirstChar { it.uppercaseChar() } else replacement
            }
        }
    }

    /** Replaces whole words only, keeping the first letter's case. */
    private fun replaceWord(text: String, word: String, replacement: String): String {
        val regex = Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE)
        return regex.replace(text) { match ->
            val found = match.value
            if (found.first().isUpperCase()) replacement.replaceFirstChar { it.uppercaseChar() } else replacement
        }
    }
}
