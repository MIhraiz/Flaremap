package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.platform.MailResult
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastEnd
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.choice.SettingChange
import com.raddware.flaremap.feature.settings.impl.choice.loggingOn
import com.raddware.flaremap.feature.settings.impl.choice.save
import com.raddware.flaremap.feature.settings.impl.choice.texts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val LOAD_KEY = "load"
private const val DIALOG_KEY = "dialog"
private const val DELETE_KEY = "delete"
private const val PREVIEW_KEY = "preview"
private const val SEND_KEY = "send"
private const val NAVIGATE_KEY = "navigate"

/**
 * Observes the logging setting and saves it, deletes the log, builds the report's preview and sends it, and goes back
 * through [navigation] (NAV-03); it never writes State (MVI-07). The report that is sent is the one in State, so the
 * log is not read again (ADR 0008).
 */
internal class LogsProcessor(
    private val records: LogRecords,
    private val settings: SettingsStore,
    private val navigation: SettingsNavigation,
    private val toasts: SettingsToasts<LogsIntent>,
) : Processor<LogsIntent, LogsState, LogsPartial, Nothing> {
    /** Held while a save and its result are handed on, so saves are applied in the order they were made (MVI-12). */
    private val saves = Mutex()

    override fun process(intent: LogsIntent, state: () -> LogsState): Flow<Output<LogsPartial, Nothing>> = flow {
        when (intent) {
            LogsIntent.Load, LogsIntent.Retry -> {
                if (intent == LogsIntent.Retry) emit(Output.Partial(LogsPartial.RefreshNoticesCleared))
                emit(Output.Partial(LogsPartial.Loading))
                values().collect { emit(Output.Partial(it)) }
            }

            is LogsIntent.SetLogging -> save(intent.on)

            LogsIntent.AskDelete -> emit(Output.Partial(LogsPartial.DeleteAsked))

            LogsIntent.DismissDelete -> emit(Output.Partial(LogsPartial.DeleteClosed))

            LogsIntent.ConfirmDelete -> delete()

            LogsIntent.OpenReport -> {
                emit(Output.Partial(LogsPartial.PreviewOpened))
                emit(Output.Partial(LogsPartial.PreviewBuilt(records.preview())))
            }

            LogsIntent.CloseReport -> emit(Output.Partial(LogsPartial.PreviewClosed))

            LogsIntent.OpenEmail -> openEmail(state())

            LogsIntent.ShareReport -> share(state())

            LogsIntent.DismissBanner -> emit(Output.Partial(LogsPartial.BannerCleared))

            is LogsIntent.AddressCopied -> toasts.show(
                if (intent.copied) Toast.Info(LogsMessage.AddressCopied) else Toast.Error(LogsMessage.CopyFailed),
            )

            is LogsIntent.DismissNotice -> emit(Output.Partial(LogsPartial.NoticeCleared(intent.id)))

            LogsIntent.Back -> navigation.leaveLogs()
        }
    }

    override fun failureOutput(intent: LogsIntent, failure: Throwable): Output<LogsPartial, Nothing>? = when (intent) {
        LogsIntent.Load, LogsIntent.Retry -> Output.Partial(LogsPartial.Failed(ScreenError.Unexpected))

        is LogsIntent.SetLogging -> Output.Partial(LogsPartial.SaveThrew(intent.on))

        LogsIntent.ConfirmDelete -> Output.Partial(LogsPartial.DeleteThrew)

        LogsIntent.OpenReport -> Output.Partial(LogsPartial.PreviewBuilt(LogPreview.Unreadable))

        // The mail interface never throws; a throw is a fault the Store reports, and the preview stays as it is.
        LogsIntent.OpenEmail,
        LogsIntent.ShareReport,
        LogsIntent.AskDelete,
        LogsIntent.DismissDelete,
        LogsIntent.CloseReport,
        LogsIntent.DismissBanner,
        is LogsIntent.AddressCopied,
        is LogsIntent.DismissNotice,
        LogsIntent.Back,
        -> null
    }

    /**
     * Saves the position [on]. A failed save keeps it, sends its Error toast and waits for the toast's end (ADR 0011,
     * decision 8): every end but "Try again" shows the stored position again (S520).
     */
    private suspend fun FlowCollector<Output<LogsPartial, Nothing>>.save(on: Boolean) {
        val change = SettingChange.Logging(on)
        val failed = saves.withLock {
            when (settings.save(change)) {
                is Outcome.Success -> {
                    emit(Output.Partial(LogsPartial.Saved))
                    null
                }

                is Outcome.Failure -> {
                    val toast = toasts.show(didNotSaveToast(change, toasts))
                    emit(Output.Partial(LogsPartial.SaveFailed(on, toast)))
                    toast
                }
            }
        }
        if (failed != null && failed.awaitEnded() != ToastEnd.Acted) {
            emit(Output.Partial(LogsPartial.KeptReleased(on, failed)))
        }
    }

    private suspend fun FlowCollector<Output<LogsPartial, Nothing>>.delete() {
        emit(Output.Partial(LogsPartial.DeleteClosed))
        val toast = when (records.delete()) {
            is Outcome.Success -> Toast.Info(LogsMessage.LogDeleted)
            is Outcome.Failure -> didNotDeleteToast { toasts.tryAgain(LogsIntent.ConfirmDelete) }
        }
        toasts.show(toast)
    }

    private suspend fun FlowCollector<Output<LogsPartial, Nothing>>.openEmail(state: LogsState) {
        val ready = state.preview as? LogPreview.Ready ?: return
        val report = ready.report
        val partial = when (records.open(report)) {
            MailResult.Opened, MailResult.Sent -> {
                sent(ready)
                LogsPartial.ReportSent(report)
            }

            MailResult.NoMailApp -> LogsPartial.ReportFailed(report, ReportBanner.NoMailApp)

            MailResult.NotSaved -> LogsPartial.ReportFailed(report, ReportBanner.NotSaved(sharing = false))

            MailResult.Cancelled -> null
        }
        if (partial != null) emit(Output.Partial(partial))
    }

    /**
     * An opened share sheet changes nothing: the user may still want the address. A share never takes the crash record
     * with it (S1062): Android's chooser does not say where the file went, and the iPhone's sheet calls Copy, Save to
     * Files and AirDrop done too.
     */
    private suspend fun FlowCollector<Output<LogsPartial, Nothing>>.share(state: LogsState) {
        val ready = state.preview as? LogPreview.Ready ?: return
        val report = ready.report
        val file = report.file() ?: return
        val banner = when (records.share(file)) {
            MailResult.NoMailApp -> ReportBanner.NoMailApp
            MailResult.NotSaved -> ReportBanner.NotSaved(sharing = true)
            MailResult.Opened, MailResult.Sent, MailResult.Cancelled -> null
        }
        if (banner != null) emit(Output.Partial(LogsPartial.ReportFailed(report, banner)))
    }

    /**
     * The crash record [ready] holds has left with it, so it is not offered again: an email that opened, which on the
     * iPhone is one sent or saved (S1062). A failed delete leaves it for the next start's offer, which is what the
     * record is for, so it is not told.
     */
    private suspend fun sent(ready: LogPreview.Ready) {
        if (ready.withCrash) records.forgetCrash()
    }

    /** The stored setting, each change as one partial; a failed read ends the stream with its failure. */
    private fun values(): Flow<LogsPartial> = flow {
        settings.texts(SettingKey.LoggingEnabled).collect { outcome ->
            emit(
                when (outcome) {
                    is Outcome.Success -> loggingOn(outcome.value)?.let(LogsPartial::Loaded)
                        ?: LogsPartial.Failed(LogsFailure.DidNotLoad)

                    is Outcome.Failure -> LogsPartial.Failed(outcome.error.toFailure())
                },
            )
        }
    }
}

