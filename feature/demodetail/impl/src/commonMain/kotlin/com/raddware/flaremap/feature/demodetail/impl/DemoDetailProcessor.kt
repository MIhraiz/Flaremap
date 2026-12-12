package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.common.AppError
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
private const val DISMISS_KEY = "dismiss"

/**
 * Observes the State's item, so it follows the app language, and leaves through [navigation] (NAV-03); it never
 * writes State (MVI-07).
 */
internal class DemoDetailProcessor(
    private val source: DemoDetailSource,
    private val navigation: DemoDetailNavigation,
) : Processor<DemoDetailIntent, DemoDetailState, DemoDetailPartial, Nothing> {
    override fun process(
        intent: DemoDetailIntent,
        state: () -> DemoDetailState,
    ): Flow<Output<DemoDetailPartial, Nothing>> = flow {
        when (intent) {
            DemoDetailIntent.Load, DemoDetailIntent.Retry -> {
                // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                if (intent == DemoDetailIntent.Retry) emit(Output.Partial(DemoDetailPartial.NoticeCleared))
                emit(Output.Partial(DemoDetailPartial.Loading))
                // The id from State, read when it is needed (MVI-09).
                source.detail(state().itemId).collect { detail ->
                    val partial = when (detail) {
                        is Outcome.Success -> detail.value?.let { DemoDetailPartial.Loaded(it) }
                            ?: DemoDetailPartial.Failed(DemoDetailFailure.Removed)

                        is Outcome.Failure -> DemoDetailPartial.Failed(detail.error.toDetailFailure())
                    }
                    emit(Output.Partial(partial))
                }
            }

            DemoDetailIntent.Back -> navigation.back()

            DemoDetailIntent.DismissNotice -> emit(Output.Partial(DemoDetailPartial.NoticeCleared))
        }
    }

    override fun failureOutput(intent: DemoDetailIntent, failure: Throwable): Output<DemoDetailPartial, Nothing>? =
        when (intent) {
            DemoDetailIntent.Load, DemoDetailIntent.Retry ->
                Output.Partial(DemoDetailPartial.Failed(ScreenError.Unexpected))

            DemoDetailIntent.Back, DemoDetailIntent.DismissNotice -> null
        }
}

/** A missing item was removed (E3); every other error of the source means the detail did not load (E2). A new error
 * kind must be placed here (UI-16). */
private fun AppError.toDetailFailure(): DemoDetailFailure = when (this) {
    AppError.NotFound -> DemoDetailFailure.Removed
    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected -> DemoDetailFailure.DidNotLoad
}

/** How each detail intent runs (MVI-12): a new load replaces a running one, and a second back or dismissal in the
 * same event does nothing more. */
internal fun demoDetailPolicy(intent: DemoDetailIntent): IntentPolicy = when (intent) {
    DemoDetailIntent.Load, DemoDetailIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    DemoDetailIntent.Back -> IntentPolicy.Once(BACK_KEY)
    DemoDetailIntent.DismissNotice -> IntentPolicy.Once(DISMISS_KEY)
}
