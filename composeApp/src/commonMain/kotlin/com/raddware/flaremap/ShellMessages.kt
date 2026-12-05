package com.raddware.flaremap

import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import org.koin.core.annotation.Single

/** A message the shell shows the user as a toast. */
internal enum class ShellMessage {
    /** "Press Back again to exit" (S15, draft wording), an Info toast (owner, 2026-12-05). */
    PressBackAgainToExit,
}

/**
 * Where the shell sends its messages. The toast library's sender takes its place once it lands (plan, lane T); until
 * then [ToastsPendingShellMessages] stands in.
 */
internal fun interface ShellMessages {
    fun show(message: ShellMessage)
}

/** What the stand-in logs; no user data (SEC-01). */
internal enum class ShellMessageEvent : LogEvent {
    /** A message was sent before there was a toast to show it. */
    NotShownWithoutToasts,
}

/** Logs each message instead of showing it, until the toast library replaces it (plan, lane T). */
@Single
internal class ToastsPendingShellMessages(private val logger: AppLogger) : ShellMessages {
    override fun show(message: ShellMessage) {
        logger.info(LogTag.Navigation, ShellMessageEvent.NotShownWithoutToasts)
    }
}
