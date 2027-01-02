package com.mangotini.willow.notifications

import com.mangotini.willow.R
import com.mangotini.willow.domain.Identity
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.domain.Pronouns
import com.mangotini.willow.domain.TrackingFor
import com.mangotini.willow.text.AppStrings

/** What a reminder notification shows. [showOnLockScreen] is false for discreet styles. */
data class NotificationContent(
    val title: String,
    val text: String,
    val showOnLockScreen: Boolean,
    /** Optional button that opens a source link, used by the tampon safety line. */
    val linkUrl: String? = null,
    val linkLabel: String? = null,
    /** Text shown on the lock screen. Never names a health term. */
    val lockTitle: String = AppStrings.get(R.string.notif_lock_title),
    val lockText: String = AppStrings.get(R.string.notif_lock_text)
)

/**
 * Builds reminder text for each privacy choice. The default style puts no cycle details in
 * the notification shade or on the lock screen. Pure Kotlin, so it can be unit tested.
 * [pronouns], [trackingFor] and [hideGendered] only change the "show details" wording where
 * it matters; discreet styles stay the same for everyone.
 *
 * [neutral] and [hideOnLockScreen] are the discreet notification settings from 1.8.0 and
 * apply to every notification the app sends: neutral wording never shows period, fertile or
 * health words, and hiding content keeps every notification off the lock screen.
 */
object NotificationText {

    private fun hidden(): NotificationContent = NotificationContent(
        title = AppStrings.get(R.string.notif_title_willow),
        text = AppStrings.get(R.string.notif_hidden_text),
        showOnLockScreen = false
    )

    private fun generic(): NotificationContent = NotificationContent(
        title = AppStrings.get(R.string.notif_generic_title),
        text = AppStrings.get(R.string.notif_generic_text),
        showOnLockScreen = false
    )

    /** Applies the two discreet settings to any notification text. */
    private fun discreet(content: NotificationContent, neutral: Boolean, hideOnLockScreen: Boolean): NotificationContent =
        when {
            neutral -> generic()
            hideOnLockScreen -> content.copy(showOnLockScreen = false)
            else -> content
        }

