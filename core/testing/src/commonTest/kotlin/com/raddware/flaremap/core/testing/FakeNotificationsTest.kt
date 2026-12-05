package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.platform.NotificationPermission
import com.raddware.flaremap.core.platform.PlannedNotification
import com.raddware.flaremap.core.platform.ScheduleResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class FakeNotificationsTest {
    private val morning = PlannedNotification("morning", Instant.fromEpochSeconds(1_000), "Title", "Text")

    @Test
    fun withThePermissionAPlanIsKeptReplacedByIdAndCancelled() = runTest {
        val notifications = FakeNotifications()
        val later = morning.copy(at = Instant.fromEpochSeconds(2_000))

        assertEquals(ScheduleResult.Scheduled, notifications.schedule(morning))
        assertEquals(ScheduleResult.Scheduled, notifications.schedule(later))
        assertEquals(mapOf("morning" to later), notifications.scheduled)

        notifications.cancel("morning")

        assertEquals(emptyMap(), notifications.scheduled)
    }

    @Test
    fun aRequestAnswersWhatTheUserChoseAndIsCounted() = runTest {
        val notifications = FakeNotifications(NotificationPermission.NotGranted)
        notifications.requestAnswer = NotificationPermission.Granted

        assertEquals(NotificationPermission.Granted, notifications.requestPermission())
        assertEquals(NotificationPermission.Granted, notifications.permission())
        assertEquals(1, notifications.requests)
    }

    @Test
    fun withoutThePermissionNothingIsPlanned() = runTest {
        val notifications = FakeNotifications(NotificationPermission.NotGranted)

        assertEquals(ScheduleResult.NotPermitted, notifications.schedule(morning))
        assertEquals(emptyMap(), notifications.scheduled)
    }

    @Test
    fun withoutNotificationsEveryCallAnswersNotAvailable() = runTest {
        val notifications = FakeNotifications(NotificationPermission.NotAvailable)
        notifications.requestAnswer = NotificationPermission.Granted

        assertEquals(NotificationPermission.NotAvailable, notifications.requestPermission())
        assertEquals(ScheduleResult.NotAvailable, notifications.schedule(morning))
        assertEquals(emptyMap(), notifications.scheduled)
        assertEquals(0, notifications.requests)
    }
}
