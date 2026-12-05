package com.raddware.flaremap

import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.testing.RecordingLogger
import kotlin.test.Test
import kotlin.test.assertEquals

/** Until the toast library lands, a message is logged by its kind only (SEC-01), never lost unseen. */
class ToastsPendingShellMessagesTest {
    @Test
    fun aMessageIsLoggedAsNotShown() {
        val logger = RecordingLogger()

        ToastsPendingShellMessages(logger).show(ShellMessage.PressBackAgainToExit)

        val expected = RecordingLogger.Entry(
            RecordingLogger.Level.Info,
            LogTag.Navigation,
            ShellMessageEvent.NotShownWithoutToasts,
        )

        assertEquals(listOf(expected), logger.entries)
    }
}
