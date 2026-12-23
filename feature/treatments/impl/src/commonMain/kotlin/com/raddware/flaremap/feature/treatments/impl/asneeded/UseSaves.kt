package com.raddware.flaremap.feature.treatments.impl.asneeded

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.treatments.Dose
import com.raddware.flaremap.core.data.treatments.TreatmentRepository
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.treatments.impl.treatmentsStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import kotlin.time.Instant

/** The texts of the as-needed log's toasts, resolved when the toast is drawn (L10N-05); none names a treatment. */
internal enum class UseMessage : LocalizedText {
    Logged,
    NotSaved,
    NotInUse,
    TreatmentGone,
    NotRemoved,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String {
        val strings = treatmentsStrings(language)
        return when (this) {
            Logged -> strings.log.logged
            NotSaved -> strings.log.notSavedTitle
            NotInUse -> strings.log.notInUse
            TreatmentGone -> strings.log.removed
            NotRemoved -> strings.log.notRemoved
            TryAgain -> strings.tryAgain
        }
    }
}

/** One use to log: the treatment, when it was used, the zone that was read in and the reason as typed. */
internal data class NewUse(val treatmentId: String, val at: Instant, val zoneId: String, val reason: String)

/**
 * Logs uses to the end, also when the log that asked is taken away, and then tells a failure itself with a toast
 * (MVI-11; as a check-in does, S1135): the form that would have shown it is gone. "Try again" is offered where it can
 * help and logs the same use, at the time it was made for. A caller that still waits gets the answer, and no failure is
 * told. A use that was logged is offered for Undo either way (S533); the offer is held by the toast store above the
 * screens (UI-11).
 */
@Single
internal class UseSaves(
    private val treatments: TreatmentRepository,
    private val applicationScope: ApplicationScope,
    dispatchers: AppDispatchers,
    private val toaster: Toaster,
) {
    private val told = CoroutineScope(SupervisorJob() + dispatchers.main)

    suspend fun log(use: NewUse): Outcome<Dose> {
        val end = CompletableDeferred<Outcome<Dose>>()
        try {
            return applicationScope.finish {
                try {
                    treatments.logAsNeeded(use.treatmentId, use.at, use.zoneId, use.reason).also {
                        if (it is Outcome.Success) offerUndo(it.value.id)
                        end.complete(it)
                    }
                } finally {
                    // Only a save that threw has not answered yet; the throw goes on to the caller or to the log.
                    end.complete(Outcome.Failure(AppError.Unexpected))
                }
            }
        } catch (left: CancellationException) {
            if (!currentCoroutineContext().isActive) told.launch { tell(end.await(), use) }
            throw left
        }
    }

    private fun tell(result: Outcome<Dose>, use: NewUse) {
        if (result !is Outcome.Failure) return
        val toast = when (result.error) {
            AppError.NotFound -> Toast.Error(UseMessage.TreatmentGone)

            AppError.Invalid -> Toast.Error(UseMessage.NotInUse)

            AppError.Storage, AppError.NotAvailable, AppError.Unexpected -> Toast.Error(
                message = UseMessage.NotSaved,
                action = ToastAction(UseMessage.TryAgain, ToastActionIcon.Retry) { logAgain(use) },
            )
        }
        toaster.show(toast)
    }

    /**
     * Logs with a caller that leaves as soon as the save has started, because no screen waits for this one: [log]
     * then tells how it ended, and the application scope reports a throw. A save that ended before that is told here.
     */
    private fun logAgain(use: NewUse) {
        told.launch(start = CoroutineStart.UNDISPATCHED) { tell(log(use), use) }.cancel()
    }

    private fun offerUndo(doseId: String) {
        toaster.show(Toast.Undo(UseMessage.Logged, onUndo = { remove(doseId) }))
    }

    /**
     * `async` holds what this fails with, so it never reaches the handler that ends the app; nobody cancels [told], so
     * a failure here is a removal that did not finish, and it is told as one. A use already gone needs nothing.
     */
    private fun remove(doseId: String) {
        told.async {
            val result = applicationScope.finish { treatments.deleteDose(doseId) }
            if (result is Outcome.Failure && result.error != AppError.NotFound) tellNotRemoved(doseId)
        }.invokeOnCompletion { failure -> if (failure != null) tellNotRemoved(doseId) }
    }

    private fun tellNotRemoved(doseId: String) {
        val retry = ToastAction(UseMessage.TryAgain, ToastActionIcon.Retry) { remove(doseId) }
        toaster.show(Toast.Error(UseMessage.NotRemoved, retry))
    }
}
