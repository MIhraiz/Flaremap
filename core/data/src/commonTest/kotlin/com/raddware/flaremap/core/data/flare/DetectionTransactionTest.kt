package com.raddware.flaremap.core.data.flare

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.checkin.EntryWriteListener
import com.raddware.flaremap.core.data.checkin.RoomCheckInRepository
import com.raddware.flaremap.core.data.checkin.RoomTransactionRunner
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A check-in write and the detection after it are one transaction: a failed detection keeps neither. */
class DetectionTransactionTest {
    private val storage = Outcome.Failure(AppError.Storage)

    private fun TestScope.failingRepository(f: FlareFixture) = RoomCheckInRepository(
        f.database.checkInDao(),
        SequentialIdGenerator("f"),
        f.people.clock,
        applicationScope(),
        EntryWriteListener { _, _, _ -> storage },
        RoomTransactionRunner(f.database),
    )

    @Test
    fun `a failed detection keeps no new sheet`() = withFlare { f ->
        val repository = failingRepository(f)

        assertEquals(storage, repository.create(f.people.sam.id, f.sheet(90, 8.0)))

        assertEquals(0, f.database.count("check_in"))
        assertEquals(0, f.database.count("illness_entry"))
        assertEquals(0, f.database.count("metric_value"))
    }

    @Test
    fun `a failed detection keeps no edit`() = withFlare { f ->
        val sheet = f.log(90, 8.0)
        val repository = failingRepository(f)

        assertEquals(storage, repository.update(sheet.id, f.sheet(90, 3.0)))

        val kept = f.checkIns.observe(sheet.id).first().value()
        assertEquals(sheet, kept)
        assertEquals(1, f.episodes().size)
    }

    @Test
    fun `a failed detection keeps the day of the sheet and of its entry`() = withFlare { f ->
        val sheet = f.log(90, 8.0)
        val repository = failingRepository(f)

        assertEquals(storage, repository.update(sheet.id, f.sheet(93, 8.0)))

        assertEquals(sheet, f.checkIns.entryOn(f.people.sam.id, f.illnessId, 90).value())
        assertNull(f.checkIns.entryOn(f.people.sam.id, f.illnessId, 93).value())
    }

    @Test
    fun `a failed detection keeps no delete`() = withFlare { f ->
        val sheet = f.log(90, 8.0)
        val repository = failingRepository(f)

        assertEquals(storage, repository.delete(sheet.id))

        assertEquals(1, f.database.count("check_in"))
        assertEquals(1, f.episodes().size)
    }
}
