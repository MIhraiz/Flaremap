package com.raddware.flaremap.feature.illnesses.impl.templates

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
private const val LEAVE_KEY = "leave"
private const val DISMISS_KEY = "dismiss"

/**
 * Observes the templates and goes where the user asks through [navigation] (NAV-03); it never writes State (MVI-07).
 * `Load` and `Retry` collect the templates until a newer one replaces them, so the names follow the app language. The
 * screen writes nothing, so no input can be lost here (MVI-02, UI-12).
 */
internal class TemplatesProcessor(private val source: TemplatesSource, private val navigation: IllnessesNavigation) :
    Processor<TemplatesIntent, TemplatesState, TemplatesPartial, Nothing> {
    override fun process(
        intent: TemplatesIntent,
        state: () -> TemplatesState,
    ): Flow<Output<TemplatesPartial, Nothing>> = flow {
        when (intent) {
            TemplatesIntent.Load, TemplatesIntent.Retry -> {
                // `Retry` is the notice's action too, so it clears the notice first; the start `Load` has none.
                if (intent == TemplatesIntent.Retry) emit(Output.Partial(TemplatesPartial.NoticeCleared))
                emit(Output.Partial(TemplatesPartial.Loading))
                source.templates().collect { templates ->
                    val partial = when (templates) {
                        is Outcome.Success -> TemplatesPartial.Loaded(templates.value)
                        is Outcome.Failure -> TemplatesPartial.Failed(templates.error.toFailure())
                    }
                    emit(Output.Partial(partial))
                }
            }

            is TemplatesIntent.Pick -> navigation.addIllnessFromTemplate(intent.key)

            TemplatesIntent.Blank -> navigation.addBlankIllness()

            TemplatesIntent.Close -> navigation.closeTemplates()

            TemplatesIntent.DismissNotice -> emit(Output.Partial(TemplatesPartial.NoticeCleared))
        }
    }

    override fun failureOutput(intent: TemplatesIntent, failure: Throwable): Output<TemplatesPartial, Nothing>? =
        when (intent) {
            TemplatesIntent.Load, TemplatesIntent.Retry ->
                Output.Partial(TemplatesPartial.Failed(ScreenError.Unexpected))

            is TemplatesIntent.Pick,
            TemplatesIntent.Blank,
            TemplatesIntent.Close,
            TemplatesIntent.DismissNotice,
            -> null
        }
}

/** Every error of the templates means they did not load; a new error kind must be placed here (UI-16). */
private fun AppError.toFailure(): TemplatesFailure = when (this) {
    AppError.NotFound, AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        TemplatesFailure.DidNotLoad
}

/**
 * How each intent runs (MVI-12): a new load ends the running one's subscription and takes its place; a choice and Close
 * share one key, so two taps, or a tap and Close, in the same event do one thing only.
 */
internal fun templatesPolicy(intent: TemplatesIntent): IntentPolicy = when (intent) {
    TemplatesIntent.Load, TemplatesIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is TemplatesIntent.Pick, TemplatesIntent.Blank, TemplatesIntent.Close -> IntentPolicy.Once(LEAVE_KEY)
    TemplatesIntent.DismissNotice -> IntentPolicy.Once(DISMISS_KEY)
}
