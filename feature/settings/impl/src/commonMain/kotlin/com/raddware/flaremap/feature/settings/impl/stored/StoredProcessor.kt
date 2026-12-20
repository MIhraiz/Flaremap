package com.raddware.flaremap.feature.settings.impl.stored

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import com.raddware.flaremap.feature.settings.impl.privacy.PrivacyMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val LOAD_KEY = "load"
private const val EXPORT_KEY = "export"
private const val NAVIGATE_KEY = "navigate"

/**
 * Observes the counts, runs the export and goes back through [navigation] (NAV-03); it never writes State (MVI-07).
 * An export that did not finish is State, a note on the screen; one that was saved, and an unlock that cannot be
 * asked for, is a toast.
 */
internal class StoredProcessor(
    private val records: StoredRecords,
    private val navigation: SettingsNavigation,
    private val toasts: SettingsToasts<StoredIntent>,
) : Processor<StoredIntent, StoredState, StoredPartial, Nothing> {
    override fun process(intent: StoredIntent, state: () -> StoredState): Flow<Output<StoredPartial, Nothing>> =
        when (intent) {
            StoredIntent.Load -> load()
            StoredIntent.Retry -> load(StoredPartial.RefreshNoticesCleared)
            StoredIntent.Export -> export()
            is StoredIntent.DismissNotice -> flow { emit(Output.Partial(StoredPartial.NoticeCleared(intent.id))) }
            StoredIntent.Back -> flow { navigation.leaveStored() }
        }

    override fun failureOutput(intent: StoredIntent, failure: Throwable): Output<StoredPartial, Nothing>? =
        when (intent) {
            StoredIntent.Load, StoredIntent.Retry -> Output.Partial(StoredPartial.Failed(ScreenError.Unexpected))

            // Whatever the export failed with, the screen leaves "Exporting" and says that it did not finish.
            StoredIntent.Export -> Output.Partial(StoredPartial.ExportFailed)

            is StoredIntent.DismissNotice, StoredIntent.Back -> null
        }

    /** The counts as they come, each `Loaded`, a failure `Failed`, after [first]. */
    private fun load(first: StoredPartial? = null): Flow<Output<StoredPartial, Nothing>> = flow {
        if (first != null) emit(Output.Partial(first))
        emit(Output.Partial(StoredPartial.Loading))
        records.counts().map { outcome ->
            when (outcome) {
                is Outcome.Success -> StoredPartial.Loaded(outcome.value)
                is Outcome.Failure -> StoredPartial.Failed(outcome.error.toFailure())
            }
        }.collect { emit(Output.Partial(it)) }
    }

    /** The progress comes from the thread that reads, so it goes through a channel that keeps the newest only. */
    private fun export(): Flow<Output<StoredPartial, Nothing>> = channelFlow {
        send(Output.Partial(StoredPartial.ExportStarted))
        val read = Channel<ExportProgress>(Channel.CONFLATED)
        val telling = launch {
            for (progress in read) send(Output.Partial(StoredPartial.ExportProgressed(progress)))
        }
        val end = endOfExport { read.trySend(it) }
        // No wait between the end and its telling: a toast is shown before anything can cancel it (MVI-11).
        val last = ended(end)
        telling.cancel()
        send(Output.Partial(last))
    }

    /** A cancellation that is not this screen's own, such as a dialog that was given up, is a failed export. */
    private suspend fun endOfExport(onProgress: (ExportProgress) -> Unit): ExportEnd = try {
        records.export(onProgress)
    } catch (_: CancellationException) {
        currentCoroutineContext().ensureActive()
        ExportEnd.NotSaved
    }

    private fun ended(end: ExportEnd): StoredPartial = when (end) {
        ExportEnd.Saved -> ended(Toast.Info(StoredMessage.ExportSaved))
        ExportEnd.GivenUp -> StoredPartial.ExportEnded
        ExportEnd.NoScreenLock -> ended(Toast.Error(PrivacyMessage.NoScreenLock))
        ExportEnd.LockNotAvailable -> ended(Toast.Error(PrivacyMessage.LockNotAvailable))
        ExportEnd.NotSaved -> StoredPartial.ExportFailed
    }

    private fun ended(toast: Toast): StoredPartial {
        toasts.show(toast)
        return StoredPartial.ExportEnded
    }
}

/** Every store error means the counts did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toFailure(): StoredFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        StoredFailure.DidNotLoad
}

/**
 * How each intent runs (MVI-12): a new load ends the running one's subscription and takes its place; one export runs at
 * a time, and a tap meanwhile is ignored; taps in the same event navigate once.
 */
internal fun storedPolicy(intent: StoredIntent): IntentPolicy = when (intent) {
    StoredIntent.Load, StoredIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)

    StoredIntent.Export -> IntentPolicy.Once(EXPORT_KEY)

    // Concurrent: two dismissals in one frame are two removals, and none may be dropped.
    is StoredIntent.DismissNotice -> IntentPolicy.Concurrent

    StoredIntent.Back -> IntentPolicy.Once(NAVIGATE_KEY)
}
