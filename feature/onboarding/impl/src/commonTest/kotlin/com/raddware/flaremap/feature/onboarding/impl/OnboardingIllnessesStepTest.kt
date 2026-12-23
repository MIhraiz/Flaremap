package com.raddware.flaremap.feature.onboarding.impl

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.data.flare.FlareSettings
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.toast.Toast
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The illnesses and the metrics steps' reads and writes (ADR 0014, decision 2; S907, S913, S925 to S927, S931). */
class OnboardingIllnessesStepTest : OnboardingStoreTest() {
    private fun kept() = illnesses.illnesses.filter { it.archivedAt == null }

    @Test
    fun nextCreatesTheTickedTemplatesWithTheirMetricsAndOtherWithItsNameAlone() = runTest {
        stoppedAt(OnboardingStep.Illnesses)
        val store = harness()
        advanceUntilIdle()
        assertEquals(listOf(ECZEMA, SINUSITIS), store.state.answers.illnesses.offered)

        store.dispatch(OnboardingIntent.IllnessTicked(ECZEMA.key, ticked = true))
        store.dispatch(OnboardingIntent.OtherTicked(ticked = true))
        store.dispatch(OnboardingIntent.OtherNameChanged("Sinus pain"))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        val (eczema, other) = kept()
        assertEquals(listOf("Eczema", ECZEMA.key), listOf(eczema.name, eczema.templateKey))
        assertEquals(
            listOf(ITCH.name, SORENESS.name),
            illnesses.metrics.filter { it.illnessId == eczema.id }.map { it.name },
        )
        assertEquals(listOf<String?>("Sinus pain", null), listOf(other.name, other.templateKey))
        assertEquals(emptyList(), illnesses.metrics.filter { it.illnessId == other.id })
        // S913: the first shape, and a colour no other illness has.
        assertEquals(
            listOf(IdentityShape.entries.first(), IdentityShape.entries.first()),
            listOf(eczema.shape, other.shape),
        )
        assertEquals(Accent.entries.first(), eczema.accent)
        assertNotEquals(eczema.accent, other.accent)
        // The metrics step shows the illness just stored, and the stored "Other" is known for the end (S907).
        assertEquals(shown(OnboardingStep.Metrics, showsMetrics = true), store.state.withoutAnswers())
        assertEquals(listOf(eczema.id), store.state.answers.metrics.groups.map { it.illness.id })
        assertEquals(other.id, store.state.answers.illnesses.otherId)
        assertEquals(StartPoint.Onboarding(OnboardingStep.Metrics, nobody = false), stored())
    }

    /** S926, S925: on a later visit an unticked illness is removed, not archived, and "Other" is renamed in place. */
    @Test
    fun onALaterVisitNextRemovesTheUntickedAndRenamesOther() = runTest {
        stoppedAt(OnboardingStep.Illnesses)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.IllnessTicked(ECZEMA.key, ticked = true))
        store.dispatch(OnboardingIntent.OtherTicked(ticked = true))
        store.dispatch(OnboardingIntent.OtherNameChanged("Sinus pain"))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()
        val otherId = store.state.answers.illnesses.otherId
        store.dispatch(OnboardingIntent.Back(OnboardingStep.Metrics))
        advanceUntilIdle()
        assertEquals(setOf(ECZEMA.key), store.state.answers.illnesses.ticked)

