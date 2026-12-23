package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastAction
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.onboarding.api.OnboardingNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val STEP_KEY = "step"

private typealias Outputs = FlowCollector<Output<OnboardingPartial, Nothing>>

/**
 * Reads where onboarding is, stores each step and leaves through [navigation] (ADR 0014, decisions 2 to 4); it never
 * writes State (MVI-07). "Next" and "Skip" store the step's answer and then the step after it, and show that step only
 * once both are stored, so the step stored and the step shown never differ; a failure keeps the step and its input and
 * sends an Error toast with "Try again". Back shows the step before at once and stores it after; a failure there is
 * logged, and costs a resume one step later.
 */
internal class OnboardingProcessor(
    private val work: OnboardingWork,
    private val steps: OnboardingStepWorks,
    private val navigation: OnboardingNavigation,
    private val toasts: OnboardingToasts,
) : Processor<OnboardingIntent, OnboardingState, OnboardingPartial, Nothing> {
    override fun process(
        intent: OnboardingIntent,
        state: () -> OnboardingState,
    ): Flow<Output<OnboardingPartial, Nothing>> = flow {
        when (intent) {
            OnboardingIntent.Load, OnboardingIntent.Retry -> load()

            is OnboardingIntent.Next -> move(intent.from, skipping = false, state)

            is OnboardingIntent.Skip -> move(intent.from, skipping = true, state)

            is OnboardingIntent.Back -> back(intent.from, state)

            is OnboardingIntent.NameChanged -> emit(Output.Partial(OnboardingPartial.NameChanged(intent.name)))

            is OnboardingIntent.RelationChosen ->
                emit(Output.Partial(OnboardingPartial.RelationChosen(intent.relation)))

            is OnboardingIntent.IllnessTicked ->
                emit(Output.Partial(OnboardingPartial.IllnessTicked(intent.key, intent.ticked)))

            is OnboardingIntent.OtherTicked -> emit(Output.Partial(OnboardingPartial.OtherTicked(intent.ticked)))

            is OnboardingIntent.OtherNameChanged -> emit(
                Output.Partial(OnboardingPartial.OtherNameChanged(intent.name)),
            )

            is OnboardingIntent.RequiredChanged ->
                emit(Output.Partial(OnboardingPartial.RequiredChanged(intent.metricId, intent.required)))

            is OnboardingIntent.TrackerTicked ->
                emit(Output.Partial(OnboardingPartial.TrackerTicked(intent.key, intent.ticked)))

            is OnboardingIntent.DayTicked -> emit(
                Output.Partial(OnboardingPartial.DayTicked(intent.day, intent.ticked)),
            )

            is OnboardingIntent.ReminderTimeChanged ->
                emit(Output.Partial(OnboardingPartial.ReminderTimeChanged(intent.minuteOfDay)))
        }
    }

    override fun failureOutput(intent: OnboardingIntent, failure: Throwable): Output<OnboardingPartial, Nothing>? =
        when (intent) {
            OnboardingIntent.Load, OnboardingIntent.Retry ->
                Output.Partial(OnboardingPartial.Failed(ScreenError.Unexpected))

            // The same toast as a failed write: the step stays, and "Try again" sends the intent again.
            is OnboardingIntent.Next, is OnboardingIntent.Skip -> {
                toasts.show(didNotSaveToast(intent))
                Output.Partial(OnboardingPartial.MoveFailed)
            }

            is OnboardingIntent.Back, is OnboardingInput -> null
        }

    /**
     * The first start only (ADR 0014, decision 3). `App` means onboarding was finished and only the leave is missing,
     * as when the Store ended between `finish()` and the leave: it leaves to the start destination and opens nothing.
     */
    private suspend fun Outputs.load() {
        emit(Output.Partial(OnboardingPartial.Loading))
        val partial = when (val start = work.start()) {
            is Outcome.Failure -> OnboardingPartial.Failed(OnboardingFailure.DidNotLoad)

            is Outcome.Success -> when (val point = start.value) {
                StartPoint.App -> OnboardingPartial.Leaving
                is StartPoint.Onboarding -> loaded(point.resumeAt)
            }
        }
        emit(Output.Partial(partial))
        if (partial == OnboardingPartial.Leaving) navigation.finish()
    }

    /** The stored [step] with what every step has stored, or the load failure. */
    private suspend fun loaded(step: OnboardingStep): OnboardingPartial = when (val answers = steps.read()) {
        is Outcome.Failure -> OnboardingPartial.Failed(OnboardingFailure.DidNotLoad)
        is Outcome.Success -> OnboardingPartial.Loaded(step, answers.value.metrics.hasAny, answers.value)
    }

    /**
     * "Next" or "Skip" on [from]: the step's own writes, with the step after it stored through the marker it is
     * given. After the illnesses step the stored illnesses decide whether the metrics step follows (S927).
     */
    private suspend fun Outputs.move(from: OnboardingStep, skipping: Boolean, state: () -> OnboardingState) {
        // "Next" also needs the step's answer to be complete, as its button does (S912).
        if (!isShowing(from, state()) || (!skipping && !state().canGoNext)) return
        emit(Output.Partial(OnboardingPartial.Moving))
        val marker: suspend () -> Outcome<Reached> = { reach(from, state) }
        val step = steps.of(from)
        // A step can only end with what the marker returned, so it has moved exactly when this is a success.
        val moved = if (skipping) step.skip(marker) else step.next(state, marker)
        val to = (moved as? Outcome.Success)?.value
        when {
            to == null -> notMoved(
                from,
                skipping,
                refused = (moved as? Outcome.Failure)?.let { step.refused(it.error, state) },
            )

            // The stored "Other", read with every answer before onboarding was finished, opens in its editor (S907).
            to.step == null -> {
                emit(Output.Partial(OnboardingPartial.Leaving))
                navigation.finish(otherIllnessId = to.answers?.illnesses?.otherId)
            }

            else -> emit(Output.Partial(OnboardingPartial.Shown(to.step, to.showsMetrics, to.answers)))
        }
    }

    /**
     * A move from [from] that did not store. Illnesses that "Next" was refused to remove because records name them
     * ([refused]) are ticked again, and a toast says why, with no "Try again", which could not help (S982, S1091). Any
     * other failure keeps the step with "Try again".
     */
    private suspend fun Outputs.notMoved(from: OnboardingStep, skipping: Boolean, refused: List<Illness>?) {
        if (!skipping && !refused.isNullOrEmpty()) {
            emit(Output.Partial(OnboardingPartial.IllnessesKept(refused)))
            toasts.show(Toast.Warning(IllnessesKeptMessage(refused.map { it.name })))
        } else {
            emit(Output.Partial(OnboardingPartial.MoveFailed))
            toasts.show(didNotSaveToast(if (skipping) OnboardingIntent.Skip(from) else OnboardingIntent.Next(from)))
        }
    }

    /**
     * The marker of a move from [from]: the step after it stored, or the onboarding finished after the last. Every
     * answer but the name is read again as stored (S927, S1014), so the stored illnesses decide whether the metrics
     * step follows and what "Skip" left unsaved is not shown again.
     */
    private suspend fun reach(from: OnboardingStep, state: () -> OnboardingState): Outcome<Reached> =
        when (val read = steps.stored()) {
            is Outcome.Failure -> read

            is Outcome.Success -> {
                val answers = read.value.copy(name = state().answers.name)
                val showsMetrics = answers.metrics.hasAny
                val to = OnboardingSteps.after(from, showsMetrics)
                when (val stored = if (to == null) work.finish() else work.moveTo(to)) {
                    is Outcome.Failure -> stored
                    is Outcome.Success -> Outcome.Success(Reached(to, showsMetrics, answers))
                }
            }
        }

    /** Back on [from]: the step before is shown, then stored; Back writes nothing else (ADR 0014, decision 2). */
    private suspend fun Outputs.back(from: OnboardingStep, state: () -> OnboardingState) {
        val now = state()
        if (!isShowing(from, now)) return
        val to = OnboardingSteps.before(from, now.showsMetrics) ?: return
        emit(Output.Partial(OnboardingPartial.Shown(to, now.showsMetrics)))
        work.moveBackTo(to)
    }

    /** An intent made for [step] acts only while [step] is shown and onboarding is not leaving. */
    private fun isShowing(step: OnboardingStep, state: OnboardingState): Boolean =
        state.phase is ScreenPhase.Content && state.step == step && !state.isLeaving

    /** The Error toast of a step that did not store, whose "Try again" sends [retry]. */
    private fun didNotSaveToast(retry: OnboardingIntent): Toast = Toast.Error(
        message = OnboardingMessage.DidNotSave,
        action = ToastAction(OnboardingMessage.TryAgain, ToastActionIcon.Retry) { toasts.tryAgain(retry) },
    )

    /**
     * The step stored after a step's writes, `null` when onboarding was finished, with [showsMetrics] as read and the
     * [answers] read again, if they were.
     */
    private data class Reached(val step: OnboardingStep?, val showsMetrics: Boolean, val answers: OnboardingAnswers?)
}

/**
 * How each intent runs (MVI-12): Load and "Try again" replace a running load. "Next", "Skip" and Back share one key and
 * are dropped while one of them runs, so a double tap moves one step, a step is never left twice and two writes of the
 * marker never cross. Not `Ordered`: its results reach State a step later than the next intent's guard reads it, so a
 * Back queued behind a "Next" would go back from the step that "Next" had left (S1012).
 */
internal fun onboardingPolicy(intent: OnboardingIntent): IntentPolicy = when (intent) {
    OnboardingIntent.Load, OnboardingIntent.Retry -> IntentPolicy.Latest(LOAD_KEY)
    is OnboardingIntent.Next, is OnboardingIntent.Skip, is OnboardingIntent.Back -> IntentPolicy.Once(STEP_KEY)
    is OnboardingInput -> IntentPolicy.Concurrent
}
