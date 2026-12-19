package com.raddware.flaremap.core.data.illnesses

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.people.withDatabase
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

class IllnessSaveEditsTest {
    @Test
    fun anEditSavesTheDetailsTheOrderRequiredAndNewMetricsAndRetiresTheOnesLeftOut() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, FLARE_TODAY, PUFFS)).saved()
        val (itch, flare, puffs) = f.metrics.observeActive(illness.id).first().value()
        f.clock.advanceBy(5.seconds)
        val rash = MetricDetails(MetricType.Scale, " Rash ", false, MetricDirection.Lower, null)

        val saved = f.illnesses.saveEdits(
            illness.id,
            IllnessDetails(" Skin ", Accent.Blue, IdentityShape.Pill),
            listOf(
                EditedMetric(puffs.id, PUFFS.copy(required = false)),
                EditedMetric(null, rash),
                EditedMetric(itch.id, ITCH.copy(name = "Itching")),
            ),
        )

        assertEquals(Outcome.Success(MetricSave.Saved(Unit)), saved)
        val stored = f.illnesses.observe(illness.id).first().value()
        assertEquals(
            Triple("Skin", Accent.Blue, IdentityShape.Pill),
            stored?.let { Triple(it.name, it.accent, it.shape) },
        )
        val active = f.metrics.observeActive(illness.id).first().value()
        assertEquals(listOf(puffs.id, itch.id), listOf(active[0].id, active[2].id))
        assertEquals(false, active[1].id in listOf(itch.id, flare.id, puffs.id))
        assertEquals(listOf("Rescue inhaler", "Rash", "Itching"), active.map { it.name })
        assertEquals(listOf(false, false, true), active.map { it.required })
        assertEquals(listOf(0, 1, 2), active.map { it.position })
        val retired = f.metrics.metric(flare.id).value()
        assertEquals(START + 5.seconds, retired.retiredAt)
        assertEquals(listOf(f.sam.id, f.sam.id, f.sam.id, f.sam.id), database.metricOwners(illness.id))
    }

    @Test
    fun aTypeOrUnitChangeRetiresTheMetricAndItsReplacementTakesItsNewPlace() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS)).saved()
        val (itch, puffs) = f.metrics.observeActive(illness.id).first().value()

        val saved = f.illnesses.saveEdits(
            illness.id,
            ECZEMA,
            listOf(EditedMetric(puffs.id, PUFFS.copy(unit = "doses")), EditedMetric(itch.id, ITCH)),
        )

        assertEquals(Outcome.Success(MetricSave.Saved(Unit)), saved)
        val active = f.metrics.observeActive(illness.id).first().value()
        assertEquals(listOf("doses", null), active.map { it.unit })
        assertEquals(listOf(puffs.id, null), active.map { it.replacesMetricId })
        assertEquals(itch.id, active[1].id)
        assertEquals(listOf(0, 1), active.map { it.position })
        assertEquals("puffs", f.metrics.metric(puffs.id).value().unit)
        assertEquals(true, f.metrics.metric(puffs.id).value().isRetired)
    }

    @Test
    fun aRefusedEditStoresNothing() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS)).saved()
        val other = f.illnesses.create(f.sam.id, ECZEMA, listOf(FLARE_TODAY)).saved()
        val (itch, puffs) = f.metrics.observeActive(illness.id).first().value()
        val foreign = f.metrics.observeActive(other.id).first().value().single()
        val retiredLater = f.metrics.add(illness.id, FLARE_TODAY).saved()
        f.metrics.remove(retiredLater.id).value()
        val before = f.metrics.observeAll(illness.id).first().value()
        val invalid = Outcome.Failure(AppError.Invalid)

        assertEquals(invalid, f.illnesses.saveEdits(illness.id, ECZEMA.copy(name = " "), listOf()))
        assertEquals(
            invalid,
            f.illnesses.saveEdits(illness.id, ECZEMA, listOf(EditedMetric(null, ITCH.copy(name = "")))),
        )
        assertEquals(
            invalid,
            f.illnesses.saveEdits(illness.id, ECZEMA, listOf(EditedMetric(itch.id, ITCH), EditedMetric(itch.id, ITCH))),
        )
        assertEquals(invalid, f.illnesses.saveEdits(illness.id, ECZEMA, listOf(EditedMetric(foreign.id, FLARE_TODAY))))
        assertEquals(
            invalid,
            f.illnesses.saveEdits(illness.id, ECZEMA, listOf(EditedMetric(retiredLater.id, FLARE_TODAY))),
        )
        assertEquals(Outcome.Failure(AppError.NotFound), f.illnesses.saveEdits("nothing", ECZEMA, listOf()))
        f.illnesses.archive(other.id).value()
        assertEquals(invalid, f.illnesses.saveEdits(other.id, ECZEMA.copy(name = "Skin"), listOf()))

        assertEquals(before, f.metrics.observeAll(illness.id).first().value())
        assertEquals(listOf(itch.id, puffs.id), f.metrics.observeActive(illness.id).first().value().map { it.id })
        assertEquals("Eczema", f.illnesses.observe(other.id).first().value()?.name)
        assertEquals(1, f.metrics.observeActive(other.id).first().value().size)
    }

    @Test
    fun anUnreadableMetricIsAStorageFailureAndNothingIsWritten() = withDatabase { database ->
        val f = fixture(database)
        val illness = f.illnesses.create(f.sam.id, ECZEMA, listOf(ITCH, PUFFS)).saved()
        val (itch, puffs) = f.metrics.observeActive(illness.id).first().value()
        database.execute("UPDATE metric SET type = 'hologram' WHERE id = '${puffs.id}'")

        val saved = f.illnesses.saveEdits(
            illness.id,
            ECZEMA.copy(name = "Skin"),
            listOf(EditedMetric(itch.id, ITCH.copy(name = "Itching")), EditedMetric(puffs.id, PUFFS)),
        )

        assertEquals(Outcome.Failure(AppError.Storage), saved)
        assertEquals("Eczema", f.illnesses.observe(illness.id).first().value()?.name)
        assertEquals("Itch", f.metrics.metric(itch.id).value().name)
        assertNull(f.metrics.metric(itch.id).value().retiredAt)
    }
}
