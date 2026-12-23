package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.whenOpen
import com.raddware.flaremap.core.data.people.ActivePerson
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.toast.ToastCenter
import kotlinx.coroutines.delay
import org.koin.core.annotation.Single
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long [UndoOfferOnPersonSwitch] waits before it reads the active person again after a failed read. */
internal val ActivePersonRetryDelay: Duration = 5.seconds

/** What [UndoOfferOnPersonSwitch] logs; no user data (SEC-01). */
internal enum class UndoOfferEvent : LogEvent {
    /** The active person could not be read; the offer stays and the read is tried again. */
    ActivePersonUnreadable,
}

/**
 * Ends the open undo offer when the active person changes (UI-11, ADR 0011): an offer to undo what was done for one
 * person must not be answered while another is shown. Its removal stands. The first person read changes nothing. UI-11
 * lists what ends an offer, and a failed read is not on it: the failure is logged, the offer stays, and the read
 * starts again after [ActivePersonRetryDelay]. The last person known is kept, so the first good read after a failure
 * ends the offer if the person changed meanwhile.
 */
@Single
internal class UndoOfferOnPersonSwitch(
    private val activePerson: ActivePerson,
    private val opening: DataOpening,
    private val toasts: ToastCenter,
    private val logger: AppLogger,
) {
    /** Follows the active person, once the data is open, until the caller is cancelled. */
    suspend fun follow() {
        var known = false
        var current: String? = null
        while (true) {
            opening.whenOpen(activePerson::observe).collect { outcome ->
                when (outcome) {
                    is Outcome.Failure -> logger.warn(LogTag.App, UndoOfferEvent.ActivePersonUnreadable)

                    is Outcome.Success -> {
                        val id = outcome.value?.id
                        if (known && id != current) toasts.endUndoOffer()
                        known = true
                        current = id
                    }
                }
            }
            delay(ActivePersonRetryDelay)
        }
    }
}
