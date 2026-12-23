package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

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
    private val eczemaTicked = OnboardingPartial.IllnessTicked("eczema", ticked = true)
    private val otherTicked = OnboardingPartial.OtherTicked(ticked = true)
    private val otherNamed = OnboardingPartial.OtherNameChanged("Sinus pain")
    private val itchOptional = OnboardingPartial.RequiredChanged("itch", required = false)
    private val stressOn = OnboardingPartial.TrackerTicked(TrackerKey.Stress, ticked = true)
    private val mondayOn = OnboardingPartial.DayTicked(Weekday.Monday, ticked = true)
    private val ninePm = OnboardingPartial.ReminderTimeChanged(21 * 60)
    private val eczemaStored =
        Illness("e", "p", "Eczema", Accent.Olive, IdentityShape.Square, "eczema", 0, null, Instant.DISTANT_PAST)
    private val eczemaKept = OnboardingPartial.IllnessesKept(listOf(eczemaStored))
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

    private fun OnboardingState.withIllnesses(illnesses: IllnessesAnswer) =
        copy(answers = answers.copy(illnesses = illnesses))

    private fun OnboardingState.withMetrics(metrics: MetricsAnswer) = copy(answers = answers.copy(metrics = metrics))

    private fun OnboardingState.withTrackers(trackers: TrackersAnswer) =
        copy(answers = answers.copy(trackers = trackers))

    private fun OnboardingState.withWorkDays(days: WorkDaysAnswer) = copy(answers = answers.copy(workDays = days))

    private fun OnboardingState.withReminder(minuteOfDay: Int) =
        copy(answers = answers.copy(reminder = ReminderAnswer(minuteOfDay)))

    /** [state] showing the work days step, as [shownWorkDays] shows it, not busy. */
    private fun workDaysIn(state: OnboardingState) =
        state.copy(step = OnboardingStep.WorkDays, showsMetrics = true, isMoving = false)

    /** Each Partial in each kind of State, with the State it must give. */
    private val table = listOf(
        Row("loading", loading, OnboardingPartial.Loading, loading.copy(phase = ScreenPhase.Loading)),
        Row("loading", loading, loaded, trackersIn(loading)),
        Row("loading", loading, failure, loading.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
        Row("loading", loading, OnboardingPartial.Moving, loading.copy(isMoving = true)),
        Row("loading", loading, OnboardingPartial.MoveFailed, loading.copy(isMoving = false)),
        Row("loading", loading, shownWorkDays, workDaysIn(loading)),
        Row("loading", loading, OnboardingPartial.Leaving, loading.copy(isLeaving = true)),
        Row("loading", loading, typed, loading.withName(NameAnswer("Noor", Relation.Me))),
        Row("loading", loading, caredFor, loading.withName(NameAnswer("", Relation.CaredFor))),
        Row("loading", loading, eczemaTicked, loading.withIllnesses(IllnessesAnswer(ticked = setOf("eczema")))),
        Row("loading", loading, otherTicked, loading.withIllnesses(IllnessesAnswer(otherTicked = true))),
        Row("loading", loading, otherNamed, loading.withIllnesses(IllnessesAnswer(otherName = "Sinus pain"))),
        Row("loading", loading, itchOptional, loading.withMetrics(MetricsAnswer(emptyList()))),
        Row("loading", loading, stressOn, loading.withTrackers(TrackersAnswer(ticked = setOf(TrackerKey.Stress)))),
        Row("loading", loading, mondayOn, loading.withWorkDays(WorkDaysAnswer(chosen = setOf(Weekday.Monday)))),
        Row("loading", loading, ninePm, loading.withReminder(21 * 60)),
        Row(
            "loading",
            loading,
            eczemaKept,
            loading.copy(isMoving = false).withIllnesses(IllnessesAnswer(ticked = setOf("eczema"))),
        ),
        Row("content", content, OnboardingPartial.Loading, content.copy(phase = ScreenPhase.Loading)),
        Row("content", content, loaded, trackersIn(content)),
        Row("content", content, failure, content.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
        Row("content", content, OnboardingPartial.Moving, content.copy(isMoving = true)),
        Row("content", content, OnboardingPartial.MoveFailed, content.copy(isMoving = false)),
        Row("content", content, shownWorkDays, workDaysIn(content)),
        Row("content", content, OnboardingPartial.Leaving, content.copy(isLeaving = true)),
        Row("content", content, typed, content.withName(NameAnswer("Noor", Relation.Me))),
        Row("content", content, caredFor, content.withName(NameAnswer("", Relation.CaredFor))),
        Row("content", content, eczemaTicked, content.withIllnesses(IllnessesAnswer(ticked = setOf("eczema")))),
        Row("content", content, otherTicked, content.withIllnesses(IllnessesAnswer(otherTicked = true))),
        Row("content", content, otherNamed, content.withIllnesses(IllnessesAnswer(otherName = "Sinus pain"))),
        Row("content", content, itchOptional, content.withMetrics(MetricsAnswer(emptyList()))),
        Row("content", content, stressOn, content.withTrackers(TrackersAnswer(ticked = setOf(TrackerKey.Stress)))),
        Row("content", content, mondayOn, content.withWorkDays(WorkDaysAnswer(chosen = setOf(Weekday.Monday)))),
        Row("content", content, ninePm, content.withReminder(21 * 60)),
        Row(
            "content",
            content,
            eczemaKept,
            content.copy(isMoving = false).withIllnesses(IllnessesAnswer(ticked = setOf("eczema"))),
        ),
        Row("moving", moving, OnboardingPartial.Loading, moving.copy(phase = ScreenPhase.Loading)),
        Row("moving", moving, loaded, trackersIn(moving)),
        Row("moving", moving, failure, moving.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
        Row("moving", moving, OnboardingPartial.Moving, moving.copy(isMoving = true)),
        Row("moving", moving, OnboardingPartial.MoveFailed, moving.copy(isMoving = false)),
        Row("moving", moving, shownWorkDays, workDaysIn(moving)),
        Row("moving", moving, OnboardingPartial.Leaving, moving.copy(isLeaving = true)),
        Row("moving", moving, typed, moving.withName(NameAnswer("Noor", Relation.Me))),
        Row("moving", moving, caredFor, moving.withName(NameAnswer("", Relation.CaredFor))),
        Row("moving", moving, eczemaTicked, moving.withIllnesses(IllnessesAnswer(ticked = setOf("eczema")))),
        Row("moving", moving, otherTicked, moving.withIllnesses(IllnessesAnswer(otherTicked = true))),
        Row("moving", moving, otherNamed, moving.withIllnesses(IllnessesAnswer(otherName = "Sinus pain"))),
        Row("moving", moving, itchOptional, moving.withMetrics(MetricsAnswer(emptyList()))),
        Row("moving", moving, stressOn, moving.withTrackers(TrackersAnswer(ticked = setOf(TrackerKey.Stress)))),
        Row("moving", moving, mondayOn, moving.withWorkDays(WorkDaysAnswer(chosen = setOf(Weekday.Monday)))),
        Row("moving", moving, ninePm, moving.withReminder(21 * 60)),
        Row(
            "moving",
            moving,
            eczemaKept,
            moving.copy(isMoving = false).withIllnesses(IllnessesAnswer(ticked = setOf("eczema"))),
        ),
        Row("leaving", leaving, OnboardingPartial.Loading, leaving.copy(phase = ScreenPhase.Loading)),
        Row("leaving", leaving, loaded, trackersIn(leaving)),
        Row("leaving", leaving, failure, leaving.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
        Row("leaving", leaving, OnboardingPartial.Moving, leaving.copy(isMoving = true)),
        Row("leaving", leaving, OnboardingPartial.MoveFailed, leaving),
        Row("leaving", leaving, shownWorkDays, workDaysIn(leaving)),
        Row("leaving", leaving, OnboardingPartial.Leaving, leaving.copy(isLeaving = true)),
        Row("leaving", leaving, typed, leaving.withName(NameAnswer("Noor", Relation.Me))),
        Row("leaving", leaving, caredFor, leaving.withName(NameAnswer("", Relation.CaredFor))),
        Row("leaving", leaving, eczemaTicked, leaving.withIllnesses(IllnessesAnswer(ticked = setOf("eczema")))),
        Row("leaving", leaving, otherTicked, leaving.withIllnesses(IllnessesAnswer(otherTicked = true))),
        Row("leaving", leaving, otherNamed, leaving.withIllnesses(IllnessesAnswer(otherName = "Sinus pain"))),
        Row("leaving", leaving, itchOptional, leaving.withMetrics(MetricsAnswer(emptyList()))),
        Row("leaving", leaving, stressOn, leaving.withTrackers(TrackersAnswer(ticked = setOf(TrackerKey.Stress)))),
        Row("leaving", leaving, mondayOn, leaving.withWorkDays(WorkDaysAnswer(chosen = setOf(Weekday.Monday)))),
        Row("leaving", leaving, ninePm, leaving.withReminder(21 * 60)),
        Row("leaving", leaving, eczemaKept, leaving.withIllnesses(IllnessesAnswer(ticked = setOf("eczema")))),
        Row("failed", failed, OnboardingPartial.Loading, failed.copy(phase = ScreenPhase.Loading)),
        Row("failed", failed, loaded, trackersIn(failed)),
        Row("failed", failed, failure, failed.copy(phase = ScreenPhase.Error(ScreenError.Unexpected))),
        Row("failed", failed, OnboardingPartial.Moving, failed.copy(isMoving = true)),
        Row("failed", failed, OnboardingPartial.MoveFailed, failed.copy(isMoving = false)),
        Row("failed", failed, shownWorkDays, workDaysIn(failed)),
        Row("failed", failed, OnboardingPartial.Leaving, failed.copy(isLeaving = true)),
        Row("failed", failed, typed, failed.withName(NameAnswer("Noor", Relation.Me))),
        Row("failed", failed, caredFor, failed.withName(NameAnswer("", Relation.CaredFor))),
        Row("failed", failed, eczemaTicked, failed.withIllnesses(IllnessesAnswer(ticked = setOf("eczema")))),
        Row("failed", failed, otherTicked, failed.withIllnesses(IllnessesAnswer(otherTicked = true))),
        Row("failed", failed, otherNamed, failed.withIllnesses(IllnessesAnswer(otherName = "Sinus pain"))),
        Row("failed", failed, itchOptional, failed.withMetrics(MetricsAnswer(emptyList()))),
        Row("failed", failed, stressOn, failed.withTrackers(TrackersAnswer(ticked = setOf(TrackerKey.Stress)))),
        Row("failed", failed, mondayOn, failed.withWorkDays(WorkDaysAnswer(chosen = setOf(Weekday.Monday)))),
        Row("failed", failed, ninePm, failed.withReminder(21 * 60)),
        Row(
            "failed",
            failed,
            eczemaKept,
            failed.copy(isMoving = false).withIllnesses(IllnessesAnswer(ticked = setOf("eczema"))),
        ),
    )

    @Test
    fun everyPartialInEveryKindOfState() {
        assertEquals(85, table.size)
        table.forEach { row ->
            val reduced = OnboardingReducer.reduce(row.state, row.partial)
            assertEquals(row.expected, reduced, "${row.partial} in ${row.name}")
        }
    }

    /** "Required" changes only that metric; a Shown with answers replaces them, one without keeps them. */
    @Test
    fun aSwitchChangesItsMetricAndShownCanReplaceTheAnswers() {
        val illness =
            Illness("e", "p", "Eczema", Accent.Olive, IdentityShape.Square, "eczema", 0, null, Instant.DISTANT_PAST)
        val itch = Metric("itch", "e", MetricType.Scale, "Itch", true, MetricDirection.Lower, null, 0, null, null)
        val sore = itch.copy(id = "sore", name = "Soreness")
        val metrics = content.withMetrics(MetricsAnswer(listOf(MetricGroup(illness, listOf(itch, sore)))))

        val reduced = OnboardingReducer.reduce(metrics, itchOptional)

        assertEquals(listOf(false, true), reduced.answers.metrics.groups.single().metrics.map { it.required })
        val replaced = OnboardingPartial.Shown(OnboardingStep.Metrics, showsMetrics = true, answers = sam)
        assertEquals(sam, OnboardingReducer.reduce(metrics, replaced).answers)
        assertEquals(metrics.answers, OnboardingReducer.reduce(metrics, shownWorkDays).answers)
    }
}
