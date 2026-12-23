package com.mangotini.willow.notifications

import com.mangotini.willow.domain.Identity
import com.mangotini.willow.domain.NotificationStyle
import com.mangotini.willow.domain.Pronouns
import com.mangotini.willow.domain.TrackingFor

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

    fun daily(
        style: NotificationStyle,
        logged: Boolean,
        pronouns: Pronouns = Pronouns.NEUTRAL,
        hideGendered: Boolean = false
    ): NotificationContent? {
        if (logged) return null
        return when (style) {
            NotificationStyle.HIDDEN -> NotificationContent(
                title = "Willow",
                text = "You have a reminder in Willow.",
                showOnLockScreen = false
            )
            NotificationStyle.GENERIC -> NotificationContent(
                title = "Willow reminder",
                text = "Open Willow to see your reminder.",
                showOnLockScreen = false
            )
            NotificationStyle.FULL -> NotificationContent(
                title = "How are you today?",
                text = Identity.rewrite("Take a moment to log your flow, mood or symptoms in Willow.", pronouns, hideGendered),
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
            NotificationStyle.HIDDEN -> NotificationContent(
                title = "Willow",
                text = "You have a reminder in Willow.",
                showOnLockScreen = false
            )
            NotificationStyle.GENERIC -> NotificationContent(
                title = "Willow reminder",
                text = "Open Willow to see your reminder.",
                showOnLockScreen = false
            )
            NotificationStyle.FULL -> {
                val title = if (trackingFor == TrackingFor.PARTNER) {
                    "The period you track is expected $whenText"
                } else {
                    "Your period is expected $whenText"
                }
                val text = "Estimated for $dateText. This is an estimate, not contraception. Keep a pad, tampon or cup handy."
                NotificationContent(
                    title = Identity.rewrite(title, pronouns, hideGendered),
                    text = Identity.rewrite(text, pronouns, hideGendered),
                    showOnLockScreen = true
                )
            }
        }

    /** Pill or contraception reminder. Discreet styles reveal nothing. */
    fun pill(style: NotificationStyle): NotificationContent = when (style) {
        NotificationStyle.HIDDEN -> NotificationContent(
            title = "Willow",
            text = "You have a reminder in Willow.",
            showOnLockScreen = false
        )
        NotificationStyle.GENERIC -> NotificationContent(
            title = "Willow reminder",
            text = "Open Willow to see your reminder.",
            showOnLockScreen = false
        )
        NotificationStyle.FULL -> NotificationContent(
            title = "Contraception reminder",
            text = "Time for your pill or contraception. Willow is a reminder only and does not protect you.",
            showOnLockScreen = true
        )
    }

    /** Appointment reminder. The appointment text itself never shows in discreet styles. */
    fun appointment(style: NotificationStyle, timing: String): NotificationContent = when (style) {
        NotificationStyle.HIDDEN -> NotificationContent(
            title = "Willow",
            text = "You have a reminder in Willow.",
            showOnLockScreen = false
        )
        NotificationStyle.GENERIC -> NotificationContent(
            title = "Willow reminder",
            text = "Open Willow to see your reminder.",
            showOnLockScreen = false
        )
        NotificationStyle.FULL -> NotificationContent(
            title = "Appointment $timing",
            text = "Open Willow to see the details you logged for this appointment.",
            showOnLockScreen = true
        )
    }

    /** Backup reminder. Shown only when the automatic encrypted backup is due. */
    fun backup(style: NotificationStyle): NotificationContent = when (style) {
        NotificationStyle.HIDDEN -> NotificationContent(
            title = "Willow",
            text = "You have a reminder in Willow.",
            showOnLockScreen = false
        )
        NotificationStyle.GENERIC -> NotificationContent(
            title = "Willow reminder",
            text = "Open Willow to see your reminder.",
            showOnLockScreen = false
        )
        NotificationStyle.FULL -> NotificationContent(
            title = "Time for a backup",
            text = "Open Willow and share the latest encrypted backup, or save a plain backup from Settings.",
            showOnLockScreen = true
        )
    }
}
