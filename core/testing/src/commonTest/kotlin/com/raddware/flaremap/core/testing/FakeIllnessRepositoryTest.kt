package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FakeIllnessRepositoryTest {
    private val clock = TestClock(Instant.fromEpochMilliseconds(1_000))
    private val repository = FakeIllnessRepository(SequentialIdGenerator("i"), clock)
    private val metrics = FakeMetricRepository(repository)

    @Test
    fun aCreatedIllnessHasTheTrimmedNameTheClockTimeAndComesLast() = runTest {
        val first = repository.create("p1", ECZEMA).saved()
        clock.advanceBy(5.seconds)
        val second = repository.create("p1", ECZEMA.copy(name = "  Asthma "), templateKey = "asthma").saved()

        val created = clock.now - 5.seconds
        val expected = Illness("i1", "p1", "Eczema", Accent.Rose, IdentityShape.Arch, null, 0, null, created)
        assertEquals(expected, first)
        assertEquals("Asthma", second.name)
        assertEquals("asthma", second.templateKey)
        assertEquals(1, second.position)
        assertEquals(Outcome.Success(listOf(first, second)), repository.observeActive("p1").first())
    }

    @Test
    fun anIllnessMayBeSavedWithNoMetrics() = runTest {
        val illness = repository.create("p1", ECZEMA).saved()

        assertEquals(Outcome.Success(emptyList()), metrics.observeActive(illness.id).first())
    }

    @Test
    fun anIllnessIsCreatedWithItsMetricsInOrderAndNormalised() = runTest {
        val illness = repository.create(
            "p1",
            ECZEMA,
            listOf(SCALE.copy(name = " Itch "), YES_NO.copy(direction = MetricDirection.Higher)),
        ).saved()

        val stored = metrics.observeActive(illness.id).first().value()
        assertEquals(listOf("Itch", "Flare today"), stored.map { it.name })
        assertEquals(listOf(0, 1), stored.map { it.position })
        assertEquals(listOf(MetricDirection.Lower, MetricDirection.None), stored.map { it.direction })
    }

    @Test
    fun aBlankNameOrAnInvalidMetricIsInvalidAndNothingIsStored() = runTest {
        assertEquals(Outcome.Failure(AppError.Invalid), repository.create("p1", ECZEMA.copy(name = " ")))
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            repository.create("p1", ECZEMA, listOf(SCALE, SCALE.copy(name = ""))),
        )
        assertEquals(emptyList(), repository.illnesses)
        assertEquals(emptyList(), repository.metrics)

        val illness = repository.create("p1", ECZEMA).saved()
        assertEquals(Outcome.Failure(AppError.Invalid), repository.update(illness.id, ECZEMA.copy(name = "")))
    }

    @Test
    fun anUnknownPersonIsNotFoundWhenThePeopleAreKnown() = runTest {
        val people = FakePersonRepository()
        val known = FakeIllnessRepository(people = people)
        val sam = people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me)).value()

        assertEquals(Outcome.Failure(AppError.NotFound), known.create("nobody", ECZEMA))
        assertTrue(known.create(sam.id, ECZEMA) is Outcome.Success)
    }

    /** As the database's cascade does: the deleted person's illnesses and metrics go, everyone else's stay. */
    @Test
    fun aDeletedPersonsIllnessesGoWhenThePeopleAreKnown() = runTest {
        val people = FakePersonRepository()
        val known = FakeIllnessRepository(people = people)
        val sam = people.create(PersonDetails("Sam", Accent.Rose, IdentityShape.Arch, Relation.Me)).value()
        val mia = people.create(PersonDetails("Mia", Accent.Blue, IdentityShape.Pill, Relation.CaredFor)).value()
        val pain = MetricDetails(MetricType.Scale, "Pain", required = true, MetricDirection.Lower, unit = null)
        known.create(sam.id, ECZEMA, listOf(pain)).saved()
        val kept = known.create(mia.id, ECZEMA, listOf(pain)).saved()

        assertEquals(Outcome.Success(Unit), people.delete(sam.id))

        assertEquals(listOf(kept), known.illnesses)
        assertEquals(listOf(kept.id), known.metrics.map { it.illnessId })
        assertEquals(Outcome.Success(emptyList()), known.observeActive(sam.id).first())

        people.deleteEveryone()
        assertEquals(emptyList(), known.illnesses)
    }

    @Test
    fun anUpdateReplacesTheDetailsAndKeepsTheRest() = runTest {
        val illness = repository.create("p1", ECZEMA, templateKey = "eczema").saved()

        val details = IllnessDetails(" Skin ", Accent.Blue, IdentityShape.Pill)
        assertEquals(Outcome.Success(Unit), repository.update(illness.id, details))

        val expected = illness.copy(name = "Skin", accent = Accent.Blue, shape = IdentityShape.Pill)
        assertEquals(Outcome.Success(expected), repository.observe(illness.id).first())
    }

    @Test
    fun anUnknownIdIsNotFound() = runTest {
        val notFound = Outcome.Failure(AppError.NotFound)

        assertEquals(notFound, repository.update("x", ECZEMA))
        assertEquals(notFound, repository.archive("x"))
        assertEquals(notFound, repository.restore("x"))
        assertEquals(Outcome.Success(null), repository.observe("x").first())
    }

    @Test
    fun anArchivedIllnessLeavesTheActiveListAndRestoreSendsItToTheEnd() = runTest {
        val first = repository.create("p1", ECZEMA).saved()
        val second = repository.create("p1", ECZEMA.copy(name = "IBS")).saved()
        val other = repository.create("p2", ECZEMA).saved()

        clock.advanceBy(1.seconds)
        repository.archive(first.id)

        assertEquals(Outcome.Success(listOf(second)), repository.observeActive("p1").first())
        val archived = first.copy(archivedAt = clock.now)
        assertEquals(Outcome.Success(listOf(archived)), repository.observeArchived("p1").first())
        assertEquals(Outcome.Success(listOf(other)), repository.observeActive("p2").first())

        repository.restore(first.id)
        val third = repository.create("p1", ECZEMA.copy(name = "Acne")).saved()

        val active = repository.observeActive("p1").first().value()
        assertEquals(listOf("IBS", "Eczema", "Acne"), active.map { it.name })
        assertNull(active[1].archivedAt)
        assertEquals(3, third.position)
        assertEquals(Outcome.Success(emptyList()), repository.observeArchived("p1").first())
    }

    @Test
    fun archivingTwiceKeepsTheFirstTimeAndRestoringAnActiveIllnessChangesNothing() = runTest {
        val illness = repository.create("p1", ECZEMA).saved()
        repository.restore(illness.id)
        assertEquals(listOf(illness), repository.illnesses)

        clock.advanceBy(1.seconds)
        repository.archive(illness.id)
        val archivedAt = clock.now()
        clock.advanceBy(1.seconds)
        repository.archive(illness.id)

        assertEquals(archivedAt, repository.illnesses.single().archivedAt)
    }

    @Test
    fun reorderingNeedsEveryActiveIllnessOfThePersonOnceAndTheListFollowsIt() = runTest {
        val eczema = repository.create("p1", ECZEMA).saved()
        val ibs = repository.create("p1", ECZEMA.copy(name = "IBS")).saved()
        val acne = repository.create("p1", ECZEMA.copy(name = "Acne")).saved()
        val other = repository.create("p2", ECZEMA).saved()
        repository.archive(acne.id)

        assertEquals(Outcome.Failure(AppError.Invalid), repository.reorder("p1", listOf(eczema.id)))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.reorder("p1", listOf(eczema.id, ibs.id, acne.id)))
        assertEquals(Outcome.Failure(AppError.Invalid), repository.reorder("p1", listOf(eczema.id, other.id)))
        assertEquals(Outcome.Success(Unit), repository.reorder("p1", listOf(ibs.id, eczema.id)))

        val active = repository.observeActive("p1").first().value()
        assertEquals(listOf(ibs.id, eczema.id), active.map { it.id })
        assertEquals(listOf(0, 1), active.map { it.position })
        assertEquals(Outcome.Success(listOf(other)), repository.observeActive("p2").first())
    }

    @Test
    fun reorderingAnUnknownPersonIsNotFoundWhenThePeopleAreKnown() = runTest {
        val known = FakeIllnessRepository(people = FakePersonRepository())

        assertEquals(Outcome.Failure(AppError.NotFound), known.reorder("nobody", emptyList()))
    }

    @Test
    fun aSetFailureFailsEveryCallAndAFlowEndsAfterIt() = runTest {
        val illness = repository.create("p1", ECZEMA).saved()
        repository.failure = AppError.Storage
        val storage = Outcome.Failure(AppError.Storage)

        assertEquals(storage, repository.create("p1", ECZEMA))
        assertEquals(storage, repository.update(illness.id, ECZEMA))
        assertEquals(storage, repository.archive(illness.id))
        assertEquals(storage, repository.restore(illness.id))
        assertEquals(storage, repository.reorder("p1", listOf(illness.id)))
        assertEquals(listOf<Outcome<List<Illness>>>(storage), repository.observeActive("p1").toList())
        assertEquals(listOf<Outcome<List<Illness>>>(storage), repository.observeArchived("p1").toList())
        assertEquals(listOf<Outcome<Illness?>>(storage), repository.observe(illness.id).toList())
        assertEquals(listOf(illness), repository.illnesses)

        repository.failure = null
        assertEquals(Outcome.Success(listOf(illness)), repository.observeActive("p1").first())
    }

    @Test
    fun anEditSavesDetailsOrderAndMetricsAndRetiresTheOnesLeftOutAsTheRealOneDoes() = runTest {
        val illness = repository.create("p1", ECZEMA, listOf(SCALE, YES_NO, COUNT)).saved()
        val (itch, flare, puffs) = metrics.observeActive(illness.id).first().value()
        clock.advanceBy(5.seconds)

        val saved = repository.saveEdits(
            illness.id,
            ECZEMA.copy(name = " Skin "),
            listOf(
                EditedMetric(puffs.id, COUNT.copy(unit = "doses")),
                EditedMetric(null, SCALE.copy(name = " Rash ")),
                EditedMetric(itch.id, SCALE.copy(required = false)),
            ),
        )

        assertEquals(Outcome.Success(MetricSave.Saved(Unit)), saved)
        assertEquals("Skin", repository.illnesses.single().name)
        val active = metrics.observeActive(illness.id).first().value()
        assertEquals(listOf("Rescue inhaler", "Rash", "Itch"), active.map { it.name })
        assertEquals(listOf(0, 1, 2), active.map { it.position })
        assertEquals(listOf(puffs.id, null, null), active.map { it.replacesMetricId })
        assertEquals(itch.id, active[2].id)
        assertEquals(false, active[2].required)
        assertEquals(clock.now, metrics.metric(flare.id).value().retiredAt)
        assertEquals(clock.now, metrics.metric(puffs.id).value().retiredAt)
    }

    @Test
    fun twoMetricsOfOneNameAreRefusedAsTheRealOneRefusesThem() = runTest {
        val taken = Outcome.Success(MetricSave.NameTaken("itch"))
        val again = YES_NO.copy(name = " itch ")
        assertEquals(taken, repository.create("p1", ECZEMA, listOf(SCALE, again)))
        assertEquals(emptyList(), repository.illnesses)

        val illness = repository.create("p1", ECZEMA, listOf(SCALE, COUNT)).saved()
        val (itch, puffs) = metrics.observeActive(illness.id).first().value()
        val before = repository.metrics
        val edit = listOf(EditedMetric(itch.id, SCALE), EditedMetric(null, again))
        assertEquals(taken, repository.saveEdits(illness.id, ECZEMA, edit))
        assertEquals(taken, metrics.add(illness.id, again))
        assertEquals(taken, metrics.update(puffs.id, COUNT.copy(name = "itch")))
        assertEquals(before, repository.metrics)

        metrics.update(itch.id, SCALE.copy(type = MetricType.YesNo, direction = MetricDirection.None)).saved()
        metrics.remove(puffs.id).value()
        assertEquals(COUNT.name, metrics.add(illness.id, COUNT).saved().name, "a retired name is free")
    }

    @Test
    fun aRefusedEditStoresNothing() = runTest {
        val illness = repository.create("p1", ECZEMA, listOf(SCALE)).saved()
        val other = repository.create("p1", ECZEMA, listOf(YES_NO)).saved()
        val itch = metrics.observeActive(illness.id).first().value().single()
        val foreign = metrics.observeActive(other.id).first().value().single()
        val before = repository.metrics
        val invalid = Outcome.Failure(AppError.Invalid)

        assertEquals(invalid, repository.saveEdits(illness.id, ECZEMA.copy(name = ""), emptyList()))
        val blankMetric = listOf(EditedMetric(null, SCALE.copy(name = "")))
        assertEquals(invalid, repository.saveEdits(illness.id, ECZEMA, blankMetric))
        val twice = listOf(EditedMetric(itch.id, SCALE), EditedMetric(itch.id, SCALE))
        assertEquals(invalid, repository.saveEdits(illness.id, ECZEMA, twice))
        assertEquals(invalid, repository.saveEdits(illness.id, ECZEMA, listOf(EditedMetric(foreign.id, YES_NO))))
        assertEquals(Outcome.Failure(AppError.NotFound), repository.saveEdits("nothing", ECZEMA, emptyList()))
        repository.archive(other.id).value()
        assertEquals(invalid, repository.saveEdits(other.id, ECZEMA.copy(name = "Skin"), emptyList()))

        assertEquals(before, repository.metrics)
        assertEquals(listOf("Eczema", "Eczema"), repository.illnesses.map { it.name })
    }

    private companion object {
        val ECZEMA = IllnessDetails("Eczema", Accent.Rose, IdentityShape.Arch)
        val SCALE = MetricDetails(MetricType.Scale, "Itch", true, MetricDirection.Lower, null)
        val YES_NO = MetricDetails(MetricType.YesNo, "Flare today", false, MetricDirection.None, null)
        val COUNT = MetricDetails(MetricType.Count, "Rescue inhaler", true, MetricDirection.Lower, "puffs")
    }
}

internal fun <T> Outcome<T>.value(): T = when (this) {
    is Outcome.Success -> value
    is Outcome.Failure -> error("expected a success, got $error")
}

/** What a save stored; fails the test on a failure or a refused name. */
internal fun <T> Outcome<MetricSave<T>>.saved(): T = when (val result = value()) {
    is MetricSave.Saved -> result.value
    is MetricSave.NameTaken -> error("expected a save, got $result")
}
