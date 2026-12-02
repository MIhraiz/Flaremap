package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.demodetail.api.DemoDetailNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val BACK_KEY = "back"

/** Loads the State's item and leaves through [navigation] (NAV-03); it never writes State (MVI-07). */
internal class DemoDetailProcessor(
    private val source: DemoDetailSource,
    private val navigation: DemoDetailNavigation,
) : Processor<DemoDetailIntent, DemoDetailState, DemoDetailPartial, DemoDetailEffect> {
    override fun process(
        intent: DemoDetailIntent,
        state: () -> DemoDetailState,
    ): Flow<Output<DemoDetailPartial, DemoDetailEffect>> = flow {
        when (intent) {
            DemoDetailIntent.Load, DemoDetailIntent.Retry -> {
                emit(Output.Partial(DemoDetailPartial.Loading))
                // The id from State, read when it is needed (MVI-09).
                val partial = when (val detail = source.detail(state().itemId)) {
                    is Outcome.Success -> detail.value?.let { DemoDetailPartial.Loaded(it) }
                        ?: DemoDetailPartial.NotFound

                    is Outcome.Failure -> DemoDetailPartial.Failed(ScreenError.Unexpected)
                }
                // A detail already shown stays (MVI-02); the failure is told in an effect, safe to lose (MVI-10).
                val shown = state().detail != null
                emit(Output.Partial(partial))
                if (shown && partial is DemoDetailPartial.Failed) emit(Output.Effect(DemoDetailEffect.LoadFailed))
            }

            DemoDetailIntent.Back -> navigation.back()
        }
    }

    override fun failureOutput(
        intent: DemoDetailIntent,
        failure: Throwable,
    ): Output<DemoDetailPartial, DemoDetailEffect>? = when (intent) {
        DemoDetailIntent.Load, DemoDetailIntent.Retry ->
            Output.Partial(DemoDetailPartial.Failed(ScreenError.Unexpected))

        DemoDetailIntent.Back -> null
    }
}

/** How each detail intent runs (MVI-12): a new load replaces a running one, and a second back in the same event
 * does nothing more. */
internal fun demoDetailPolicy(intent: DemoDetailIntent): IntentPolicy = when (intent) {
    DemoDetailIntent.Load, DemoDetailIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    DemoDetailIntent.Back -> IntentPolicy.Once(BACK_KEY)
}
