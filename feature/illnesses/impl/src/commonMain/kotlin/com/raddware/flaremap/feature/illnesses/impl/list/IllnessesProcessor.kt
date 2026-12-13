package com.raddware.flaremap.feature.illnesses.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val OPEN_KEY = "open"
private const val ADD_KEY = "add"
private const val DISMISS_KEY = "dismiss"
private const val CLOSE_DAY_KEY = "closeDay"
private const val OPEN_ILLNESS_KEY = "openIllness"

/**
 * Observes the rows and goes where the user asks through [navigation] (NAV-03); it never writes State (MVI-07). `Load`
 * and `Retry` collect the rows until a newer one replaces them, so a removed or archived illness moves by itself (ADR
 * 0010, L11). `ObserveOpenIllness` follows the open detail from [navigation] (ADR 0010, decision 1).
 */
internal class IllnessesProcessor(private val source: IllnessRowsSource, private val navigation: IllnessesNavigation) :
    Processor<IllnessesIntent, IllnessesState, IllnessesPartial, Nothing> {
    override fun process(
        intent: IllnessesIntent,
        state: () -> IllnessesState,
    ): Flow<Output<IllnessesPartial, Nothing>> = flow {
        when (intent) {
            IllnessesIntent.Load, IllnessesIntent.Retry -> {
                // `Retry` is the notices' action too, so it clears the notice first; the start `Load` has none.
                if (intent == IllnessesIntent.Retry) emit(Output.Partial(IllnessesPartial.NoticeCleared))
                emit(Output.Partial(IllnessesPartial.Loading))
                source.rows().collect { rows ->
                    val partial = when (rows) {
                        is Outcome.Success -> IllnessesPartial.Loaded(
                            rows.value.active,
                            rows.value.archived,
                            rows.value.day,
                        )

                        is Outcome.Failure -> IllnessesPartial.Failed(rows.error.toListFailure())
                    }
                    emit(Output.Partial(partial))
                }
            }

            // The list as it is now, not as it was when the row was tapped (MVI-09).
            is IllnessesIntent.Open -> {
                val now = state()
                when {
                    now.active.any { it.id == intent.id } -> navigation.openIllness(intent.id)
                    now.archived.any { it.id == intent.id } -> navigation.openArchived(intent.id)
                    else -> emit(Output.Partial(IllnessesPartial.IllnessGone))
                }
            }

            IllnessesIntent.Add -> navigation.addIllness()

            IllnessesIntent.DismissNotice -> emit(Output.Partial(IllnessesPartial.NoticeCleared))

            IllnessesIntent.CloseDayChanged -> emit(Output.Partial(IllnessesPartial.DayChangedClosed))

            IllnessesIntent.ObserveOpenIllness ->
                navigation.openIllnessId.collect { emit(Output.Partial(IllnessesPartial.OpenIllnessChanged(it))) }
        }
    }

    override fun failureOutput(intent: IllnessesIntent, failure: Throwable): Output<IllnessesPartial, Nothing>? =
        when (intent) {
            IllnessesIntent.Load, IllnessesIntent.Retry ->
                Output.Partial(IllnessesPartial.Failed(ScreenError.Unexpected))

            is IllnessesIntent.Open,
            IllnessesIntent.Add,
            IllnessesIntent.DismissNotice,
            IllnessesIntent.CloseDayChanged,
            IllnessesIntent.ObserveOpenIllness,
            -> null
        }
}

/** Every error of the rows means the illnesses did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toListFailure(): IllnessesFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        IllnessesFailure.DidNotLoad
}

/**
 * How each list intent runs (MVI-12): a new load ends the running one's subscription and takes its place, and a
 * second tap or dismissal in the same event does nothing more. The open illness is observed once, for the Store's
 * life.
 */
internal fun illnessesPolicy(intent: IllnessesIntent): IntentPolicy = when (intent) {
    IllnessesIntent.Load, IllnessesIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is IllnessesIntent.Open -> IntentPolicy.Once(OPEN_KEY)
    IllnessesIntent.Add -> IntentPolicy.Once(ADD_KEY)
    IllnessesIntent.DismissNotice -> IntentPolicy.Once(DISMISS_KEY)
    IllnessesIntent.CloseDayChanged -> IntentPolicy.Once(CLOSE_DAY_KEY)
    IllnessesIntent.ObserveOpenIllness -> IntentPolicy.Once(OPEN_ILLNESS_KEY)
}
