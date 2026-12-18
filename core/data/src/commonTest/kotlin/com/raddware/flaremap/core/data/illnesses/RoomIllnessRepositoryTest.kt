package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.sqliteFailure
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import com.raddware.flaremap.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class RoomIllnessRepositoryTest {
    @Test
    fun aCreatedIllnessIsStoredTrimmedWithTheNextIdTheClockTimeAndComesLast() = withDatabase { database ->
        val f = fixture(database)
        val first = f.illnesses.create(f.sam.id, ECZEMA.copy(name = " Eczema ")).value()
        f.clock.advanceBy(5.seconds)
        val second = f.illnesses.create(f.sam.id, ECZEMA.copy(name = "Asthma"), templateKey = "asthma").value()

        assertEquals(
            Illness("i1", f.sam.id, "Eczema", Accent.Rose, IdentityShape.Arch, null, 0, null, START),
            first,
        )
        val expectedSecond =
            Illness("i2", f.sam.id, "Asthma", Accent.Rose, IdentityShape.Arch, "asthma", 1, null, START + 5.seconds)
        assertEquals(expectedSecond, second)
        assertEquals(Outcome.Success(listOf(first, second)), f.illnesses.observeActive(f.sam.id).first())
    }

    @Test
    fun anIllnessMayBeSavedWithNoMetricsAndOtherwiseGetsItsMetricsInOrder() = withDatabase { database ->
        val f = fixture(database)
        val bare = f.illnesses.create(f.sam.id, ECZEMA).value()
        val full = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH.copy(name = " Itch "), FLARE_TODAY)).value()

        assertEquals(Outcome.Success(emptyList()), f.metrics.observeActive(bare.id).first())
        val stored = f.metrics.observeActive(full.id).first().value()
        assertEquals(listOf("Itch", "Flare today"), stored.map { it.name })
        assertEquals(listOf(0, 1), stored.map { it.position })
        assertEquals(listOf(full.id, full.id), stored.map { it.illnessId })
    }

    @Test
    fun aBlankNameAnInvalidMetricOrAnUnknownPersonStoresNothing() = withDatabase { database ->
        val f = fixture(database)

        assertEquals(Outcome.Failure(AppError.Invalid), f.illnesses.create(f.sam.id, ECZEMA.copy(name = " ")))
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, ITCH.copy(name = ""))),
        )
        assertEquals(Outcome.Failure(AppError.NotFound), f.illnesses.create("nobody", ECZEMA, listOf(ITCH)))

        assertEquals(emptyList(), database.ids("illness"))
        assertEquals(emptyList(), database.ids("metric"))
    }

    @Test
    fun anUpdateReplacesTheDetailsAndKeepsTheRest() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, templateKey = "eczema").value()

        assertEquals(
            Outcome.Success(Unit),
            f.illnesses.update(illness.id, IllnessDetails(" Skin ", Accent.Blue, IdentityShape.Pill)),
        )
        assertEquals(Outcome.Failure(AppError.Invalid), f.illnesses.update(illness.id, ECZEMA.copy(name = "")))

        val expected = illness.copy(name = "Skin", accent = Accent.Blue, shape = IdentityShape.Pill)
        assertEquals(Outcome.Success(expected), f.illnesses.observe(illness.id).first())
    }

    @Test
    fun anUnknownIdIsNotFound() = withDatabase { database ->
        val f = fixture(database)
        val notFound = Outcome.Failure(AppError.NotFound)

        assertEquals(notFound, f.illnesses.update("x", ECZEMA))
        assertEquals(notFound, f.illnesses.archive("x"))
        assertEquals(notFound, f.illnesses.restore("x"))
        assertEquals(notFound, f.illnesses.reorder("nobody", emptyList()))
        assertEquals(Outcome.Success(null), f.illnesses.observe("x").first())
    }

    @Test
    fun anArchivedIllnessLeavesTheActiveListAndRestoreSendsItToTheEnd() = withDatabase { database ->
        val f = fixture(database)
        val first = f.illnesses.create(f.sam.id, ECZEMA).value()
        val second = f.illnesses.create(f.sam.id, ECZEMA.copy(name = "IBS")).value()

        f.clock.advanceBy(1.seconds)
        f.illnesses.archive(first.id)

        assertEquals(Outcome.Success(listOf(second)), f.illnesses.observeActive(f.sam.id).first())
        val archived = first.copy(archivedAt = f.clock.now())
        assertEquals(Outcome.Success(listOf(archived)), f.illnesses.observeArchived(f.sam.id).first())

        f.illnesses.restore(first.id)
        val third = f.illnesses.create(f.sam.id, ECZEMA.copy(name = "Acne")).value()

        val active = f.illnesses.observeActive(f.sam.id).first().value()
        assertEquals(listOf("IBS", "Eczema", "Acne"), active.map { it.name })
        assertNull(active[1].archivedAt)
        assertEquals(listOf(1, 2, third.position), active.map { it.position })
        assertEquals(Outcome.Success(emptyList()), f.illnesses.observeArchived(f.sam.id).first())
    }

    @Test
    fun archivingTwiceKeepsTheFirstTimeAndRestoringAnActiveIllnessChangesNothing() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA).value()
        assertEquals(Outcome.Success(Unit), f.illnesses.restore(illness.id))
        assertEquals(Outcome.Success(illness), f.illnesses.observe(illness.id).first())

        f.clock.advanceBy(1.seconds)
        f.illnesses.archive(illness.id)
        val archivedAt = f.clock.now()
        f.clock.advanceBy(1.seconds)
        assertEquals(Outcome.Success(Unit), f.illnesses.archive(illness.id))

        assertEquals(archivedAt, (f.illnesses.observe(illness.id).first().value())?.archivedAt)
    }

    @Test
    fun archivedIllnessesComeMostRecentFirst() = withDatabase { database ->
        val f = fixture(database)
        val first = f.illnesses.create(f.sam.id, ECZEMA).value()
        val second = f.illnesses.create(f.sam.id, ECZEMA).value()

        f.illnesses.archive(first.id)
        f.clock.advanceBy(1.seconds)
        f.illnesses.archive(second.id)

        val archived = f.illnesses.observeArchived(f.sam.id).first().value()
        assertEquals(listOf(second.id, first.id), archived.map { it.id })
    }

    @Test
    fun reorderingNeedsEveryActiveIllnessOfThePersonOnceAndTheListFollowsIt() = withDatabase { database ->
        val f = fixture(database)
        val eczema = f.illnesses.create(f.sam.id, ECZEMA).value()
        val ibs = f.illnesses.create(f.sam.id, ECZEMA.copy(name = "IBS")).value()
        val acne = f.illnesses.create(f.sam.id, ECZEMA.copy(name = "Acne")).value()
        val other = f.illnesses.create(f.alex.id, ECZEMA).value()
        f.illnesses.archive(acne.id)

        assertEquals(Outcome.Failure(AppError.Invalid), f.illnesses.reorder(f.sam.id, listOf(eczema.id)))
        val withArchived = listOf(eczema.id, ibs.id, acne.id)
        assertEquals(Outcome.Failure(AppError.Invalid), f.illnesses.reorder(f.sam.id, withArchived))
        assertEquals(Outcome.Failure(AppError.Invalid), f.illnesses.reorder(f.sam.id, listOf(eczema.id, other.id)))
        assertEquals(Outcome.Success(Unit), f.illnesses.reorder(f.sam.id, listOf(ibs.id, eczema.id)))

        val active = f.illnesses.observeActive(f.sam.id).first().value()
        assertEquals(listOf(ibs.id, eczema.id), active.map { it.id })
        assertEquals(Outcome.Success(listOf(other)), f.illnesses.observeActive(f.alex.id).first())
    }

    @Test
    fun anotherPersonsIllnessesAreNeverReturned() = withDatabase { database ->
        val f = fixture(database)
        val sams = f.illnesses.create(f.sam.id, ECZEMA).value()
        val alexs = f.illnesses.create(f.alex.id, ECZEMA.copy(name = "Asthma")).value()
        f.illnesses.archive(alexs.id)
        val alexsArchived = f.illnesses.observeArchived(f.alex.id).first().value()

        assertEquals(Outcome.Success(listOf(sams)), f.illnesses.observeActive(f.sam.id).first())
        assertEquals(Outcome.Success(emptyList()), f.illnesses.observeArchived(f.sam.id).first())
        assertEquals(Outcome.Success(emptyList()), f.illnesses.observeActive(f.alex.id).first())
        assertEquals(listOf(alexs.id), alexsArchived.map { it.id })
    }

    @Test
    fun deletingAPersonDeletesTheirIllnessesAndMetricsAndNobodyElses() = withDatabase { database ->
        // No pragma is set here: Room turns foreign keys on itself because the entities declare them.
        val f = fixture(database)
        val sams = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, FLARE_TODAY)).value()
        val alexs = f.illnesses.create(f.alex.id, ECZEMA, listOf(ITCH)).value()

        assertEquals(Outcome.Success(Unit), f.people.delete(f.sam.id))

        assertEquals(listOf(alexs.id), database.ids("illness"))
        assertEquals(listOf("i5"), database.ids("metric"))
        assertEquals(Outcome.Success(null), f.illnesses.observe(sams.id).first())
    }

    @Test
    fun aRowWithAnUnknownKeyIsAStorageFailure() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA).value()

        database.execute("UPDATE illness SET accent = 'gold' WHERE id = '${illness.id}'")

        assertEquals(listOf<Outcome<List<Illness>>>(STORAGE), f.illnesses.observeActive(f.sam.id).toList())
        assertEquals(listOf<Outcome<Illness?>>(STORAGE), f.illnesses.observe(illness.id).toList())
    }

    @Test
    fun aStorageFailureIsAStorageError() = runTest {
        val repository = repository(FailingIllnessDao { sqliteFailure() })

        assertEquals(STORAGE, repository.create("p1", ECZEMA))
        assertEquals(STORAGE, repository.update("i1", ECZEMA))
        assertEquals(STORAGE, repository.archive("i1"))
        assertEquals(STORAGE, repository.restore("i1"))
        assertEquals(STORAGE, repository.reorder("p1", listOf("i1")))
        assertEquals(STORAGE, repository.saveEdits("i1", ECZEMA, listOf(EditedMetric(null, ITCH))))
        assertEquals(listOf<Outcome<List<Illness>>>(STORAGE), repository.observeActive("p1").toList())
        assertEquals(listOf<Outcome<List<Illness>>>(STORAGE), repository.observeArchived("p1").toList())
        assertEquals(listOf<Outcome<Illness?>>(STORAGE), repository.observe("i1").toList())
    }

    @Test
    fun aFailureOtherThanSqliteIsNotCaught() = runTest {
        val repository = repository(FailingIllnessDao { throw IllegalStateException("not storage") })

        assertFailsWith<IllegalStateException> { repository.create("p1", ECZEMA) }
        assertFailsWith<IllegalStateException> { repository.archive("i1") }
        assertFailsWith<IllegalStateException> { repository.observeActive("p1").first() }
    }

    private fun TestScope.repository(dao: IllnessDao, metricDao: MetricDao = FailingMetricDao { sqliteFailure() }) =
        RoomIllnessRepository(dao, metricDao, SequentialIdGenerator("i"), TestClock(START), applicationScope())

    private companion object {
        val STORAGE = Outcome.Failure(AppError.Storage)
    }
}
