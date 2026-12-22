package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * MVI-05 and MVI-06 for onboarding's Reducer, as one table: every Partial in every kind of State, with what it changes
 * and nothing else. A stored metrics step with nothing to confirm is shown as the trackers step (S1011); once
 * leaving, a failure leaves the busy button as it is (S1012).
 */
class OnboardingReducerTest {
    private val sam = OnboardingAnswers(NameAnswer("Sam", Relation.CaredFor))
    private val loading = OnboardingState()
    private val content = OnboardingState(ScreenPhase.Content(), OnboardingStep.Trackers, showsMetrics = false)
    private val moving = content.copy(isMoving = true)
    private val leaving = moving.copy(isLeaving = true)
    private val failed = OnboardingState(phase = ScreenPhase.Error(OnboardingFailure.DidNotLoad))

    private val loaded = OnboardingPartial.Loaded(OnboardingStep.Metrics, showsMetrics = false, answers = sam)
    private val failure = OnboardingPartial.Failed(ScreenError.Unexpected)
    private val shownWorkDays = OnboardingPartial.Shown(OnboardingStep.WorkDays, showsMetrics = true)
    private val typed = OnboardingPartial.NameChanged("Noor")
    private val caredFor = OnboardingPartial.RelationChosen(Relation.CaredFor)

    private class Row(
        val name: String,
        val state: OnboardingState,
        val partial: OnboardingPartial,
        val expected: OnboardingState,
    )

    /** [state] showing the trackers step, as [loaded] shows it. */
    private fun trackersIn(state: OnboardingState) =
        state.copy(phase = ScreenPhase.Content(), step = OnboardingStep.Trackers, showsMetrics = false, answers = sam)

    private fun OnboardingState.withName(name: NameAnswer) = copy(answers = answers.copy(name = name))

    /** [state] showing the work days step, as [shownWorkDays] shows it, not busy. */
    private fun workDaysIn(state: OnboardingState) =
        state.copy(step = OnboardingStep.WorkDays, showsMetrics = true, isMoving = false)

    @Test
    fun everyPartialInEveryKindOfState() {
        val table = listOf(
            Row("loading", loading, OnboardingPartial.Loading, loading.copy(phase = ScreenPhase.Loading)),
            Row("loading", loading, loaded, trackersIn(loading)),
            Row("loading", loading, failure, loading.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
            Row("loading", loading, OnboardingPartial.Moving, loading.copy(isMoving = true)),
            Row("loading", loading, OnboardingPartial.MoveFailed, loading.copy(isMoving = false)),
            Row("loading", loading, shownWorkDays, workDaysIn(loading)),
            Row("loading", loading, OnboardingPartial.Leaving, loading.copy(isLeaving = true)),
            Row("loading", loading, typed, loading.withName(NameAnswer("Noor", Relation.Me))),
            Row("loading", loading, caredFor, loading.withName(NameAnswer("", Relation.CaredFor))),
            Row("content", content, OnboardingPartial.Loading, content.copy(phase = ScreenPhase.Loading)),
            Row("content", content, loaded, trackersIn(content)),
            Row("content", content, failure, content.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
            Row("content", content, OnboardingPartial.Moving, content.copy(isMoving = true)),
            Row("content", content, OnboardingPartial.MoveFailed, content.copy(isMoving = false)),
            Row("content", content, shownWorkDays, workDaysIn(content)),
            Row("content", content, OnboardingPartial.Leaving, content.copy(isLeaving = true)),
            Row("content", content, typed, content.withName(NameAnswer("Noor", Relation.Me))),
            Row("content", content, caredFor, content.withName(NameAnswer("", Relation.CaredFor))),
            Row("moving", moving, OnboardingPartial.Loading, moving.copy(phase = ScreenPhase.Loading)),
            Row("moving", moving, loaded, trackersIn(moving)),
            Row("moving", moving, failure, moving.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
            Row("moving", moving, OnboardingPartial.Moving, moving.copy(isMoving = true)),
            Row("moving", moving, OnboardingPartial.MoveFailed, moving.copy(isMoving = false)),
            Row("moving", moving, shownWorkDays, workDaysIn(moving)),
            Row("moving", moving, OnboardingPartial.Leaving, moving.copy(isLeaving = true)),
            Row("moving", moving, typed, moving.withName(NameAnswer("Noor", Relation.Me))),
            Row("moving", moving, caredFor, moving.withName(NameAnswer("", Relation.CaredFor))),
            Row("leaving", leaving, OnboardingPartial.Loading, leaving.copy(phase = ScreenPhase.Loading)),
            Row("leaving", leaving, loaded, trackersIn(leaving)),
            Row("leaving", leaving, failure, leaving.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
            Row("leaving", leaving, OnboardingPartial.Moving, leaving.copy(isMoving = true)),
            Row("leaving", leaving, OnboardingPartial.MoveFailed, leaving),
            Row("leaving", leaving, shownWorkDays, workDaysIn(leaving)),
            Row("leaving", leaving, OnboardingPartial.Leaving, leaving.copy(isLeaving = true)),
            Row("leaving", leaving, typed, leaving.withName(NameAnswer("Noor", Relation.Me))),
            Row("leaving", leaving, caredFor, leaving.withName(NameAnswer("", Relation.CaredFor))),
            Row("failed", failed, OnboardingPartial.Loading, failed.copy(phase = ScreenPhase.Loading)),
            Row("failed", failed, loaded, trackersIn(failed)),
            Row("failed", failed, failure, failed.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
            Row("failed", failed, OnboardingPartial.Moving, failed.copy(isMoving = true)),
            Row("failed", failed, OnboardingPartial.MoveFailed, failed.copy(isMoving = false)),
            Row("failed", failed, shownWorkDays, workDaysIn(failed)),
            Row("failed", failed, OnboardingPartial.Leaving, failed.copy(isLeaving = true)),
            Row("failed", failed, typed, failed.withName(NameAnswer("Noor", Relation.Me))),
            Row("failed", failed, caredFor, failed.withName(NameAnswer("", Relation.CaredFor))),
        )

        assertEquals(45, table.size)
        table.forEach { row ->
            val reduced = OnboardingReducer.reduce(row.state, row.partial)
            assertEquals(row.expected, reduced, "${row.partial} in ${row.name}")
        }
    }
}
