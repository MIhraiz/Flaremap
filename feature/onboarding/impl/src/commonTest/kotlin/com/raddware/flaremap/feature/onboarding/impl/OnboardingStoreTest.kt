package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakeMetricRepository
import com.raddware.flaremap.core.testing.FakeOnboardingProgress
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.StoreHarness
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)

/** Onboarding's Processor, Reducer and policy on a real Store (StoreHarness), with the data fakes (ADR 0014). */
open class OnboardingStoreTest {
    internal val people = FakePersonRepository()
    internal val settings = FakeSettingsStore()
    internal val progress = FakeOnboardingProgress(people, settings)
    internal val illnesses = FakeIllnessRepository(people = people)
    internal val metrics = FakeMetricRepository(illnesses)
    internal val logger = RecordingLogger()
    internal val navigation = FakeOnboardingNavigation()
    internal val toaster = RecordingToaster()
    internal val toasts = OnboardingToasts(toaster)

    internal val activePerson = FakeActivePerson(people)

    internal fun processor() = OnboardingProcessor(
        OnboardingWork(progress, activePerson, illnesses, metrics, logger),
        OnboardingStepWorks(NameStepWork(people, activePerson)),
        navigation,
        toasts,
    )

    internal fun TestScope.harness() = StoreHarness(
        this,
        OnboardingState(),
        StoreLogic(
            processor(),
            OnboardingReducer,
            ::onboardingPolicy,
        ),
        startIntents = listOf<OnboardingIntent>(OnboardingIntent.Load),
    )

    internal suspend fun sam(): Person {
        val made = people.create(PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me))
        return assertIs<Outcome.Success<Person>>(made).value
    }

    /** A person stopped at [step]. */
    internal suspend fun stoppedAt(step: OnboardingStep): Person {
        val person = sam()
        assertEquals(Outcome.Success(Unit), progress.moveTo(step))
        return person
    }

    internal suspend fun illness(person: Person, withMetric: Boolean) {
        val details = IllnessDetails(if (withMetric) "Eczema" else "Sinusitis", Accent.Olive, IdentityShape.Square)
        illnesses.create(person.id, details, metrics = if (withMetric) listOf(ITCH) else emptyList())
    }

    /** Where the app would start now, which names the stored step. */
    internal suspend fun stored(): StartPoint =
        assertIs<Outcome.Success<StartPoint>>(progress.observeStart().first()).value

    /** [step] shown with what is stored for each step. */
    internal fun shown(step: OnboardingStep, showsMetrics: Boolean = false) = OnboardingState(
        phase = ScreenPhase.Content(),
        step = step,
        showsMetrics = showsMetrics,
        answers = OnboardingAnswers(
            name = people.people.firstOrNull()?.let { NameAnswer(it.name, it.relation) } ?: NameAnswer(),
        ),
    )
}
