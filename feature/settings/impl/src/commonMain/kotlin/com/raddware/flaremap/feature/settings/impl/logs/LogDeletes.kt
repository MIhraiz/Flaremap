package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.LogArchive
import com.raddware.flaremap.core.platform.ReportMail
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single

/** "Delete log", which must finish: the log and the report file a mail app was given. */
@Single
internal class LogDeletes(
    private val archive: LogArchive,
    private val mail: ReportMail,
    private val applicationScope: ApplicationScope,
    private val toaster: Toaster,
    dispatchers: AppDispatchers,
) {
    /** Where the end of a delete whose screen was left is told, and its "Try again" runs. */
    private val told = CoroutineScope(SupervisorJob() + dispatchers.main)

    /**
     * Empties the log and removes the report file a mail app was given; the crash record stays. It runs on the
     * application scope, to its end even if the screen is left (MVI-11). A caller that still waits gets the answer and
     * nothing is shown here; once the screen was left, the app tells the end itself, with "Try again" after a failure
     * (S1056, as S944 and S948).
     */
    suspend fun delete(): Outcome<Unit> {
        val end = CompletableDeferred<Outcome<Unit>>()
        try {
            return applicationScope.finish { cleared(end) }
        } catch (left: CancellationException) {
            if (!currentCoroutineContext().isActive) told.launch { tell(end.await()) }
            throw left
        }
    }

    /**
     * The delete itself; [end] gets its answer, and a failure for one that threw, so a left screen is still told. A
     * report file left behind is a delete that did not finish, since a mail app could still read the log from it.
     */
    private suspend fun cleared(end: CompletableDeferred<Outcome<Unit>>? = null): Outcome<Unit> {
        var answer: Outcome<Unit> = Outcome.Failure(AppError.Unexpected)
        try {
            answer = archive.clear()
            if (!mail.clear() && answer is Outcome.Success) answer = Outcome.Failure(AppError.Storage)
            return answer
        } finally {
            end?.complete(answer)
        }
    }

    private fun tell(answer: Outcome<Unit>) {
        toaster.show(
            when (answer) {
                is Outcome.Success -> Toast.Info(LogsMessage.LogDeleted)
                is Outcome.Failure -> didNotDeleteToast(::deleteAgain)
            },
        )
    }

    /**
     * The app's own "Try again". `async` holds what it fails with, so it never reaches the handler that ends the app;
     * nobody cancels [told], so a failure here is a delete that did not finish, and it is told as one.
     */
    private fun deleteAgain() {
        told.async { tell(applicationScope.finish { cleared() }) }.invokeOnCompletion { failure ->
            if (failure != null) tell(Outcome.Failure(AppError.Unexpected))
        }
    }
}
