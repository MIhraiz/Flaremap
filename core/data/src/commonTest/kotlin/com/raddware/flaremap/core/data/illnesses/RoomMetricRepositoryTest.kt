package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.seconds

class RoomMetricRepositoryTest {
    @Test
    fun aBlankNameOrAMissingDirectionIsInvalidAndAnUnknownIllnessIsNotFound() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA).saved()

        assertEquals(Outcome.Failure(AppError.Invalid), f.metrics.add(illness.id, ITCH.copy(name = " ")))
        val noDirection = ITCH.copy(direction = MetricDirection.None)
        assertEquals(Outcome.Failure(AppError.Invalid), f.metrics.add(illness.id, noDirection))
        assertEquals(Outcome.Failure(AppError.NotFound), f.metrics.add("nobody", ITCH))
        assertEquals(emptyList(), database.ids("metric"))
    }

    @Test
    fun aMetricBelongsToItsIllnessPersonAndNeverLeaksAcrossPeople() = withDatabase { database ->
        val f = fixture(database)
        val sams = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH)).saved()
        val alexs = f.illnesses.create(f.alex.id, ECZEMA, listOf(ITCH, FLARE_TODAY)).saved()
        f.metrics.add(sams.id, FLARE_TODAY).saved()
        val alexsFirst = f.metrics.observeActive(alexs.id).first().value().first()
        val replacement = f.metrics.update(alexsFirst.id, PUFFS).saved()

        val samsMetrics = f.metrics.observeAll(sams.id).first().value()
        val alexsMetrics = f.metrics.observeAll(alexs.id).first().value()
        assertEquals(setOf(sams.id), samsMetrics.map { it.illnessId }.toSet())
        assertEquals(setOf(alexs.id), alexsMetrics.map { it.illnessId }.toSet())
        assertEquals(List(2) { f.sam.id }, database.metricOwners(sams.id))
        // Alex's two metrics and the replacement, made from the old one, all belong to Alex.
        assertEquals(List(3) { f.alex.id }, database.metricOwners(alexs.id))
        assertEquals(alexs.id, replacement.illnessId)
    }

    @Test
    fun aNewMetricComesLastIsNormalisedAndARemovedOneIsRetiredNotDeleted() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, FLARE_TODAY)).saved()

        val added = f.metrics.add(illness.id, PUFFS.copy(unit = " puffs ", direction = MetricDirection.Higher)).saved()
        assertEquals(2, added.position)
        assertEquals("puffs", added.unit)

        f.clock.advanceBy(1.seconds)
        val itch = f.metrics.observeActive(illness.id).first().value().first()
        assertEquals(Outcome.Success(Unit), f.metrics.remove(itch.id))
        f.clock.advanceBy(1.seconds)
        assertEquals(Outcome.Success(Unit), f.metrics.remove(itch.id))

        val names = f.metrics.observeActive(illness.id).first().value().map { it.name }
        assertEquals(listOf("Flare today", "Rescue inhaler"), names)
        assertEquals(3, f.metrics.observeAll(illness.id).first().value().size)
        assertEquals(Outcome.Success(itch.copy(retiredAt = START + 1.seconds)), f.metrics.metric(itch.id))
    }

    @Test
    fun aChangeOfNameRequiredOrDirectionIsMadeInPlace() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH)).saved()
        val itch = f.metrics.observeActive(illness.id).first().value().single()

        val details = ITCH.copy(name = " Itchiness ", required = false, direction = MetricDirection.Higher)
        val changed = f.metrics.update(itch.id, details).saved()

        assertEquals(itch.copy(name = "Itchiness", required = false, direction = MetricDirection.Higher), changed)
        assertEquals(Outcome.Success(listOf(changed)), f.metrics.observeAll(illness.id).first())
    }

    @Test
    fun oldEntriesSurviveAMetricEdit() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(PUFFS, FLARE_TODAY)).saved()
        val (puffs, flare) = f.metrics.observeActive(illness.id).first().value()

        f.clock.advanceBy(1.seconds)
        val byType = f.metrics.update(puffs.id, PUFFS.copy(type = MetricType.Scale, unit = null)).saved()
        val byUnit = f.metrics.update(byType.id, PUFFS.copy(unit = "doses")).saved()

        // What an entry made before the edit points at is still there with the type and unit it was made with.
        assertEquals(Outcome.Success(puffs.copy(retiredAt = f.clock.now())), f.metrics.metric(puffs.id))
        assertEquals(MetricType.Count, puffs.type)
        assertEquals("puffs", puffs.unit)
        // The replacements record what they replace and take the old place.
        assertEquals(puffs.id, byType.replacesMetricId)
        assertEquals(byType.id, byUnit.replacesMetricId)
        assertEquals(MetricType.Scale, byType.type)
        assertEquals("doses", byUnit.unit)
        assertEquals(puffs.position, byUnit.position)
        assertEquals(listOf(byUnit, flare), f.metrics.observeActive(illness.id).first().value())
    }

    @Test
    fun theFullListOrdersByPositionThenActiveBeforeRetiredThenId() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(PUFFS)).saved()
        val puffs = f.metrics.observeActive(illness.id).first().value().single()
        val replacement = f.metrics.update(puffs.id, PUFFS.copy(unit = "doses")).saved()

        // Same position, and the retired one has the smaller id: the active one must still come first.
        val all = f.metrics.observeAll(illness.id).first().value()

        assertEquals(puffs.position, replacement.position)
        assertEquals(listOf(replacement.id, puffs.id), all.map { it.id })
        assertEquals(true, puffs.id < replacement.id)
    }

    @Test
    fun aRetiredMetricCannotBeEditedAndAnUnknownIdIsNotFound() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH)).saved()
        val itch = f.metrics.observeActive(illness.id).first().value().single()
        f.metrics.remove(itch.id)

        assertEquals(Outcome.Failure(AppError.Invalid), f.metrics.update(itch.id, ITCH))
        assertEquals(Outcome.Failure(AppError.Invalid), f.metrics.update("x", ITCH.copy(name = "")))
        assertEquals(Outcome.Failure(AppError.NotFound), f.metrics.update("x", ITCH))
        assertEquals(Outcome.Failure(AppError.NotFound), f.metrics.remove("x"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.metrics.metric("x"))
        assertEquals(Outcome.Failure(AppError.NotFound), f.metrics.reorder("x", emptyList()))
    }

    @Test
    fun reorderingNeedsEveryActiveMetricOnce() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, FLARE_TODAY, PUFFS)).saved()
        val (itch, flare, puffs) = f.metrics.observeActive(illness.id).first().value()

        assertEquals(Outcome.Failure(AppError.Invalid), f.metrics.reorder(illness.id, listOf(itch.id, flare.id)))
        assertEquals(Outcome.Success(Unit), f.metrics.reorder(illness.id, listOf(puffs.id, itch.id, flare.id)))

        val order = f.metrics.observeActive(illness.id).first().value().map { it.id }
        assertEquals(listOf(puffs.id, itch.id, flare.id), order)
    }

    @Test
    fun aRowWithAnUnknownKeyIsAStorageFailure() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH)).saved()
        val itch = f.metrics.observeActive(illness.id).first().value().single()

        database.execute("UPDATE metric SET type = 'hologram' WHERE id = '${itch.id}'")

        val storage = Outcome.Failure(AppError.Storage)
        assertEquals(listOf<Outcome<List<Metric>>>(storage), f.metrics.observeActive(illness.id).toList())
        assertEquals(storage, f.metrics.metric(itch.id))
        assertEquals(storage, f.metrics.update(itch.id, ITCH))
    }

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val repository = repository(FailingMetricDao { sqliteFailure() })
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, repository.add("i1", ITCH))
        assertEquals(storage, repository.update("m1", ITCH))
        assertEquals(storage, repository.remove("m1"))
        assertEquals(storage, repository.reorder("i1", listOf("m1")))
        assertEquals(storage, repository.metric("m1"))
        assertEquals(listOf<Outcome<List<Metric>>>(storage), repository.observeActive("i1").toList())
        assertEquals(listOf<Outcome<List<Metric>>>(storage), repository.observeAll("i1").toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val repository = repository(FailingMetricDao { throw IllegalStateException("not storage") })

        assertFailsWith<IllegalStateException> { repository.add("i1", ITCH) }
        assertFailsWith<IllegalStateException> { repository.remove("m1") }
        assertFailsWith<IllegalStateException> { repository.observeActive("i1").first() }
    }

    private fun TestScope.repository(dao: MetricDao) =
        RoomMetricRepository(dao, SequentialIdGenerator("m"), TestClock(START), applicationScope())
}
