package com.raddware.flaremap.core.platform

import kotlin.time.Instant

/**
 * Local notifications, for reminders (SPEC B10). Implemented per platform in `:composeApp` (KMP-02); where the platform
 * has none, [permission] is [NotificationPermission.NotAvailable] and [schedule] answers
 * [ScheduleResult.NotAvailable] (ARCH-02). How precisely a notification fires is plan question Q22; this shape does not
 * depend on it.
 */
public interface Notifications {
    /** Whether the app may post notifications now; the user can change it in the system settings at any time. */
    public suspend fun permission(): NotificationPermission

    /** Asks the user for the permission where the platform asks, and returns the answer. */
    public suspend fun requestPermission(): NotificationPermission

    /** Plans [notification]; one planned earlier with the same id is replaced. */
    public suspend fun schedule(notification: PlannedNotification): ScheduleResult

    /** Removes the notification planned with [id], if any; does nothing where notifications are not available. */
    public suspend fun cancel(id: String)
}

/**
 * One notification to post at [at].
 *
 * @param id the caller's key for it, used to replace or cancel it.
 * @param title and [text] are shown as given; the caller takes them from its string resources (UI-03).
 */
public data class PlannedNotification(
    public val id: String,
    public val at: Instant,
    public val title: String,
    public val text: String,
)

public sealed interface NotificationPermission {
    public data object Granted : NotificationPermission

    /** Not granted yet, or refused. */
    public data object NotGranted : NotificationPermission

    /** The platform has no notifications the app can use (ARCH-02). */
    public data object NotAvailable : NotificationPermission
}

public sealed interface ScheduleResult {
    public data object Scheduled : ScheduleResult

    /** The permission is missing, so nothing was planned. */
    public data object NotPermitted : ScheduleResult

    /** The platform has no notifications the app can use (ARCH-02). */
    public data object NotAvailable : ScheduleResult
}