    fun daily(
        style: NotificationStyle,
        logged: Boolean,
        pronouns: Pronouns = Pronouns.NEUTRAL,
        hideGendered: Boolean = false,
        neutral: Boolean = false,
        hideOnLockScreen: Boolean = false
    ): NotificationContent? {
        if (logged) return null
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_daily_title),
                text = Identity.rewrite(AppStrings.get(R.string.notif_daily_text), pronouns, hideGendered),
                showOnLockScreen = true
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    fun period(
        style: NotificationStyle,
        whenText: String,
        dateText: String,
        pronouns: Pronouns = Pronouns.NEUTRAL,
        hideGendered: Boolean = false,
        trackingFor: TrackingFor = TrackingFor.MYSELF,
        neutral: Boolean = false,
        hideOnLockScreen: Boolean = false
    ): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> {
                val title = if (trackingFor == TrackingFor.PARTNER) {
                    AppStrings.get(R.string.notif_period_partner_title, whenText)
                } else {
                    AppStrings.get(R.string.notif_period_title, whenText)
                }
                val text = AppStrings.get(R.string.notif_period_text, dateText)
                NotificationContent(
                    title = Identity.rewrite(title, pronouns, hideGendered),
                    text = Identity.rewrite(text, pronouns, hideGendered),
                    showOnLockScreen = true
                )
            }
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /** Pill or contraception reminder. Discreet styles reveal nothing. */
    fun pill(style: NotificationStyle, neutral: Boolean = false, hideOnLockScreen: Boolean = false): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_pill_title),
                text = AppStrings.get(R.string.notif_pill_text),
                showOnLockScreen = true
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /** "Pill taken?" check-in. The lock screen never names a health term. */
    fun pillTaken(style: NotificationStyle, neutral: Boolean = false, hideOnLockScreen: Boolean = false): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_pill_taken_title),
                text = AppStrings.get(R.string.notif_pill_taken_text),
                showOnLockScreen = false
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /** Pack change reminder. The lock screen never names a health term. */
    fun packChange(style: NotificationStyle, neutral: Boolean = false, hideOnLockScreen: Boolean = false): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_pack_change_title),
                text = AppStrings.get(R.string.notif_pack_change_text),
                showOnLockScreen = false
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /** Weekly check-in reminder. The lock screen never names a health term. */
    fun weeklyCheckIn(style: NotificationStyle, neutral: Boolean = false, hideOnLockScreen: Boolean = false): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_weekly_title),
                text = AppStrings.get(R.string.notif_weekly_text),
                showOnLockScreen = false
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /** Appointment reminder. The appointment text itself never shows in discreet styles. */
    fun appointment(
        style: NotificationStyle,
        timing: String,
        neutral: Boolean = false,
        hideOnLockScreen: Boolean = false
    ): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_appointment_title, timing),
                text = AppStrings.get(R.string.notif_appointment_text),
                showOnLockScreen = true
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /** Backup reminder. Shown only when the automatic encrypted backup is due. */
    fun backup(style: NotificationStyle, neutral: Boolean = false, hideOnLockScreen: Boolean = false): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_backup_title),
                text = AppStrings.get(R.string.notif_backup_text),
                showOnLockScreen = true
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /** Contraception renewal reminder. The date comes from the user; Willow never guesses it. */
    fun contraceptionRenewal(
        style: NotificationStyle,
        kindLabel: String,
        whenText: String,
        dateText: String,
        neutral: Boolean = false,
        hideOnLockScreen: Boolean = false
    ): NotificationContent {
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_renewal_title, kindLabel),
                text = AppStrings.get(R.string.notif_renewal_text, whenText, dateText),
                showOnLockScreen = true
            )
        }
        return discreet(content, neutral, hideOnLockScreen)
    }

    /**
     * Hygiene change reminder. For tampons the text always carries the plain toxic shock
     * safety line and a button with the source link, even when the user picks a discreet style
     * that hides the product name: the safety line then stays generic and keeps the link.
     */
    fun hygiene(
        style: NotificationStyle,
        productLabel: String,
        tampon: Boolean,
        dueText: String = "",
        neutral: Boolean = false,
        hideOnLockScreen: Boolean = false
    ): NotificationContent {
        val safety = AppStrings.get(R.string.beyond_hygiene_tampon_safety)
        val linkLabel = AppStrings.get(R.string.beyond_hygiene_tampon_link)
        val linkUrl = if (tampon) com.mangotini.willow.domain.HygienePlan.TAMPON_SOURCE_URL else null
        val content = when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> {
                val title = AppStrings.get(R.string.notif_hygiene_title, productLabel)
                val base = AppStrings.get(R.string.notif_hygiene_text)
                val text = buildString {
                    append(base)
                    if (dueText.isNotBlank()) append(" ").append(dueText)
                    if (tampon) append("\n").append(safety)
                }
                NotificationContent(
                    title = title,
                    text = text,
                    showOnLockScreen = true,
                    linkUrl = linkUrl,
                    linkLabel = if (tampon) linkLabel else null
                )
            }
        }
        if (!tampon) return discreet(content, neutral, hideOnLockScreen)
        // Tampon reminders keep the safety line and source link under every style. Neutral
        // wording still removes the product name and any health words about Willow's data.
        return when {
            neutral -> NotificationContent(
                title = AppStrings.get(R.string.notif_generic_title),
                text = AppStrings.get(R.string.notif_generic_text) + "\n" + safety,
                showOnLockScreen = false,
                linkUrl = linkUrl,
                linkLabel = linkLabel
            )
            style == NotificationStyle.FULL && !hideOnLockScreen -> content
            else -> NotificationContent(
                title = AppStrings.get(R.string.notif_generic_title),
                text = AppStrings.get(R.string.notif_generic_text) + "\n" + safety,
                showOnLockScreen = false,
                linkUrl = linkUrl,
                linkLabel = linkLabel
            )
        }
    }
}
