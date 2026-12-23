package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricAnswer
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricHandBack
import com.raddware.flaremap.feature.illnesses.impl.editor.MetricRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val FORM_KEY = "form"
private const val ANSWER_KEY = "answer"
private const val QUESTION_KEY = "question"
private const val LEAVE_KEY = "leave"

private typealias Emit = FlowCollector<Output<MetricEditorPartial, Nothing>>

/**
 * Fills the form from the illness editor's request [requestKey] and answers it through the [handBack] (S802, S807); it
 * never writes the database or State (MVI-07). A request that is gone, before or at the answer, is said in a dialog
 * whose every way out leaves (S855, S857). It leaves through [navigation] only (NAV-06).
 */
internal class MetricEditorProcessor(
    private val requestKey: String,
    private val handBack: MetricHandBack,
    private val navigation: IllnessesNavigation,
) : Processor<MetricEditorIntent, MetricEditorState, MetricEditorPartial, Nothing> {
    override fun process(
        intent: MetricEditorIntent,
        state: () -> MetricEditorState,
    ): Flow<Output<MetricEditorPartial, Nothing>> = flow {
        when (intent) {
            MetricEditorIntent.Load -> emit(
                handBack.request(requestKey)?.toLoaded()
                    ?: MetricEditorPartial.Failed(MetricEditorFailure.RequestLost),
            )

            is MetricEditorIntent.NameChanged -> emit(MetricEditorPartial.NameChanged(intent.name))

            is MetricEditorIntent.InputPending -> emit(MetricEditorPartial.InputPending(intent.isPending))

            is MetricEditorIntent.TypeChosen -> emit(MetricEditorPartial.TypeChosen(intent.type))

            is MetricEditorIntent.DirectionChosen -> emit(MetricEditorPartial.DirectionChosen(intent.direction))

            is MetricEditorIntent.UnitChanged -> emit(MetricEditorPartial.UnitChanged(intent.unit))

            is MetricEditorIntent.RequiredChanged -> emit(MetricEditorPartial.RequiredChanged(intent.required))

            MetricEditorIntent.Save -> save(state())

            MetricEditorIntent.AskRemove -> askRemove(state())

            MetricEditorIntent.ConfirmRemove ->
                if (state().question is MetricEditorQuestion.Remove) answer(MetricAnswer.Removed)

            is MetricEditorIntent.Back -> when (state().backAction(intent.pendingInput)) {
                MetricEditorBack.Ask -> emit(MetricEditorPartial.Asked(MetricEditorQuestion.Discard))
                MetricEditorBack.Leave -> leave()
            }

            MetricEditorIntent.Leave -> leave()

            MetricEditorIntent.DismissQuestion -> emit(MetricEditorPartial.QuestionDismissed)
        }
    }

    override fun failureOutput(intent: MetricEditorIntent, failure: Throwable): Output<MetricEditorPartial, Nothing>? =
        when (intent) {
            MetricEditorIntent.Load -> Output.Partial(MetricEditorPartial.Failed(ScreenError.Unexpected))

            is MetricEditorIntent.NameChanged,
            is MetricEditorIntent.InputPending,
            is MetricEditorIntent.TypeChosen,
            is MetricEditorIntent.DirectionChosen,
            is MetricEditorIntent.UnitChanged,
            is MetricEditorIntent.RequiredChanged,
            MetricEditorIntent.Save,
            MetricEditorIntent.AskRemove,
            MetricEditorIntent.ConfirmRemove,
            is MetricEditorIntent.Back,
            MetricEditorIntent.Leave,
            MetricEditorIntent.DismissQuestion,
            -> null
        }

    private suspend fun Emit.emit(partial: MetricEditorPartial) = emit(Output.Partial(partial))

    /**
     * Leaves with nothing more to lose or to edit: under another screen it leaves only once that one closes, and
     * nothing typed in the meantime would then be dropped unasked (ADR 0004, amendment of 2026-12-22).
     */
    private suspend fun Emit.leave() {
        emit(MetricEditorPartial.Finished)
        navigation.closeMetric(requestKey)
    }

    /** Save is disabled while there is no answer to give; this guards the hand-back all the same. */
    private suspend fun Emit.save(current: MetricEditorState) {
        val details = current.answer
        if (current.phase is ScreenPhase.Content && !current.finished && details != null) {
            answer(MetricAnswer.Edited(details))
        }
    }

    private suspend fun Emit.askRemove(current: MetricEditorState) {
        if (current.phase is ScreenPhase.Content && !current.finished && current.canRemove) {
            val question = MetricEditorQuestion.Remove(current.loaded.name, saved = current.stored != null)
            emit(MetricEditorPartial.Asked(question))
        }
    }

    /**
     * Gives [answer] to the draft and leaves, or says the request is lost. The editor is finished before it leaves,
     * because the draft takes the answer at once, and a second Save would then find its request gone.
     */
    private suspend fun Emit.answer(answer: MetricAnswer) {
        if (handBack.handBack(requestKey, answer)) {
            emit(MetricEditorPartial.Finished)
            navigation.closeMetric(requestKey)
        } else {
            emit(MetricEditorPartial.Asked(MetricEditorQuestion.RequestLost))
        }
    }
}

/** What the form is filled with for this request: its metric, or a new one's defaults (S853). */
private fun MetricRequest.toLoaded(): MetricEditorPartial = MetricEditorPartial.Loaded(
    form = details?.toForm() ?: MetricForm(),
    isNew = details == null,
    stored = stored,
    otherNames = otherNames,
)

/** These details in the fields; a type with no direction leaves the first one chosen for a switch of type. */
private fun MetricDetails.toForm(): MetricForm = MetricForm(
    type = type,
    name = name,
    required = required,
    direction = if (direction == MetricDirection.None) MetricDirection.Lower else direction,
    unit = unit.orEmpty(),
)

/**
 * How each intent runs (MVI-12): the form is filled once; field changes apply in the order they were made; Save and
 * Remove share one key, so only one answer is given; the questions apply in order; and leaving runs once.
 */
internal fun metricEditorPolicy(intent: MetricEditorIntent): IntentPolicy = when (intent) {
    MetricEditorIntent.Load -> IntentPolicy.Latest(LOAD_KEY)

    is MetricEditorIntent.NameChanged,
    is MetricEditorIntent.TypeChosen,
    is MetricEditorIntent.DirectionChosen,
    is MetricEditorIntent.UnitChanged,
    is MetricEditorIntent.RequiredChanged,
    -> IntentPolicy.Ordered(FORM_KEY)

    is MetricEditorIntent.InputPending -> IntentPolicy.Concurrent

    MetricEditorIntent.Save, MetricEditorIntent.ConfirmRemove -> IntentPolicy.Once(ANSWER_KEY)

    MetricEditorIntent.AskRemove, MetricEditorIntent.DismissQuestion -> IntentPolicy.Ordered(QUESTION_KEY)

    is MetricEditorIntent.Back, MetricEditorIntent.Leave -> IntentPolicy.Once(LEAVE_KEY)
}
