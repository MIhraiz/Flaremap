package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.Person
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.trackers.InputStyle
import com.raddware.flaremap.core.data.trackers.TrackerDefinition
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeActivePerson
import com.raddware.flaremap.core.testing.FakeEveningTimeRepository
import com.raddware.flaremap.core.testing.FakeFlareSettingsRepository
import com.raddware.flaremap.core.testing.FakeIllnessRecords
import com.raddware.flaremap.core.testing.FakeIllnessRepository
import com.raddware.flaremap.core.testing.FakeMetricRepository
import com.raddware.flaremap.core.testing.FakeOnboardingIllnesses
import com.raddware.flaremap.core.testing.FakeOnboardingProgress
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.FakeSleepData
import com.raddware.flaremap.core.testing.FakeTemplateRepository
import com.raddware.flaremap.core.testing.FakeTrackerDefinitionRepository
import com.raddware.flaremap.core.testing.FakeTrackerRepository
import com.raddware.flaremap.core.testing.FakeWorkDaysRepository
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.StoreHarness
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)
internal val SORENESS =
    MetricDetails(MetricType.Scale, "Soreness", required = false, MetricDirection.Lower, unit = null)
internal val ECZEMA = IllnessTemplate("eczema", "Eczema", draft = false, metrics = listOf(ITCH, SORENESS))
internal val SINUSITIS = IllnessTemplate("sinusitis", "Sinusitis", draft = false, metrics = emptyList())
internal val TRACKERS = TrackerKey.entries.map { TrackerDefinition(it, InputStyle.ShapeScale, unit = null) }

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
    internal val templates = FakeTemplateRepository(offered = listOf(ECZEMA, SINUSITIS))

    /** Flare settings changed for an illness are a record that names it, which keeps it (S982). */
    internal val flareSettings = FakeFlareSettingsRepository()
    internal val removal =
        FakeOnboardingIllnesses(illnesses, activePerson, settings, FakeIllnessRecords(flareSettings = flareSettings))
    private val languages = object : LanguageSource {
        override val language = MutableStateFlow(AppLanguage.English)
    }
    internal val trackerDefinitions = FakeTrackerDefinitionRepository(TRACKERS)
    internal val trackers = FakeTrackerRepository(trackerDefinitions, people = people)
    internal val sleep = FakeSleepData()
    internal val workDays = FakeWorkDaysRepository(sleep, people)
    internal val evening = FakeEveningTimeRepository(people)

    /** The steps' writes, failing alone while [FailingWrites.failure] is set. */
    internal val writes = FailingWrites(people, illnesses, removal, trackers, workDays, evening)

    /** The region's first day as the platforms number it ([RegionWeek]): Monday unless a test sets another. */
    internal var firstDay = 2

    internal fun processor() = OnboardingProcessor(
        OnboardingWork(progress, logger),
        OnboardingStepWorks(
            NameStepWork(writes.people, activePerson),
            IllnessesStepWork(writes.illnesses, writes.removal, activePerson, templates, languages),
            MetricsStepWork(writes.illnesses, metrics, activePerson),
            TrackersStepWork(writes.trackers, trackerDefinitions, activePerson),
            WorkDaysStepWork(writes.workDays, activePerson) { firstDay },
            ReminderStepWork(writes.evening, activePerson),
        ),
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

    /** A stored illness of [person] from a template: Eczema with a metric, or Sinusitis with none. */
    internal suspend fun illness(person: Person, withMetric: Boolean) {
        val template = if (withMetric) ECZEMA else SINUSITIS
        val details = IllnessDetails(template.name, Accent.Olive, IdentityShape.Square)
        illnesses.create(person.id, details, metrics = template.metrics, templateKey = template.key)
    }

    /** Where the app would start now, which names the stored step. */
    internal suspend fun stored(): StartPoint =
        assertIs<Outcome.Success<StartPoint>>(progress.observeStart().first()).value

    /** [step] shown with [showsMetrics]; its answers are compared by the tests of each step ([withoutAnswers]). */
    internal fun shown(step: OnboardingStep, showsMetrics: Boolean = false) =
        OnboardingState(phase = ScreenPhase.Content(), step = step, showsMetrics = showsMetrics)

    /** This State without its answers, to compare with [shown]. */
    internal fun OnboardingState.withoutAnswers() = copy(answers = OnboardingAnswers())
}
