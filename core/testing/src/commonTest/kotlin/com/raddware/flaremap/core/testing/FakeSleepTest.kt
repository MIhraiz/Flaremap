package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.sleep.DayKind
import com.raddware.flaremap.core.data.sleep.NapDetails
import com.raddware.flaremap.core.data.sleep.Night
import com.raddware.flaremap.core.data.sleep.NightDetails
import com.raddware.flaremap.core.data.sleep.SleepPrefill
import com.raddware.flaremap.core.data.sleep.SleepSave
import com.raddware.flaremap.core.data.sleep.Weekday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class FakeSleepTest {
    private val today = 100L
    private val clock = TestClock(Instant.fromEpochMilliseconds(0) + today.days + 12.hours)
    private val data = FakeSleepData()
    private val sleep = FakeSleepRepository(data, clock)
    private val workDays = FakeWorkDaysRepository(data)

    private fun at(day: Long, hour: Int) = Instant.fromEpochMilliseconds(0) + day.days + hour.hours

    private fun night(wakeDay: Long, hours: Int = 8) = NightDetails(at(wakeDay, 7) - hours.hours, at(wakeDay, 7), "UTC")

    private suspend fun saved(details: NightDetails): Night =
        assertIs<SleepSave.Saved<Night>>((sleep.createNight("p1", details) as Outcome.Success).value).value

    @Test
    fun aNightBelongsToItsWakeDayHasOnePerDayAndIsLabelledWhenRecorded() = runTest {
        val before = saved(night(90))
        workDays.set("p1", setOf(Weekday.Monday, Weekday.Tuesday, Weekday.Wednesday, Weekday.Thursday, Weekday.Friday))
        val monday = saved(night(95))
        val saturday = saved(night(100))

        assertEquals(listOf(null, DayKind.Work, DayKind.Free), listOf(before, monday, saturday).map { it.dayKind })
        assertEquals(
            SleepSave.WakeDayTaken(monday),
            (sleep.createNight("p1", NightDetails(at(95, 12), at(95, 14), "UTC")) as Outcome.Success).value,
        )

        workDays.set("p1", setOf(Weekday.Saturday))
        sleep.updateNight(monday.id, night(95, hours = 6))
        assertEquals(DayKind.Work, data.nights.first { it.id == monday.id }.dayKind)
    }

    @Test
    fun overlapsAreRefusedNamingTheEntryAndTouchingIsAllowed() = runTest {
        val first = saved(night(95))
        val overlap = sleep.createNap("p1", NapDetails(at(95, 6), 120, "UTC"))
        assertEquals(Outcome.Success(SleepSave.Overlaps(first)), overlap)
        assertIs<SleepSave.Saved<*>>((sleep.createNap("p1", NapDetails(at(95, 7), 30, "UTC")) as Outcome.Success).value)
        assertEquals(1, data.naps.size)
    }

    @Test
    fun theWindowAppliesToNewNightsOnlyAndUnknownThingsAreNotFound() = runTest {
        assertEquals(Outcome.Failure(AppError.Invalid), sleep.createNight("p1", night(69)))
        val old = saved(night(70))
        clock.advanceBy(60.days)
        assertIs<SleepSave.Saved<*>>((sleep.updateNight(old.id, night(70, hours = 9)) as Outcome.Success).value)
        assertEquals(Outcome.Failure(AppError.NotFound), sleep.deleteNight("none"))
        val people = FakePersonRepository()
        assertEquals(
            Outcome.Failure(AppError.NotFound),
            FakeSleepRepository(data, clock, people = people).createNight("nobody", night(160)),
        )
    }

    @Test
    fun prefillIsTheDefaultUntilThreeNightsOfTheKindExist() = runTest {
        assertEquals(SleepPrefill(23 * 60, 7 * 60, 0), (sleep.prefill("p1", today) as Outcome.Success).value)
        repeat(3) { saved(night(90L + it)) }
        assertEquals(SleepPrefill(23 * 60, 7 * 60, 3), (sleep.prefill("p1", today) as Outcome.Success).value)
        assertEquals(
            listOf(90L, 91L, 92L),
            sleep.observeNights("p1", 0, today).first().let { (it as Outcome.Success).value }.map { it.wakeDay },
        )
    }

    @Test
    fun aFailureMakesEveryCallFailAndAFlowEmitItOnce() = runTest {
        data.failure = AppError.Storage
        assertEquals(Outcome.Failure(AppError.Storage), sleep.createNight("p1", night(95)))
        assertEquals(Outcome.Failure(AppError.Storage), workDays.set("p1", emptySet()))
        assertEquals(
            listOf<Outcome<Any>>(Outcome.Failure(AppError.Storage)),
            sleep.observeNaps("p1", 0, today).toList(),
        )
    }
}
