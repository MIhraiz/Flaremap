package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.checkin.CheckInDetails
import com.raddware.flaremap.core.data.checkin.EntryDetails
import com.raddware.flaremap.core.data.checkin.EntrySource
import com.raddware.flaremap.core.data.flare.FlareSettings
import com.raddware.flaremap.core.data.flare.ModeSource
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.NightDetails
import com.raddware.flaremap.core.data.treatments.TreatmentDetails
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours

class FakeOnboardingIllnessesTest {
    private val people = FakePersonRepository(SequentialIdGenerator("p"))
    private val active = FakeActivePerson(people)
    private val settings = FakeSettingsStore(mapOf(SettingKey.OnboardingStep to "illnesses"))
    private val illnesses = FakeIllnessRepository()
    private val checkIns = FakeCheckInRepository(illnesses)
    private val clock = TestClock()
    private val treatments = FakeTreatmentRepository(clock)
    private val sleep = FakeSleepData()
    private val flareSettings = FakeFlareSettingsRepository()

    private val invalid = Outcome.Failure(AppError.Invalid)

    /** Flares for Sam's illness [illnessId]. */
    private fun flares(illnessId: String) = FakeFlareRepository(clock, owners = mapOf(illnessId to "p1"))

    private fun onboarding(flares: FakeFlareRepository? = null) = FakeOnboardingIllnesses(
        illnesses,
        active,
        settings,
        FakeIllnessRecords(checkIns, flares, treatments, sleep, flareSettings),
    )

    /** Sam (`p1`, being set up) and Alex (`p2`), each with one illness; returns the ids of the illnesses. */
    private suspend fun setUp(): Pair<String, String> {
        people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me))
        people.create(PersonDetails("Alex", Accent.Blue, IdentityShape.Pill, Relation.CaredFor))
        val itch = MetricDetails(MetricType.Scale, "Itch", true, MetricDirection.Lower, null)
        for (person in listOf("p1", "p2")) {
            illnesses.create(person, IllnessDetails("Eczema", Accent.Rose, IdentityShape.Arch), listOf(itch))
        }
        return illnesses.illnesses[0].id to illnesses.illnesses[1].id
    }

    @Test
    fun anIllnessOfTheActivePersonIsGoneWithItsMetrics() = runTest {
        val (sams, alexs) = setUp()
        val onboarding = onboarding(flares(sams))

        assertEquals(invalid, onboarding.remove(alexs))
        assertEquals(invalid, onboarding.remove("nothing"))
        assertEquals(Outcome.Success(Unit), onboarding.remove(sams))

        assertEquals(listOf(alexs), illnesses.illnesses.map { it.id })
        assertEquals(listOf(alexs), illnesses.metrics.map { it.illnessId })
    }

    @Test
    fun onceOnboardingIsFinishedItIsRefused() = runTest {
        val (sams, alexs) = setUp()
        settings.put(SettingKey.OnboardingStep, null)

        assertEquals(invalid, onboarding().remove(sams))

        assertEquals(listOf(sams, alexs), illnesses.illnesses.map { it.id })
    }

    @Test
    fun withAnEntryItIsRefused() = runTest {
        val (sams, _) = setUp()
        val sheet = CheckInDetails(
            time = clock.now(),
            zoneId = "UTC",
            note = null,
            travel = false,
            stress = false,
            entries = listOf(EntryDetails(sams, EntrySource.Sheet, emptyList())),
        )
        checkIns.create("p1", sheet)
        assertEquals(1, checkIns.checkIns.size)

        assertRefused(sams)
    }

    @Test
    fun inFlareModeItIsRefused() = runTest {
        val (sams, _) = setUp()
        val flares = flares(sams)
        flares.enterMode(sams, ModeSource.Manual)
        assertEquals(1, flares.modes.size)

        assertRefused(sams, flares)
    }

    @Test
    fun withAnEpisodeItIsRefused() = runTest {
        val (sams, _) = setUp()
        val flares = flares(sams)
        flares.markEpisode(sams, startDay = 0, endDay = 1, zoneId = "UTC")
        assertEquals(1, flares.episodes.size)

        assertRefused(sams, flares)
    }

    @Test
    fun withNotAFlareDaysItIsRefused() = runTest {
        val (sams, _) = setUp()
        val flares = flares(sams)
        flares.exclude(sams, fromDay = 0, toDay = 1, zoneId = "UTC")
        assertEquals(1, flares.exclusions.size)

        assertRefused(sams, flares)
    }

    @Test
    fun linkedToATreatmentItIsRefused() = runTest {
        val (sams, _) = setUp()
        val cream =
            TreatmentDetails("Cream", TreatmentKind.Cream, asNeeded = true, startDay = 0, illnessIds = listOf(sams))
        treatments.create("p1", cream)
        assertEquals(1, treatments.treatments.size)

        assertRefused(sams)
    }

    @Test
    fun asTheReasonForWakingItIsRefused() = runTest {
        val (sams, _) = setUp()
        val night = NightDetails(clock.now() - 8.hours, clock.now(), "UTC", wakings = 1, wokeForIllnessId = sams)
        FakeSleepRepository(sleep, clock).createNight("p1", night)
        assertEquals(1, sleep.nights.size)

        assertRefused(sams)
    }

    @Test
    fun withChangedFlareSettingsItIsRefused() = runTest {
        val (sams, _) = setUp()
        flareSettings.set(sams, FlareSettings(calmDays = 4), zoneId = "UTC")
        assertEquals(setOf(sams), flareSettings.settings.keys)

        assertRefused(sams)
    }

    @Test
    fun anyFailureChangesNothing() = runTest {
        val (sams, _) = setUp()
        val flares = flares(sams)
        val onboarding = onboarding(flares)
        val failures = listOf<(AppError?) -> Unit>(
            { onboarding.failure = it },
            { illnesses.failure = it },
            { active.failure = it },
            { settings.readFailure = it },
            { checkIns.failure = it },
            { flares.failure = it },
            { treatments.failure = it },
            { sleep.failure = it },
            { flareSettings.failure = it },
        )
        for ((index, fail) in failures.withIndex()) {
            fail(AppError.Storage)
            assertEquals(Outcome.Failure(AppError.Storage), onboarding.remove(sams), "$index")
            fail(null)
            assertEquals(2, illnesses.illnesses.size, "$index")
        }
    }

    private suspend fun assertRefused(illnessId: String, flares: FakeFlareRepository? = null) {
        assertEquals(invalid, onboarding(flares).remove(illnessId))
        assertEquals(2, illnesses.illnesses.size)
    }
}