        store.dispatch(OnboardingIntent.IllnessTicked(ECZEMA.key, ticked = false))
        store.dispatch(OnboardingIntent.OtherNameChanged("Sinusitis pain"))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(listOf(otherId to "Sinusitis pain"), illnesses.illnesses.map { it.id to it.name })
        // Only "Other", which has no metrics: the metrics step is left out and the count is of five (S927).
        assertEquals(shown(OnboardingStep.Trackers), store.state.withoutAnswers())
        assertEquals(StepPosition(2, 5), OnboardingSteps.position(store.state.step, store.state.showsMetrics))
    }

    /** S931: a ticked "Other" needs its name for "Next"; "Skip" still works and writes nothing. */
    @Test
    fun otherWithoutANameStopsNextButNotSkip() = runTest {
        stoppedAt(OnboardingStep.Illnesses)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.IllnessTicked(ECZEMA.key, ticked = true))
        store.dispatch(OnboardingIntent.OtherTicked(ticked = true))
        advanceUntilIdle()
        assertEquals(false, store.state.canGoNext)

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()
        assertEquals(OnboardingStep.Illnesses, store.state.step)

        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Illnesses))
        advanceUntilIdle()
        assertEquals(emptyList(), illnesses.illnesses)
        assertEquals(shown(OnboardingStep.Trackers), store.state.withoutAnswers())
        // What "Skip" left is what is stored: nothing ticked when the step is shown again.
        assertEquals(IllnessesAnswer(offered = listOf(ECZEMA, SINUSITIS)), store.state.answers.illnesses)
    }

    /** S907: "Start" on the last step leaves with the stored "Other", which opens in its editor. */
    @Test
    fun startOpensTheStoredOtherInItsEditor() = runTest {
        val person = stoppedAt(OnboardingStep.Reminder)
        illnesses.create(person.id, IllnessDetails("Sinus pain", Accent.entries.first(), IdentityShape.Square))
        illness(person, withMetric = true)
        val other = illnesses.illnesses.single { it.templateKey == null }
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Reminder))
        advanceUntilIdle()

        assertEquals(listOf<String?>(other.id), navigation.finished)
    }

    /** Without a stored "Other", "Skip" on the last step leaves and opens nothing. */
    @Test
    fun withoutOtherTheEndOpensNothing() = runTest {
        illness(stoppedAt(OnboardingStep.Reminder), withMetric = false)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Reminder))
        advanceUntilIdle()

        assertEquals(listOf<String?>(null), navigation.finished)
    }

    /** "Skip" on the metrics step saves no switch, and the step shows the stored ones again. */
    @Test
    fun skippingTheMetricsStepDropsItsSwitches() = runTest {
        illness(stoppedAt(OnboardingStep.Metrics), withMetric = true)
        val store = harness()
        advanceUntilIdle()
        val itch = store.state.answers.metrics.groups.single().metrics.single { it.name == ITCH.name }

        store.dispatch(OnboardingIntent.RequiredChanged(itch.id, required = false))
        store.dispatch(OnboardingIntent.Skip(OnboardingStep.Metrics))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Back(OnboardingStep.Trackers))
        advanceUntilIdle()

        assertTrue(illnesses.metrics.single { it.id == itch.id }.required)
        assertTrue(store.state.answers.metrics.groups.single().metrics.single { it.id == itch.id }.required)
    }

    /** A removed illness gives its colour back to the one created after it (S913). */
    @Test
    fun aRemovedIllnessFreesItsColour() = runTest {
        val first = Accent.entries.first()
        val details = IllnessDetails(ECZEMA.name, first, IdentityShape.Square)
        illnesses.create(stoppedAt(OnboardingStep.Illnesses).id, details, ECZEMA.metrics, ECZEMA.key)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.IllnessTicked(ECZEMA.key, ticked = false))
        store.dispatch(OnboardingIntent.IllnessTicked(SINUSITIS.key, ticked = true))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(listOf(SINUSITIS.name to first), illnesses.illnesses.map { it.name to it.accent })
    }

    /** "Next" sent straight after a tick, as a tap and the field's last text are, stores that tick. */
    @Test
    fun aNextRightAfterAnInputStoresTheInput() = runTest {
        stoppedAt(OnboardingStep.Illnesses)
        val store = harness()
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.IllnessTicked(SINUSITIS.key, ticked = true))
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(listOf(SINUSITIS.name), illnesses.illnesses.map { it.name })
        assertEquals(OnboardingStep.Trackers, store.state.step)
    }

    @Test
    fun theStepShowsWhatIsStored() = runTest {
        illness(stoppedAt(OnboardingStep.Illnesses), withMetric = true)
        val store = harness()
        advanceUntilIdle()

        assertEquals(setOf(ECZEMA.key), store.state.answers.illnesses.ticked)
        assertEquals(false, store.state.answers.illnesses.otherTicked)
    }

    /**
     * S982, S1091: an unticked illness that a record names stays ticked, nothing else is written, the step stays, and
     * a toast with no "Try again" names it. "Next" again, with it ticked, moves on.
     */
    @Test
    fun anIllnessWithRecordsStaysTickedAndTheToastSaysWhy() = runTest {
        val person = stoppedAt(OnboardingStep.Illnesses)
        illness(person, withMetric = true)
        val eczema = illnesses.illnesses.single()
        flareSettings.set(eczema.id, FlareSettings(calmDays = 4), zoneId = "UTC")
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.IllnessTicked(ECZEMA.key, ticked = false))
        store.dispatch(OnboardingIntent.IllnessTicked(SINUSITIS.key, ticked = true))
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Illnesses, store.state.step)
        assertFalse(store.state.isMoving)
        assertEquals(setOf(ECZEMA.key, SINUSITIS.key), store.state.answers.illnesses.ticked)
        assertEquals(listOf(eczema.id), illnesses.illnesses.map { it.id }, "Sinusitis waits for the next Next")
        assertEquals(Toast.Warning(IllnessesKeptMessage(listOf("Eczema"))), toaster.shown.single())
        assertEquals(StartPoint.Onboarding(OnboardingStep.Illnesses, nobody = false), stored())

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Metrics, store.state.step)
        assertEquals(setOf(ECZEMA.key, SINUSITIS.key), illnesses.illnesses.mapNotNull { it.templateKey }.toSet())
    }

    /**
     * Several kept are named together, and "Other" is ticked again with its stored name, not one typed before it was
     * unticked; the others are removed.
     */
    @Test
    fun keptIllnessesAreNamedTogetherAndOtherKeepsItsName() = runTest {
        val person = stoppedAt(OnboardingStep.Illnesses)
        illness(person, withMetric = true)
        illness(person, withMetric = false)
        illnesses.create(person.id, IllnessDetails("Sinus pain", Accent.entries.first(), IdentityShape.Square))
        val eczema = illnesses.illnesses.single { it.templateKey == ECZEMA.key }
        val other = illnesses.illnesses.single { it.templateKey == null }
        listOf(eczema, other).forEach { flareSettings.set(it.id, FlareSettings(calmDays = 4), zoneId = "UTC") }
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.IllnessTicked(ECZEMA.key, ticked = false))
        store.dispatch(OnboardingIntent.IllnessTicked(SINUSITIS.key, ticked = false))
        store.dispatch(OnboardingIntent.OtherNameChanged("Sinus ache"))
        store.dispatch(OnboardingIntent.OtherTicked(ticked = false))
        advanceUntilIdle()

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        val answer = store.state.answers.illnesses
        assertEquals(setOf(ECZEMA.key), answer.ticked)
        assertTrue(answer.otherTicked)
        assertEquals("Sinus pain", answer.otherName)
        assertEquals(setOf(eczema.id, other.id), illnesses.illnesses.map { it.id }.toSet())
        assertEquals(Toast.Warning(IllnessesKeptMessage(listOf("Eczema", "Sinus pain"))), toaster.shown.single())
    }

    /** A removal that fails to write is not a refusal: the step stays with "Try again". */
    @Test
    fun aFailedRemovalOffersTryAgain() = runTest {
        illness(stoppedAt(OnboardingStep.Illnesses), withMetric = false)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.IllnessTicked(SINUSITIS.key, ticked = false))
        advanceUntilIdle()
        writes.failure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Illnesses, store.state.step)
        assertEquals(emptySet(), store.state.answers.illnesses.ticked)
        assertEquals(OnboardingMessage.DidNotSave, assertIs<Toast.Error>(toaster.shown.single()).message)
        assertEquals(1, illnesses.illnesses.size)
    }

    /** A failed write keeps the step and its ticks (UI-12). */
    @Test
    fun aFailedWriteKeepsTheTicks() = runTest {
        stoppedAt(OnboardingStep.Illnesses)
        val store = harness()
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.IllnessTicked(SINUSITIS.key, ticked = true))
        advanceUntilIdle()
        writes.failure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Illnesses))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Illnesses, store.state.step)
        assertEquals(setOf(SINUSITIS.key), store.state.answers.illnesses.ticked)
        assertEquals(1, toaster.shown.size)
    }

    /** A failed save of the switches keeps the metrics step and the switch, with the toast (UI-12). */
    @Test
    fun aFailedMetricsWriteKeepsTheStep() = runTest {
        illness(stoppedAt(OnboardingStep.Metrics), withMetric = true)
        val store = harness()
        advanceUntilIdle()
        val soreness = store.state.answers.metrics.groups.single().metrics.single { it.name == SORENESS.name }
        store.dispatch(OnboardingIntent.RequiredChanged(soreness.id, required = true))
        advanceUntilIdle()
        writes.failure = AppError.Storage

        store.dispatch(OnboardingIntent.Next(OnboardingStep.Metrics))
        advanceUntilIdle()

        assertEquals(OnboardingStep.Metrics, store.state.step)
        assertEquals(listOf(true, true), store.state.answers.metrics.groups.single().metrics.map { it.required })
        assertEquals(1, toaster.shown.size)
    }

    /** The metrics step saves the illness whose "Required" switches changed, then moves on. */
    @Test
    fun theMetricsStepStoresTheRequiredSwitches() = runTest {
        illness(stoppedAt(OnboardingStep.Metrics), withMetric = true)
        val store = harness()
        advanceUntilIdle()
        val group = store.state.answers.metrics.groups.single()
        assertEquals(listOf(true, false), group.metrics.map { it.required })
        val soreness = group.metrics.single { it.name == SORENESS.name }

        store.dispatch(OnboardingIntent.RequiredChanged(soreness.id, required = true))
        advanceUntilIdle()
        store.dispatch(OnboardingIntent.Next(OnboardingStep.Metrics))
        advanceUntilIdle()

        val active = illnesses.metrics.filter { it.retiredAt == null }
        assertTrue(active.single { it.name == SORENESS.name }.required)
        assertTrue(active.single { it.name == ITCH.name }.required)
        assertEquals(shown(OnboardingStep.Trackers, showsMetrics = true), store.state.withoutAnswers())
    }
}
