package com.raddware.flaremap.core.data.checkin

import androidx.room3.useReaderConnection
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.flare.FlareFixture
import com.raddware.flaremap.core.data.flare.withFlare
import com.raddware.flaremap.core.data.illnesses.ITCH
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.saved
import com.raddware.flaremap.core.data.people.applicationScope
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** An illness has one entry a day, in the database as well (owner, 2026-12-10, "Database too"). */
class OneEntryPerDayTest {
    private suspend fun AppDatabase.entryDays(): List<Long> = useReaderConnection { connection ->
        connection.usePrepared("SELECT local_day FROM illness_entry ORDER BY local_day") { statement ->
            buildList { while (statement.step()) add(statement.getLong(0)) }
        }
    }

    private suspend fun FlareFixture.secondIllness(): String = people.illnesses.create(
        people.sam.id,
        IllnessDetails("Asthma", Accent.Rose, IdentityShape.Arch),
        listOf(ITCH),
    ).saved().id

    private fun FlareFixture.sheetOf(illnessId: String, day: Long) = sheet(day, 5.0).let { details ->
        details.copy(entries = details.entries.map { it.copy(illnessId = illnessId, readings = emptyList()) })
    }

    @Test
    fun `a second entry for an illness on a day is refused and nothing is saved`() = withFlare { f ->
        val first = f.log(90, 4.0)

        val result = f.checkIns.create(f.people.sam.id, f.sheet(90, 9.0))

        assertEquals(Outcome.Success(CheckInSave.EntryTaken(f.illnessId, 90, first.id)), result)
        assertEquals(1, f.database.count("check_in"))
        assertEquals(1, f.database.count("metric_value"))
    }

    @Test
    fun `another day or another illness on the same day is allowed`() = withFlare { f ->
        f.log(90, 4.0)
        val other = f.secondIllness()

        f.log(91, 4.0)
        f.checkIns.create(f.people.sam.id, f.sheetOf(other, 90)).saved()

        assertEquals(listOf(90L, 90L, 91L), f.database.entryDays())
    }

    @Test
    fun `an entry takes the day of its sheet and moves with it`() = withFlare { f ->
        val sheet = f.log(90, 4.0)

        f.checkIns.update(sheet.id, f.sheet(93, 4.0)).saved()

        assertEquals(listOf(93L), f.database.entryDays())
    }

    @Test
    fun `a sheet moved onto a taken day is refused and stays where it was`() = withFlare { f ->
        val first = f.log(90, 4.0)
        val second = f.log(91, 6.0)

        val result = f.checkIns.update(second.id, f.sheet(90, 6.0))

        assertEquals(Outcome.Success(CheckInSave.EntryTaken(f.illnessId, 90, first.id)), result)
        assertEquals(listOf(90L, 91L), f.database.entryDays())
        assertEquals(91L, f.checkIns.entryOn(f.people.sam.id, f.illnessId, 91).value()?.localDay)
    }

    @Test
    fun `a sheet can be edited on its own day and an illness added that is free`() = withFlare { f ->
        val sheet = f.log(90, 4.0)
        val other = f.secondIllness()
        val both = f.sheet(90, 5.0).let {
            it.copy(entries = it.entries + EntryDetails(other, EntrySource.Sheet, emptyList()))
        }

        f.checkIns.update(sheet.id, both).saved()

        assertEquals(listOf(90L, 90L), f.database.entryDays())
    }

    @Test
    fun `adding an illness that has an entry that day to a sheet is refused`() = withFlare { f ->
        val other = f.secondIllness()
        val taken = f.checkIns.create(f.people.sam.id, f.sheetOf(other, 90)).saved()
        val sheet = f.log(90, 4.0)
        val both = f.sheet(90, 5.0).let {
            it.copy(entries = it.entries + EntryDetails(other, EntrySource.Sheet, emptyList()))
        }

        val result = f.checkIns.update(sheet.id, both)

        assertEquals(Outcome.Success(CheckInSave.EntryTaken(other, 90, taken.id)), result)
        assertEquals(1, f.checkIns.observe(sheet.id).first().value()?.entries?.size)
    }

    @Test
    fun `entryOn gives the sheet of that person illness and day`() = withFlare { f ->
        val sheet = f.log(90, 4.0)

        assertEquals(sheet, f.checkIns.entryOn(f.people.sam.id, f.illnessId, 90).value())
        assertNull(f.checkIns.entryOn(f.people.sam.id, f.illnessId, 91).value())
        assertNull(f.checkIns.entryOn(f.people.alex.id, f.illnessId, 90).value())
    }

    @Test
    fun `the database itself refuses a second entry`() = withFlare { f ->
        f.log(90, 4.0)

        assertFailsWith<Exception> {
            f.database.execute(
                "INSERT INTO illness_entry (id, person_id, check_in_id, illness_id, local_day, source) " +
                    "SELECT 'dup', person_id, check_in_id, illness_id, local_day, source FROM illness_entry",
            )
        }
    }

    @Test
    fun `a refused update runs no detection`() = withFlare { f ->
        val first = f.log(90, 8.0)
        val second = f.log(91, 2.0)
        var calls = 0
        val counting = RoomCheckInRepository(
            f.database.checkInDao(),
            SequentialIdGenerator("y"),
            f.people.clock,
            applicationScope(),
            EntryWriteListener { _, _, _ ->
                calls++
                Outcome.Success(Unit)
            },
            RoomTransactionRunner(f.database),
        )

        val result = counting.update(second.id, f.sheet(90, 2.0))

        assertEquals(Outcome.Success(CheckInSave.EntryTaken(f.illnessId, 90, first.id)), result)
        assertEquals(0, calls)
        assertEquals(8.0, f.episodes().single().peak)
    }

    @Test
    fun `a refused write runs no detection`() = withFlare { f ->
        f.log(90, 8.0)
        var calls = 0
        val counting = RoomCheckInRepository(
            f.database.checkInDao(),
            SequentialIdGenerator("z"),
            f.people.clock,
            applicationScope(),
            EntryWriteListener { _, _, _ ->
                calls++
                Outcome.Success(Unit)
            },
            RoomTransactionRunner(f.database),
        )

        counting.create(f.people.sam.id, f.sheet(90, 2.0))

        assertEquals(0, calls)
        assertEquals(8.0, f.episodes().single().peak)
    }
}
