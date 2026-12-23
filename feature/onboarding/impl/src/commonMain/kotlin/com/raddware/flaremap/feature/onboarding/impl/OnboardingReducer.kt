package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * Onboarding's only State writer (MVI-05). Load shows the stored step, or the trackers step for a stored metrics step
 * with no metric to confirm ([OnboardingSteps.shown]). A step that did not store keeps the step and its input. An
 * answer changes only while no step is moving, so none is shown that came too late to be stored (S1251); the
 * reminder's time is the exception, because its boxes cannot be turned off and hold the time themselves (S1019).
 */
internal object OnboardingReducer : Reducer<OnboardingState, OnboardingPartial> {
    override fun reduce(state: OnboardingState, partial: OnboardingPartial): OnboardingState = when (partial) {
        OnboardingPartial.Loading -> state.copy(phase = ScreenPhase.Loading)

        is OnboardingPartial.Loaded -> state.copy(
            phase = ScreenPhase.Content(),
            step = OnboardingSteps.shown(partial.step, partial.showsMetrics),
            showsMetrics = partial.showsMetrics,
            answers = partial.answers,
        )

        is OnboardingPartial.Failed -> state.copy(phase = ScreenPhase.Error(partial.error))

        OnboardingPartial.Moving -> state.copy(isMoving = true)

        // Once leaving, the busy button stays: nothing can move any more.
        OnboardingPartial.MoveFailed -> if (state.isLeaving) state else state.copy(isMoving = false)

        is OnboardingPartial.IllnessesKept -> (if (state.isLeaving) state else state.copy(isMoving = false))
            .withAnswers { it.copy(illnesses = it.illnesses.withKept(partial.illnesses)) }

        is OnboardingPartial.Shown -> state.copy(
            step = partial.step,
            showsMetrics = partial.showsMetrics,
            isMoving = false,
            answers = partial.answers ?: state.answers,
        )

        // The busy button stays until the entry is gone.
        OnboardingPartial.Leaving -> state.copy(isLeaving = true)

        is OnboardingPartial.NameChanged -> state.withName { it.copy(name = partial.name) }

        is OnboardingPartial.RelationChosen -> state.withName { it.copy(relation = partial.relation) }

        is OnboardingPartial.IllnessTicked -> state.withIllnesses {
            it.copy(ticked = if (partial.ticked) it.ticked + partial.key else it.ticked - partial.key)
        }

        is OnboardingPartial.OtherTicked -> state.withIllnesses { it.copy(otherTicked = partial.ticked) }

        is OnboardingPartial.OtherNameChanged -> state.withIllnesses { it.copy(otherName = partial.name) }

        is OnboardingPartial.RequiredChanged -> state.withMetrics { group ->
            group.copy(
                metrics = group.metrics.map {
                    if (it.id == partial.metricId) it.copy(required = partial.required) else it
                },
            )
        }

        is OnboardingPartial.TrackerTicked -> state.answered {
            val ticked = it.trackers.ticked.toggled(partial.key, partial.ticked)
            it.copy(trackers = it.trackers.copy(ticked = ticked))
        }

        is OnboardingPartial.DayTicked -> state.answered {
            it.copy(workDays = it.workDays.copy(chosen = it.workDays.chosen.toggled(partial.day, partial.ticked)))
        }

        is OnboardingPartial.ReminderTimeChanged ->
            state.withAnswers { it.copy(reminder = ReminderAnswer(partial.minuteOfDay)) }
    }
}

private fun OnboardingState.withName(change: (NameAnswer) -> NameAnswer): OnboardingState =
    answered { it.copy(name = change(it.name)) }

/** This set with [item] in it when [isIn], without it otherwise. */
private fun <T> Set<T>.toggled(item: T, isIn: Boolean): Set<T> = if (isIn) this + item else this - item

/** This answer with [kept] ticked again: a template by its key, "Other" with its stored name. */
private fun IllnessesAnswer.withKept(kept: List<Illness>): IllnessesAnswer {
    val other = kept.firstOrNull { it.templateKey == null }
    return copy(
        ticked = ticked + kept.mapNotNull { it.templateKey },
        otherTicked = otherTicked || other != null,
        otherName = other?.name ?: otherName,
    )
}

private fun OnboardingState.withAnswers(change: (OnboardingAnswers) -> OnboardingAnswers): OnboardingState =
    copy(answers = change(answers))

/** This State with the person's [change] to an answer, only while no step is moving. */
private fun OnboardingState.answered(change: (OnboardingAnswers) -> OnboardingAnswers): OnboardingState =
    if (isMoving) this else withAnswers(change)

private fun OnboardingState.withIllnesses(change: (IllnessesAnswer) -> IllnessesAnswer): OnboardingState =
    answered { it.copy(illnesses = change(it.illnesses)) }

private fun OnboardingState.withMetrics(change: (MetricGroup) -> MetricGroup): OnboardingState =
    answered { it.copy(metrics = MetricsAnswer(it.metrics.groups.map(change))) }
