package com.mangotini.willow.notifications

import com.mangotini.willow.domain.NotificationStyle

/** What a reminder notification shows. [showOnLockScreen] is false for discreet styles. */
data class NotificationContent(
    val title: String,
    val text: String,
    val showOnLockScreen: Boolean
)

/**
 * Builds reminder text for each privacy choice. The default style puts no cycle details in
 * the notification shade or on the lock screen. Pure Kotlin, so it can be unit tested.
 */
object NotificationText {

    fun daily(style: NotificationStyle, logged: Boolean): NotificationContent? {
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
                text = "Take a moment to log your flow, mood or symptoms in Willow.",
                showOnLockScreen = true
            )
        }
    }

    fun period(style: NotificationStyle, whenText: String, dateText: String): NotificationContent =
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
            NotificationStyle.FULL -> NotificationContent(
                title = "Your period is expected $whenText",
                text = "Estimated for $dateText. This is an estimate, not contraception. Keep a pad, tampon or cup handy.",
                showOnLockScreen = true
            )
        }
}
