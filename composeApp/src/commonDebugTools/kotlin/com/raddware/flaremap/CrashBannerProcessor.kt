package com.raddware.flaremap

import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val RECORDS_KEY = "records"
private const val DISMISS_KEY = "dismiss"
private const val OPEN_KEY = "open"
private const val CLOSE_KEY = "close"

/** Follows [feed] and turns the banner's intents into partials; it never writes State (MVI-07). */
internal class CrashBannerProcessor(private val feed: CrashFeed) :
    Processor<CrashBannerIntent, CrashBannerState, CrashBannerPartial, Nothing> {
    override fun process(
        intent: CrashBannerIntent,
        state: () -> CrashBannerState,
    ): Flow<Output<CrashBannerPartial, Nothing>> = flow {
        when (intent) {
            CrashBannerIntent.ObserveRecords ->
                feed.records.collect { emit(Output.Partial(CrashBannerPartial.RecordsChanged(it))) }

            CrashBannerIntent.Dismiss -> emit(Output.Partial(CrashBannerPartial.Dismissed))

            CrashBannerIntent.OpenRecord -> emit(Output.Partial(CrashBannerPartial.RecordOpened))

            CrashBannerIntent.CloseRecord -> emit(Output.Partial(CrashBannerPartial.RecordClosed))
        }
    }
}

/**
 * How each banner intent runs (MVI-12): the feed is observed once for the Store's life; a repeated tap in the same
 * event does nothing more.
 */
internal fun crashBannerPolicy(intent: CrashBannerIntent): IntentPolicy = when (intent) {
    CrashBannerIntent.ObserveRecords -> IntentPolicy.Once(RECORDS_KEY)
    CrashBannerIntent.Dismiss -> IntentPolicy.Once(DISMISS_KEY)
    CrashBannerIntent.OpenRecord -> IntentPolicy.Once(OPEN_KEY)
    CrashBannerIntent.CloseRecord -> IntentPolicy.Once(CLOSE_KEY)
}
