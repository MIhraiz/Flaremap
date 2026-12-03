package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.demo.api.DemoNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val OPEN_KEY = "open"
private const val DISMISS_KEY = "dismiss"
private const val OPEN_ITEM_KEY = "openItem"

/**
 * Observes the sample items and opens a detail through [navigation] (NAV-03); it never writes State (MVI-07). `Load`
 * and `Retry` collect the source's stream until a newer one replaces them, so a removed item leaves the list without a
 * reload (ADR 0010, L11). `ObserveOpenItem` follows the open detail from [navigation] (ADR 0010, decision 1).
 */
internal class DemoListProcessor(private val source: DemoItemSource, private val navigation: DemoNavigation) :
    Processor<DemoListIntent, DemoListState, DemoListPartial, Nothing> {
    override fun process(intent: DemoListIntent, state: () -> DemoListState): Flow<Output<DemoListPartial, Nothing>> =
        flow {
            when (intent) {
                DemoListIntent.Load, DemoListIntent.Retry -> {
                    // `Retry` is the notices' action too, so it clears the notice first; the start `Load` has none.
                    if (intent == DemoListIntent.Retry) emit(Output.Partial(DemoListPartial.NoticeCleared))
                    emit(Output.Partial(DemoListPartial.Loading))
                    source.items().collect { items ->
                        val partial = when (items) {
                            is Outcome.Success -> DemoListPartial.Loaded(items.value)
                            is Outcome.Failure -> DemoListPartial.Failed(items.error.toListFailure())
                        }
                        emit(Output.Partial(partial))
                    }
                }

                // The list as it is now, not as it was when the item was tapped (MVI-09).
                is DemoListIntent.Open -> if (state().items.any { it.id == intent.id }) {
                    navigation.openDetail(intent.id)
                } else {
                    emit(Output.Partial(DemoListPartial.ItemGone))
                }

                DemoListIntent.DismissNotice -> emit(Output.Partial(DemoListPartial.NoticeCleared))

                DemoListIntent.ObserveOpenItem ->
                    navigation.openItemId.collect { emit(Output.Partial(DemoListPartial.OpenItemChanged(it))) }
            }
        }

    override fun failureOutput(intent: DemoListIntent, failure: Throwable): Output<DemoListPartial, Nothing>? =
        when (intent) {
            DemoListIntent.Load, DemoListIntent.Retry -> Output.Partial(DemoListPartial.Failed(ScreenError.Unexpected))
            is DemoListIntent.Open, DemoListIntent.DismissNotice, DemoListIntent.ObserveOpenItem -> null
        }
}

/** Every error of the source means the items did not load (E1); a new error kind must be placed here (UI-16). */
private fun AppError.toListFailure(): DemoListFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        DemoListFailure.DidNotLoad
}

/** How each list intent runs (MVI-12): a new load ends the running one's subscription and takes its place, and a
 * second tap or dismissal in the same event does nothing more. The open item is observed once, for the Store's life. */
internal fun demoListPolicy(intent: DemoListIntent): IntentPolicy = when (intent) {
    DemoListIntent.Load, DemoListIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is DemoListIntent.Open -> IntentPolicy.Once(OPEN_KEY)
    DemoListIntent.DismissNotice -> IntentPolicy.Once(DISMISS_KEY)
    DemoListIntent.ObserveOpenItem -> IntentPolicy.Once(OPEN_ITEM_KEY)
}
