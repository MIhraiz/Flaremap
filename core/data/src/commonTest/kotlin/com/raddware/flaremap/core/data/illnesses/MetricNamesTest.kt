package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals

/** One illness never has two active metrics with one name (owner, 2026-12-19, S856); a refusal stores nothing. */
class MetricNamesTest {
    private fun taken(name: String) = Outcome.Success(MetricSave.NameTaken(name))

    @Test
    fun anIllnessIsNotCreatedWithTwoMetricsOfOneName() = withDatabase { database ->
        val f = fixture(database)

        val refused = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS, FLARE_TODAY.copy(name = " itch ")))

        assertEquals(taken("itch"), refused)
        assertEquals(emptyList(), database.ids("illness"))
        assertEquals(emptyList(), database.ids("metric"))
    }

    @Test
    fun anEditWithTwoMetricsOfOneNameStoresNothing() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS)).saved()
        val (itch, puffs) = f.metrics.observeActive(illness.id).first().value()
        val before = f.metrics.observeAll(illness.id).first().value()
        val renamed = ECZEMA.copy(name = "Skin")

        val twoStored = listOf(EditedMetric(itch.id, ITCH), EditedMetric(puffs.id, PUFFS.copy(name = "ITCH")))
        assertEquals(taken("ITCH"), f.illnesses.saveEdits(illness.id, renamed, twoStored))
        val oneNew = listOf(EditedMetric(itch.id, ITCH), EditedMetric(null, FLARE_TODAY.copy(name = "itch")))
        assertEquals(taken("itch"), f.illnesses.saveEdits(illness.id, renamed, oneNew))

        assertEquals(before, f.metrics.observeAll(illness.id).first().value())
        assertEquals("Eczema", f.illnesses.observe(illness.id).first().value()?.name)
    }

    /** The edit's list is all that stays active, so a name may move from one metric to another in one save. */
    @Test
    fun aNameMayMoveBetweenMetricsAndFromOneLeftOutInOneEdit() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS, FLARE_TODAY)).saved()
        val (itch, puffs) = f.metrics.observeActive(illness.id).first().value()

        f.illnesses.saveEdits(
            illness.id,
            ECZEMA,
            listOf(
                EditedMetric(itch.id, ITCH.copy(name = PUFFS.name)),
                EditedMetric(puffs.id, PUFFS.copy(name = ITCH.name)),
                EditedMetric(null, FLARE_TODAY),
            ),
        ).saved()

        val names = f.metrics.observeActive(illness.id).first().value().map { it.name }
        assertEquals(listOf("Rescue inhaler", "Itch", "Flare today"), names)
    }

    @Test
    fun aMetricIsNotAddedOrRenamedToTheNameOfAnotherActiveOne() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS)).saved()
        val puffs = f.metrics.observeActive(illness.id).first().value().last()
        val before = f.metrics.observeAll(illness.id).first().value()

        assertEquals(taken("ITCH"), f.metrics.add(illness.id, FLARE_TODAY.copy(name = " ITCH ")))
        assertEquals(taken("itch"), f.metrics.update(puffs.id, PUFFS.copy(name = "itch")))
        assertEquals(taken("itch"), f.metrics.update(puffs.id, PUFFS.copy(name = "itch", unit = "doses")))

        assertEquals(before, f.metrics.observeAll(illness.id).first().value())
    }

    /** A metric's own name, a retired metric's and another illness's are free. */
    @Test
    fun onlyTheOtherActiveMetricsOfTheIllnessCount() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS)).saved()
        f.illnesses.create(f.sam.id, ECZEMA, listOf(FLARE_TODAY)).saved()
        val (itch, puffs) = f.metrics.observeActive(illness.id).first().value()

        assertEquals("ITCH", f.metrics.update(itch.id, ITCH.copy(name = "ITCH")).saved().name)
        assertEquals(PUFFS.name, f.metrics.update(puffs.id, PUFFS.copy(unit = "doses")).saved().name)
        f.metrics.remove(itch.id).value()
        assertEquals("Itch", f.metrics.add(illness.id, ITCH).saved().name)
        assertEquals("Flare today", f.metrics.add(illness.id, FLARE_TODAY).saved().name)
    }

    /** An illness stored with two metrics of one name before the rule still opens, and can be put right either way. */
    @Test
    fun anIllnessThatAlreadyRepeatsANameOpensAndIsFixedByARenameOrARemoval() = withDatabase { database ->
        val f = fixture(database)
        for (fix in listOf("rename", "remove")) {
            val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS)).saved()
            database.execute("UPDATE metric SET name = 'Itch' WHERE illness_id = '${illness.id}'")
            val (first, second) = f.metrics.observeActive(illness.id).first().value()
            assertEquals(listOf("Itch", "Itch"), listOf(first.name, second.name))

            val edit = listOf(EditedMetric(first.id, ITCH)) +
                if (fix == "rename") listOf(EditedMetric(second.id, PUFFS)) else emptyList()
            f.illnesses.saveEdits(illness.id, ECZEMA, edit).saved()

            val names = f.metrics.observeActive(illness.id).first().value().map { it.name }
            assertEquals(if (fix == "rename") listOf("Itch", "Rescue inhaler") else listOf("Itch"), names, fix)
        }
    }
}
