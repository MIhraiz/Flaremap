package com.raddware.flaremap.feature.treatments.impl.list

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.feature.treatments.api.TreatmentsNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val OPEN_KEY = "open"
private const val LOG_KEY = "log"
private const val ADD_KEY = "add"
private const val BACK_KEY = "back"
private const val DISMISS_KEY = "dismiss"
private const val OPEN_TREATMENT_KEY = "openTreatment"

/**
 * Observes the rows and goes where the user asks through [navigation] (NAV-03); it never writes State (MVI-07). `Load`
 * and `Retry` collect the rows until a newer one replaces them.
 */
internal class TreatmentsProcessor(
    private val source: TreatmentRowsSource,
    private val navigation: TreatmentsNavigation,
) : Processor<TreatmentsIntent, TreatmentsState, TreatmentsPartial, Nothing> {
    override fun process(
        intent: TreatmentsIntent,
        state: () -> TreatmentsState,
    ): Flow<Output<TreatmentsPartial, Nothing>> = flow {
        when (intent) {
            TreatmentsIntent.Load -> load()

            TreatmentsIntent.Retry -> {
                emit(Output.Partial(TreatmentsPartial.NoticeCleared))
                load()
            }

            // The list as it is now, not as it was when the row was tapped (MVI-09).
            is TreatmentsIntent.Open ->
                if (state().treatments.any { it.id == intent.id }) {
                    navigation.openTreatment(intent.id)
                } else {
                    emit(Output.Partial(TreatmentsPartial.TreatmentGone))
                }

            is TreatmentsIntent.LogUse -> {
                val row = state().treatments.firstOrNull { it.id == intent.id }
                when {
                    row == null -> emit(Output.Partial(TreatmentsPartial.TreatmentGone))
                    row.canLog -> navigation.openAsNeeded(row.id)
                    else -> emit(Output.Partial(TreatmentsPartial.TreatmentNotInUse))
                }
            }

            TreatmentsIntent.Add -> navigation.addTreatment()

            TreatmentsIntent.Back -> navigation.closeTreatments()

            TreatmentsIntent.DismissNotice -> emit(Output.Partial(TreatmentsPartial.NoticeCleared))

            TreatmentsIntent.ObserveOpenTreatment ->
                navigation.openTreatmentId.collect { emit(Output.Partial(TreatmentsPartial.OpenTreatmentChanged(it))) }
        }
    }

    private suspend fun FlowCollector<Output<TreatmentsPartial, Nothing>>.load() {
        emit(Output.Partial(TreatmentsPartial.Loading))
        source.rows().collect { rows ->
            val partial = when (rows) {
                is Outcome.Success -> TreatmentsPartial.Loaded(rows.value)
                is Outcome.Failure -> TreatmentsPartial.Failed(rows.error.toListFailure())
            }
            emit(Output.Partial(partial))
        }
    }

    override fun failureOutput(intent: TreatmentsIntent, failure: Throwable): Output<TreatmentsPartial, Nothing>? =
        when (intent) {
            TreatmentsIntent.Load, TreatmentsIntent.Retry ->
                Output.Partial(TreatmentsPartial.Failed(ScreenError.Unexpected))

            is TreatmentsIntent.Open,
            is TreatmentsIntent.LogUse,
            TreatmentsIntent.Add,
            TreatmentsIntent.Back,
            TreatmentsIntent.DismissNotice,
            TreatmentsIntent.ObserveOpenTreatment,
            -> null
        }
}

/** Every error of the rows means the treatments did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toListFailure(): TreatmentsFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        TreatmentsFailure.DidNotLoad
}

/**
 * How each list intent runs (MVI-12): a new load takes the running one's place, and a second tap or dismissal in the
 * same event does nothing more. The open treatment is observed once, for the Store's life.
 */
internal fun treatmentsPolicy(intent: TreatmentsIntent): IntentPolicy = when (intent) {
    TreatmentsIntent.Load, TreatmentsIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is TreatmentsIntent.Open -> IntentPolicy.Once(OPEN_KEY)
    is TreatmentsIntent.LogUse -> IntentPolicy.Once(LOG_KEY)
    TreatmentsIntent.Add -> IntentPolicy.Once(ADD_KEY)
    TreatmentsIntent.Back -> IntentPolicy.Once(BACK_KEY)
    TreatmentsIntent.DismissNotice -> IntentPolicy.Once(DISMISS_KEY)
    TreatmentsIntent.ObserveOpenTreatment -> IntentPolicy.Once(OPEN_TREATMENT_KEY)
}
