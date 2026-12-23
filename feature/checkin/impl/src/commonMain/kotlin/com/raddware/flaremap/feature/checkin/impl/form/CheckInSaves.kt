package com.raddware.flaremap.feature.checkin.impl.form

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.CheckInRepository
import com.raddware.flaremap.core.data.checkin.CheckInSave
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.checkin.impl.checkInStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single

/** The texts of a save that failed after its check-in was left (L10N-05); none names an illness or a person. */
internal enum class LateSaveMessage : LocalizedText {
    NotSaved,
    EntryTaken,
    PersonGone,
    TryAgain,
    ;

    override fun resolve(language: AppLanguage): String {
        val strings = checkInStrings(language)
        return when (this) {
            NotSaved -> strings.lateNotSaved
            EntryTaken -> strings.lateEntryTaken
            PersonGone -> strings.latePersonGone
            TryAgain -> strings.tryAgain
        }
    }
}

/**
 * Saves new sheets to the end, also when the check-in that asked is taken away, and then tells a failure itself with a
 * toast (MVI-11; as an export does, S951): the form that would have shown it is gone. "Try again" is offered where it
 * can help and saves the same sheet, with the time it was made for (S1135). A caller that still waits gets the answer,
 * and nothing is shown. A save that worked is not told.
 */
@Single
internal class CheckInSaves(
    private val checkIns: CheckInRepository,
    private val applicationScope: ApplicationScope,
    dispatchers: AppDispatchers,
    private val toaster: Toaster,
) {
    private val told = CoroutineScope(SupervisorJob() + dispatchers.main)

    suspend fun create(personId: String, details: CheckInDetails): Outcome<CheckInSave> {
        val end = CompletableDeferred<Outcome<CheckInSave>>()
        try {
            return applicationScope.finish {
                try {
                    checkIns.create(personId, details).also { end.complete(it) }
                } finally {
                    // Only a save that threw has not answered yet; the throw goes on to the caller or to the log.
                    end.complete(Outcome.Failure(AppError.Unexpected))
                }
            }
        } catch (left: CancellationException) {
            if (!currentCoroutineContext().isActive) told.launch { tell(end.await(), personId, details) }
            throw left
        }
    }

    private fun tell(result: Outcome<CheckInSave>, personId: String, details: CheckInDetails) {
        when (result) {
            is Outcome.Success -> when (result.value) {
                is CheckInSave.Saved -> Unit
                is CheckInSave.EntryTaken -> toaster.show(Toast.Error(LateSaveMessage.EntryTaken))
            }

            is Outcome.Failure -> when (result.error) {
                AppError.NotFound -> toaster.show(Toast.Error(LateSaveMessage.PersonGone))

                AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected -> toaster.show(
                    Toast.Error(
                        message = LateSaveMessage.NotSaved,
                        action = ToastAction(LateSaveMessage.TryAgain, ToastActionIcon.Retry) {
                            saveAgain(personId, details)
                        },
                    ),
                )
            }
        }
    }

    /**
     * Saves with a caller that leaves as soon as the save has started, because no screen waits for this one: [create]
     * then tells how it ended, and the application scope reports a throw. A save that ended before that is told here.
     */
    private fun saveAgain(personId: String, details: CheckInDetails) {
        told.launch(start = CoroutineStart.UNDISPATCHED) { tell(create(personId, details), personId, details) }.cancel()
    }
}
