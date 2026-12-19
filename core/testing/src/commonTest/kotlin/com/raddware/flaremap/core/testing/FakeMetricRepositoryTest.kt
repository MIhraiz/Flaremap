package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FakeMetricRepositoryTest {
    private val clock = TestClock(Instant.fromEpochMilliseconds(1_000))
    private val illnesses = FakeIllnessRepository(SequentialIdGenerator("i"), clock)
    private val repository = FakeMetricRepository(illnesses)

    @Test
    fun aBlankNameOrAMissingDirectionIsInvalidAndAnUnknownIllnessIsNotFound() = runTest {
        val illness = created()

        assertEquals(Outcome.Failure(AppError.Invalid), repository.add(illness, SCALE.copy(name = "")))
        val noDirection = SCALE.copy(direction = MetricDirection.None)
        assertEquals(Outcome.Failure(AppError.Invalid), repository.add(illness, noDirection))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.add("nobody", SCALE))
        assertEquals(emptyList(), illnesses.metrics)
    }

    @Test
    fun aNewMetricComesLastAndARemovedOneIsRetiredNotDeleted() = runTest {
        val illness = created(SCALE, YES_NO)
        val added = repository.add(illness, SCALE.copy(name = "Sleep loss")).saved()
        assertEquals(2, added.position)

        clock.advanceBy(1.seconds)
        val itch = repository.observeActive(illness).first().value().first()
        assertEquals(Outcome.Success(Unit), repository.remove(itch.id))

        val names = repository.observeActive(illness).first().value().map { it.name }
        assertEquals(listOf("Flare today", "Sleep loss"), names)
        assertEquals(3, repository.observeAll(illness).first().value().size)
        assertEquals(Outcome.Success(itch.copy(retiredAt = clock.now())), repository.metric(itch.id))
    }

    @Test
    fun aChangeOfNameRequiredOrDirectionIsMadeInPlace() = runTest {
        val illness = created(SCALE)
        val itch = repository.observeActive(illness).first().value().single()

        val details = SCALE.copy(name = " Itchiness ", required = false, direction = MetricDirection.Higher)
        val changed = repository.update(itch.id, details).saved()

        assertEquals(itch.copy(name = "Itchiness", required = false, direction = MetricDirection.Higher), changed)
        assertEquals(listOf(changed), illnesses.metrics)
    }

    @Test
    fun oldEntriesSurviveAMetricEdit() = runTest {
        val illness = created(COUNT, YES_NO)
        val (puffs, flare) = repository.observeActive(illness).first().value()

        clock.advanceBy(1.seconds)
        val byType = repository.update(puffs.id, COUNT.copy(type = MetricType.Scale, unit = null)).saved()
        val byUnit = repository.update(byType.id, COUNT.copy(unit = "doses")).saved()

        // What an entry made before the edit points at is still there with the type and unit it was made with.
        assertEquals(Outcome.Success(puffs.copy(retiredAt = clock.now())), repository.metric(puffs.id))
        assertEquals(MetricType.Count, puffs.type)
        assertEquals("puffs", puffs.unit)
        // The replacements record what they replace and take the old place.
        assertEquals(puffs.id, byType.replacesMetricId)
        assertEquals(byType.id, byUnit.replacesMetricId)
        assertEquals(MetricType.Scale, byType.type)
        assertEquals(MetricType.Count, byUnit.type)
        assertEquals("doses", byUnit.unit)
        assertEquals(listOf(byUnit, flare), repository.observeActive(illness).first().value())
        val all = repository.observeAll(illness).first().value().map { it.id }
        assertEquals(setOf(puffs.id, byType.id, byUnit.id, flare.id), all.toSet())
    }

    @Test
    fun theFullListPutsAnActiveMetricBeforeARetiredOneAtTheSamePosition() = runTest {
        val illness = created(COUNT)
        val puffs = repository.observeActive(illness).first().value().single()
        val replacement = repository.update(puffs.id, COUNT.copy(unit = "doses")).saved()

        val all = repository.observeAll(illness).first().value()

        assertEquals(listOf(replacement.id, puffs.id), all.map { it.id })
    }

    @Test
    fun aRetiredMetricCannotBeEdited() = runTest {
        val illness = created(SCALE)
        val itch = repository.observeActive(illness).first().value().single()
        repository.remove(itch.id)

        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(itch.id, SCALE))
    }

    @Test
    fun anUnknownIdIsNotFound() = runTest {
        val notFound = Outcome.Failure(AppError.NotFound)

        assertEquals(notFound, repository.update("x", SCALE))
        assertEquals(notFound, repository.remove("x"))
        assertEquals(notFound, repository.reorder("x", emptyList()))
        assertEquals(notFound, repository.metric("x"))
    }

    @Test
    fun reorderingNeedsEveryActiveMetricOnce() = runTest {
        val illness = created(SCALE, YES_NO, COUNT)
        val (itch, flare, puffs) = repository.observeActive(illness).first().value()

        assertEquals(Outcome.Failure(AppError.Invalid), repository.reorder(illness, listOf(itch.id, flare.id)))
        assertEquals(Outcome.Success(Unit), repository.reorder(illness, listOf(puffs.id, itch.id, flare.id)))

        val order = repository.observeActive(illness).first().value().map { it.id }
        assertEquals(listOf(puffs.id, itch.id, flare.id), order)
    }

    @Test
    fun aSetFailureFailsEveryCallAndAFlowEndsAfterIt() = runTest {
        val illness = created(SCALE)
        val itch = illnesses.metrics.single()
        repository.failure = AppError.Storage
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, repository.add(illness, SCALE))
        assertEquals(storage, repository.update(itch.id, SCALE))
        assertEquals(storage, repository.remove(itch.id))
        assertEquals(storage, repository.reorder(illness, listOf(itch.id)))
        assertEquals(storage, repository.metric(itch.id))
        assertEquals(listOf<Outcome<List<Metric>>>(storage), repository.observeActive(illness).toList())
        assertEquals(listOf<Outcome<List<Metric>>>(storage), repository.observeAll(illness).toList())
        assertEquals(listOf(itch), illnesses.metrics)

        repository.failure = null
        assertEquals(Outcome.Success(listOf(itch)), repository.observeActive(illness).first())
    }

    /** The id of a new illness with [metrics]. */
    private suspend fun created(vararg metrics: MetricDetails): String =
        illnesses.create("p1", IllnessDetails("Eczema", Accent.Rose, IdentityShape.Arch), metrics.toList()).saved().id

    private companion object {
        val SCALE = MetricDetails(MetricType.Scale, "Itch", true, MetricDirection.Lower, null)
        val YES_NO = MetricDetails(MetricType.YesNo, "Flare today", false, MetricDirection.None, null)
        val COUNT = MetricDetails(MetricType.Count, "Rescue inhaler", true, MetricDirection.Lower, "puffs")
    }
}