/** Every store error means the setting did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toFailure(): LogsFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        LogsFailure.DidNotLoad
}

/**
 * How each intent runs (MVI-12): a new load takes the running one's place; closing the preview ends the reading that
 * fills it; one delete and one sending run at a time; taps in the same event navigate once.
 */
internal fun logsPolicy(intent: LogsIntent): IntentPolicy = when (intent) {
    LogsIntent.Load, LogsIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)

    // Concurrent, because a failed save waits for its toast and must not hold back later saves; `saves` keeps their
    // results in the order they were made.
    is LogsIntent.SetLogging -> IntentPolicy.Concurrent

    LogsIntent.AskDelete, LogsIntent.DismissDelete -> IntentPolicy.Ordered(DIALOG_KEY)

    LogsIntent.ConfirmDelete -> IntentPolicy.Once(DELETE_KEY)

    LogsIntent.OpenReport, LogsIntent.CloseReport -> IntentPolicy.Latest(PREVIEW_KEY)

    LogsIntent.OpenEmail, LogsIntent.ShareReport -> IntentPolicy.Once(SEND_KEY)

    // Concurrent: each is one step, and none may be dropped.
    LogsIntent.DismissBanner,
    is LogsIntent.AddressCopied,
    is LogsIntent.DismissNotice,
    -> IntentPolicy.Concurrent

    LogsIntent.Back -> IntentPolicy.Once(NAVIGATE_KEY)
}
