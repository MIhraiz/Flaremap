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

/**
 * Observes the sample items and opens a detail through [navigation] (NAV-03); it never writes State (MVI-07). `Load`
 * and `Retry` collect the source's stream until a newer one replaces them, so a removed item leaves the list without a
 * reload (ADR 0010, L11).
 */
internal class DemoListProcessor(private val source: DemoItemSource, private val navigation: DemoNavigation) :
    Processor<DemoListIntent, DemoListState, DemoListPartial, DemoListEffect> {
    override fun process(
        intent: DemoListIntent,
        state: () -> DemoListState,
    ): Flow<Output<DemoListPartial, DemoListEffect>> = flow {
        when (intent) {
            DemoListIntent.Load, DemoListIntent.Retry -> {
                emit(Output.Partial(DemoListPartial.Loading))
                source.items().collect { items ->
                    when (items) {
                        is Outcome.Success -> emit(Output.Partial(DemoListPartial.Loaded(items.value)))

                        is Outcome.Failure -> {
                            // Items already shown stay (MVI-02); the failure is told in an effect, safe to lose
                            // (MVI-10).
                            val shown = state().items.isNotEmpty()
                            emit(Output.Partial(DemoListPartial.Failed(items.error.toListFailure())))
                            if (shown) emit(Output.Effect(DemoListEffect.LoadFailed))
                        }
                    }
                }
            }

            // The list as it is now, not as it was when the item was tapped (MVI-09).
            is DemoListIntent.Open -> if (state().items.any { it.id == intent.id }) {
                navigation.openDetail(intent.id)
            } else {
                emit(Output.Effect(DemoListEffect.ItemGone))
            }
        }
    }

    override fun failureOutput(intent: DemoListIntent, failure: Throwable): Output<DemoListPartial, DemoListEffect>? =
        when (intent) {
            DemoListIntent.Load, DemoListIntent.Retry -> Output.Partial(DemoListPartial.Failed(ScreenError.Unexpected))
            is DemoListIntent.Open -> null
        }
}

/** Every error of the source means the items did not load (E1); a new error kind must be placed here (UI-16). */
private fun AppError.toListFailure(): DemoListFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        DemoListFailure.DidNotLoad
}

/** How each list intent runs (MVI-12): a new load ends the running one's subscription and takes its place, and a
 * second tap in the same event opens nothing more. */
internal fun demoListPolicy(intent: DemoListIntent): IntentPolicy = when (intent) {
    DemoListIntent.Load, DemoListIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is DemoListIntent.Open -> IntentPolicy.Once(OPEN_KEY)
}
