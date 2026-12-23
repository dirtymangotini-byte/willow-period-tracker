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
    val showOnLockScreen: Boolean
)

/**
 * Builds reminder text for each privacy choice. The default style puts no cycle details in
 * the notification shade or on the lock screen. Pure Kotlin, so it can be unit tested.
 * [pronouns], [trackingFor] and [hideGendered] only change the "show details" wording where
 * it matters; discreet styles stay the same for everyone.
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

    fun daily(
        style: NotificationStyle,
        logged: Boolean,
        pronouns: Pronouns = Pronouns.NEUTRAL,
        hideGendered: Boolean = false
    ): NotificationContent? {
        if (logged) return null
        return when (style) {
            NotificationStyle.HIDDEN -> hidden()
            NotificationStyle.GENERIC -> generic()
            NotificationStyle.FULL -> NotificationContent(
                title = AppStrings.get(R.string.notif_daily_title),
                text = Identity.rewrite(AppStrings.get(R.string.notif_daily_text), pronouns, hideGendered),
                showOnLockScreen = true
            )
        }
    }

    fun period(
        style: NotificationStyle,
        whenText: String,
        dateText: String,
        pronouns: Pronouns = Pronouns.NEUTRAL,
        hideGendered: Boolean = false,
        trackingFor: TrackingFor = TrackingFor.MYSELF
    ): NotificationContent =
        when (style) {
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

    /** Pill or contraception reminder. Discreet styles reveal nothing. */
    fun pill(style: NotificationStyle): NotificationContent = when (style) {
        NotificationStyle.HIDDEN -> hidden()
        NotificationStyle.GENERIC -> generic()
        NotificationStyle.FULL -> NotificationContent(
            title = AppStrings.get(R.string.notif_pill_title),
            text = AppStrings.get(R.string.notif_pill_text),
            showOnLockScreen = true
        )
    }

    /** Appointment reminder. The appointment text itself never shows in discreet styles. */
    fun appointment(style: NotificationStyle, timing: String): NotificationContent = when (style) {
        NotificationStyle.HIDDEN -> hidden()
        NotificationStyle.GENERIC -> generic()
        NotificationStyle.FULL -> NotificationContent(
            title = AppStrings.get(R.string.notif_appointment_title, timing),
            text = AppStrings.get(R.string.notif_appointment_text),
            showOnLockScreen = true
        )
    }

    /** Backup reminder. Shown only when the automatic encrypted backup is due. */
    fun backup(style: NotificationStyle): NotificationContent = when (style) {
        NotificationStyle.HIDDEN -> hidden()
        NotificationStyle.GENERIC -> generic()
        NotificationStyle.FULL -> NotificationContent(
            title = AppStrings.get(R.string.notif_backup_title),
            text = AppStrings.get(R.string.notif_backup_text),
            showOnLockScreen = true
        )
    }
}
