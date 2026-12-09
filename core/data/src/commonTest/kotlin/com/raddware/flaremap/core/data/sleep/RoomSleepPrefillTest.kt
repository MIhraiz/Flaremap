package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.data.people.value
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomSleepPrefillTest {
    private val default = SleepPrefill(23 * 60, 7 * 60, 0)

    private suspend fun SleepFixture.night(personId: String, day: Long, bedHour: Int, wakeHour: Int) {
        val wake = utc(day, wakeHour)
        val bed = if (bedHour > wakeHour) utc(day - 1, bedHour) else utc(day, bedHour)
        sleep.createNight(personId, NightDetails(bed, wake, "UTC")).value()
    }

    @Test
    fun withoutThreeLoggedNightsTheDefaultIsUsed() = withSleep { s ->
        val sam = s.people.sam.id
        s.workDays.set(sam, WEEKDAYS).value()
        assertEquals(default, s.sleep.prefill(sam, TODAY - 5).value())
        s.night(sam, TODAY - 5, 22, 6)
        s.night(sam, TODAY - 4, 22, 6)
        assertEquals(default, s.sleep.prefill(sam, TODAY - 5).value())

        s.night(sam, TODAY - 3, 22, 6)
        assertEquals(SleepPrefill(22 * 60, 6 * 60, 3), s.sleep.prefill(sam, TODAY - 5).value())
    }

    @Test
    fun onlyNightsOfTheSameKindCountAndTheMedianIsUsed() = withSleep { s ->
        val sam = s.people.sam.id
        s.workDays.set(sam, WEEKDAYS).value()
        // Weekday nights (work): wake days TODAY-5 to TODAY-1 are Monday to Friday.
        s.night(sam, TODAY - 5, 22, 6)
        s.night(sam, TODAY - 4, 23, 7)
        s.night(sam, TODAY - 3, 23, 6)
        // Weekend nights (free), not counted for a work day.
        s.night(sam, TODAY - 6, 1, 10)
        s.night(sam, TODAY, 2, 11)

        assertEquals(SleepPrefill(23 * 60, 6 * 60, 3), s.sleep.prefill(sam, TODAY - 5).value())
        assertEquals(default, s.sleep.prefill(sam, TODAY).value())
    }

    @Test
    fun onlyTheLastFourteenNightsOfTheKindCount() = withSleep { s ->
        val sam = s.people.sam.id
        s.workDays.set(sam, Weekday.entries.toSet()).value()
        (0L..6L).forEach { s.night(sam, TODAY - it, 22, 6) }
        (7L..13L).forEach { s.night(sam, TODAY - it, 23, 6) }
        (14L..21L).forEach { s.night(sam, TODAY - it, 2, 6) }

        assertEquals(SleepPrefill(22 * 60 + 30, 6 * 60, 14), s.sleep.prefill(sam, TODAY).value())
    }

    @Test
    fun withoutWorkDaysAllNightsCount() = withSleep { s ->
        val sam = s.people.sam.id
        repeat(3) { s.night(sam, TODAY - it, 22, 6) }
        assertEquals(SleepPrefill(22 * 60, 6 * 60, 3), s.sleep.prefill(sam, TODAY).value())
    }

    @Test
    fun anotherPersonsNightsDoNotCount() = withSleep { s ->
        repeat(3) { s.night(s.people.alex.id, TODAY - it, 22, 6) }
        assertEquals(default, s.sleep.prefill(s.people.sam.id, TODAY).value())
    }
}
