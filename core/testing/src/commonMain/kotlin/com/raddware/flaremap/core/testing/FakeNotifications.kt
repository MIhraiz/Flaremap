package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.NotificationPermission
import com.raddware.flaremap.core.platform.Notifications
import com.raddware.flaremap.core.platform.PlannedNotification
import com.raddware.flaremap.core.platform.ScheduleResult

/**
 * [Notifications] for tests: it keeps what is planned, by id. Where notifications are
 * [NotificationPermission.NotAvailable], every call answers that and nothing is asked or planned. Not thread-safe.
 */
public class FakeNotifications(public var permission: NotificationPermission = NotificationPermission.Granted) :
    Notifications {
    private val planned = mutableMapOf<String, PlannedNotification>()

    /** What the user answers when asked; it becomes [permission]. */
    public var requestAnswer: NotificationPermission = NotificationPermission.Granted

    /** How many times the user was asked. */
    public var requests: Int = 0
        private set

    /** What is planned now, by id. */
    public val scheduled: Map<String, PlannedNotification> get() = planned.toMap()

    override suspend fun permission(): NotificationPermission = permission

    override suspend fun requestPermission(): NotificationPermission {
        if (permission == NotificationPermission.NotAvailable) return permission
        requests++
        permission = requestAnswer
        return permission
    }

    override suspend fun schedule(notification: PlannedNotification): ScheduleResult = when (permission) {
        NotificationPermission.Granted -> {
            planned[notification.id] = notification
            ScheduleResult.Scheduled
        }

        NotificationPermission.NotGranted -> ScheduleResult.NotPermitted

        NotificationPermission.NotAvailable -> ScheduleResult.NotAvailable
    }

    override suspend fun cancel(id: String) {
        planned.remove(id)
    }
}
