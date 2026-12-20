package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.localization.LocalizedText
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.platform.ExportFile
import com.raddware.flaremap.core.platform.ExportResult
import com.raddware.flaremap.core.platform.UnlockGate
import com.raddware.flaremap.core.platform.UnlockResult
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.core.toast.Toaster
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import org.koin.core.annotation.Single

/** The texts of an export that ended after its screen was left, the screen's own ones (L10N-05). */
internal enum class ExportMessage : LocalizedText {
    Saved,
    DidNotFinish,
    TryAgain,
    NoScreenLock,
    LockNotAvailable,
    ;

    override fun resolve(language: AppLanguage): String {
        val settings = appStrings(language).settings
        return when (this) {
            Saved -> settings.stored.exportSaved
            DidNotFinish -> settings.stored.exportFailedToast
            TryAgain -> settings.tryAgain
            NoScreenLock -> settings.privacy.noScreenLock
            LockNotAvailable -> settings.privacy.lockNotAvailableToast
        }
    }
}

/** Stands in for [failure] in the log, with its type as the message and nothing of its own message or causes. */
internal class FailureType(failure: Throwable) : Exception(failure::class.qualifiedName ?: failure::class.simpleName)

/**
 * Runs each platform's save of an export to its end, also when the screen that asked is left, and then tells the end
 * itself, with a toast (MVI-11, S944, S951): that it was saved, or that it did not finish, with "Try again". That asks
 * for the unlock again, because the toast stays for as long as nobody closes it, and then opens the dialog for the
 * same file. A caller that still waits gets the result, and nothing is shown.
 */
@Single
internal class ExportSaves(
    private val applicationScope: ApplicationScope,
    dispatchers: AppDispatchers,
    private val gate: UnlockGate,
    private val languages: LanguageSource,
    private val toaster: Toaster,
    private val logger: AppLogger,
) {
    private val told = CoroutineScope(SupervisorJob() + dispatchers.main)

    /**
     * Runs [save] for [file]. "Try again" saves a copy of [file] that is always wanted, because the user asked for it
     * right then, wherever they are.
     */
    suspend fun finish(file: ExportFile, save: suspend (ExportFile) -> ExportResult): ExportResult {
        val end = CompletableDeferred<ExportResult>()
        val again: suspend () -> ExportResult = { save(ExportFile(file.name, writeTo = file.writeTo)) }
        try {
            return applicationScope.finish { answerOf { save(file) }.also { end.complete(it) } }
        } catch (left: CancellationException) {
            if (!currentCoroutineContext().isActive) told.launch { tell(end.await(), again) }
            throw left
        }
    }

    /**
     * What [save] answered, or [ExportResult.NotSaved] for one that threw. Its failure goes no further than here, with
     * or without a caller, because its message may hold the whole path the user chose: `InvalidPathException` on
     * desktop does, and `core:logging` hides no names in a message (SEC-01). `async` holds it, as in [saveAgain].
     */
    private suspend fun answerOf(save: suspend () -> ExportResult): ExportResult = supervisorScope {
        var answer: ExportResult = ExportResult.NotSaved
        val saving = async { answer = save() }
        saving.invokeOnCompletion { failure -> if (failure != null) log(failure) }
        saving.join()
        answer
    }

    private fun log(failure: Throwable) = logger.error(LogTag.App, ExportEvent.SaveFailed, FailureType(failure))

    private fun tell(result: ExportResult, save: suspend () -> ExportResult) {
        when (result) {
            ExportResult.Saved -> toaster.show(Toast.Info(ExportMessage.Saved))

            ExportResult.Cancelled -> Unit

            ExportResult.NotSaved, ExportResult.NotAvailable -> toaster.show(
                Toast.Error(
                    message = ExportMessage.DidNotFinish,
                    action = ToastAction(ExportMessage.TryAgain, ToastActionIcon.Retry) { saveAgain(save) },
                ),
            )
        }
    }

    /**
     * `async` holds what this fails with, so it never reaches the handler that ends the app. Nobody cancels [told], so
     * a cancellation here is a save that was given up, and it is told as any other failure.
     */
    private fun saveAgain(save: suspend () -> ExportResult) {
        told.async { unlockAndSave(save) }.invokeOnCompletion { failure ->
            if (failure != null) {
                log(failure)
                tell(ExportResult.NotSaved, save)
            }
        }
    }

    private suspend fun unlockAndSave(save: suspend () -> ExportResult) {
        when (gate.ask(appStrings(languages.language.value).settings.stored.export)) {
            UnlockResult.Unlocked -> tell(applicationScope.finish { answerOf(save) }, save)
            UnlockResult.Cancelled -> Unit
            UnlockResult.NoCredential -> toaster.show(Toast.Error(ExportMessage.NoScreenLock))
            UnlockResult.NotAvailable -> toaster.show(Toast.Error(ExportMessage.LockNotAvailable))
            null -> tell(ExportResult.NotSaved, save)
        }
    }
}
