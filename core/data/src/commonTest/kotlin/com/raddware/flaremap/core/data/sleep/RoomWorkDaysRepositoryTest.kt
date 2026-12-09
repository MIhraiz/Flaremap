package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.people.execute
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomWorkDaysRepositoryTest {
    private suspend fun SleepFixture.current(personId: String) = workDays.observe(personId).first()

    @Test
    fun theWorkDaysAreNotSetUntilThePersonSetsThemAndEachPersonHasTheirOwn() = withSleep { s ->
        assertEquals(Outcome.Success(null), s.current(s.people.sam.id))

        assertEquals(Outcome.Success(Unit), s.workDays.set(s.people.sam.id, WEEKDAYS))

        assertEquals(Outcome.Success(WEEKDAYS), s.current(s.people.sam.id))
        assertEquals(Outcome.Success(null), s.current(s.people.alex.id))
    }

    @Test
    fun anySetIsAllowedIncludingNoneAndAllSevenAndItCanBeChanged() = withSleep { s ->
        val sam = s.people.sam.id
        s.workDays.set(sam, emptySet())
        assertEquals(Outcome.Success(emptySet()), s.current(sam))
        s.workDays.set(sam, Weekday.entries.toSet())
        assertEquals(Outcome.Success(Weekday.entries.toSet()), s.current(sam))
        s.workDays.set(sam, setOf(Weekday.Sunday, Weekday.Tuesday))
        assertEquals(Outcome.Success(setOf(Weekday.Tuesday, Weekday.Sunday)), s.current(sam))
    }

    @Test
    fun anUnknownPersonIsNotFoundAndNothingIsStored() = withSleep { s ->
        assertEquals(Outcome.Failure(AppError.NotFound), s.workDays.set("nobody", WEEKDAYS))
        assertEquals(0, s.database.count("person_setting"))
    }

    @Test
    fun anUnreadableStoredValueIsAStorageError() = withSleep { s ->
        s.workDays.set(s.people.sam.id, WEEKDAYS)
        s.database.execute("UPDATE person_setting SET value = '1,9'")
        assertEquals(Outcome.Failure(AppError.Storage), s.current(s.people.sam.id))
    }
}
