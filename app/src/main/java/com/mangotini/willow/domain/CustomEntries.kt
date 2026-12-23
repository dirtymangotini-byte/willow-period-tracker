package com.mangotini.willow.domain

/** The two kinds of user-defined log entries. Stored in their own table so imports can map to them. */
enum class CustomKind {
    SYMPTOM,
    MOOD;

    companion object {
        fun fromName(name: String?): CustomKind = entries.firstOrNull { it.name == name } ?: SYMPTOM
    }
}

/**
 * A user-defined symptom or mood. [name] is stored as written by the user and is also the value
 * saved in the day log. [colorHex] and [icon] are only presentation.
 */
data class CustomEntry(
    val id: Long = 0,
    val kind: CustomKind,
    val name: String,
    val colorHex: String = DEFAULT_COLOR,
    val icon: String = DEFAULT_ICON,
    val position: Int = 0,
    val hidden: Boolean = false
) {
    companion object {
        const val MAX_NAME_LENGTH = 30
        const val DEFAULT_COLOR = "#D94A78"
        const val DEFAULT_ICON = "✨"

        /** Palette for custom entries. All are dark enough to read on the cream and white cards. */
        val colors = listOf(
            "#D94A78", "#B97A12", "#2F7D6B", "#6C4BA6",
            "#3B6FB6", "#A83258", "#4B7A3A", "#7A4E00"
        )

        /** Small set of icons/emoji to pick from. */
        val icons = listOf(
            "✨", "🌸", "💧", "🔥", "🌙", "☀️", "😣", "🤕",
            "😴", "🍫", "💛", "😢", "😠", "🌊", "🍃", "⭐"
        )

        /** Trims and shortens a typed name. Empty when nothing usable was typed. */
        fun cleanName(name: String): String =
            name.trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH)
    }
}
