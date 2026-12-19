package com.raddware.flaremap.core.data.sleep

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.ECZEMA
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.persons
import com.raddware.flaremap.core.data.illnesses.saved
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.value
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.hours

class RoomSleepRepositoryTest {
    private suspend fun SleepFixture.nights(personId: String, from: Long = 0, to: Long = TODAY) =
        (sleep.observeNights(personId, from, to).first() as Outcome.Success).value

    private suspend fun SleepFixture.naps(personId: String, from: Long = 0, to: Long = TODAY) =
        (sleep.observeNaps(personId, from, to).first() as Outcome.Success).value

    private suspend fun SleepFixture.saved(personId: String, details: NightDetails): Night =
        assertIs<SleepSave.Saved<Night>>(sleep.createNight(personId, details).value()).value

    @Test
    fun aNightBelongsToItsWakeDayInItsOwnZoneAndTheDurationIsRealTime() = withSleep { s ->
        val wake = utc(90, 20)
        val tokyo =
            NightDetails(wake - 8.hours, wake, "Asia/Tokyo", quality = 4, wakings = 2, tags = listOf(SleepTag.Screens))

        val night = s.saved(s.people.sam.id, tokyo)

        assertEquals(91L, night.wakeDay)
        assertEquals(listOf(night), s.nights(s.people.sam.id, 91, 91))
        assertEquals(emptyList(), s.nights(s.people.sam.id, 90, 90))
        assertEquals(8.hours, night.wake - night.bed)
        assertEquals(listOf(SleepTag.Screens), night.tags)
    }

    @Test
    fun aPersonHasOneNightPerWakeDayAndTheRefusalNamesIt() = withSleep { s ->
        val first = s.saved(s.people.sam.id, night(90))

        val again = s.sleep.createNight(s.people.sam.id, night(90, hours = 2, wakeHour = 12, wakeMinute = 0)).value()
        assertEquals(SleepSave.WakeDayTaken(first), again)
        assertEquals(1, s.database.count("night"))

        s.saved(s.people.alex.id, night(90))
        assertEquals(2, s.database.count("night"))
    }

    @Test
    fun aNightOrNapThatOverlapsAnotherIsRefusedNamingIt() = withSleep { s ->
        val sam = s.people.sam.id
        val first = s.saved(sam, night(90))
        val nap =
            assertIs<SleepSave.Saved<Nap>>(s.sleep.createNap(sam, NapDetails(utc(90, 14), 30, "UTC")).value()).value

        assertEquals(SleepSave.Overlaps(first), s.sleep.createNap(sam, NapDetails(utc(90, 6, 30), 20, "UTC")).value())
        assertEquals(SleepSave.Overlaps(nap), s.sleep.createNap(sam, NapDetails(utc(90, 14, 20), 20, "UTC")).value())
        assertEquals(SleepSave.Overlaps(nap), s.sleep.createNight(sam, night(91, hours = 20, wakeHour = 8)).value())
        assertEquals(SleepSave.Overlaps(first), s.sleep.createNight(sam, night(90, hours = 3, wakeHour = 2)).value())
        assertEquals(1, s.database.count("nap"))
        assertEquals(1, s.database.count("night"))
    }

    @Test
    fun entriesThatTouchDoNotOverlapAndOtherPeopleDoNotCount() = withSleep { s ->
        val sam = s.people.sam.id
        s.saved(sam, night(90))
        assertIs<SleepSave.Saved<Nap>>(s.sleep.createNap(sam, NapDetails(utc(90, 7), 20, "UTC")).value())
        assertIs<SleepSave.Saved<Nap>>(s.sleep.createNap(sam, NapDetails(utc(89, 22, 40), 20, "UTC")).value())
        assertIs<SleepSave.Saved<Nap>>(s.sleep.createNap(s.people.alex.id, NapDetails(utc(90, 3), 20, "UTC")).value())
    }

    @Test
    fun anEditMayKeepItsOwnTimesButNotRunIntoAnotherEntry() = withSleep { s ->
        val sam = s.people.sam.id
        val one = s.saved(sam, night(90))
        val two = s.saved(sam, night(92))

        val longer = assertIs<SleepSave.Saved<Night>>(s.sleep.updateNight(one.id, night(90, hours = 9)).value())
        assertEquals(utc(90, 7) - 9.hours, longer.value.bed)
        assertEquals(SleepSave.Overlaps(longer.value), s.sleep.updateNight(two.id, night(91, 23, 4)).value())
        assertEquals(listOf(longer.value, two), s.nights(sam))
    }

    @Test
    fun anEditCannotTakeTheWakeDayOfAnotherNight() = withSleep { s ->
        val sam = s.people.sam.id
        val one = s.saved(sam, night(90))
        val two = s.saved(sam, night(92))

        assertEquals(
            SleepSave.WakeDayTaken(two),
            s.sleep.updateNight(one.id, night(92, hours = 2, wakeHour = 20)).value(),
        )
        assertEquals(listOf(one, two), s.nights(sam))
    }

    @Test
    fun newNightsOnlyWithinThirtyDaysButAnyPastNightCanBeEdited() = withSleep { s ->
        val sam = s.people.sam.id
        assertEquals(Outcome.Failure(AppError.Invalid), s.sleep.createNight(sam, night(TODAY - 31)))
        assertEquals(Outcome.Failure(AppError.Invalid), s.sleep.createNight(sam, night(TODAY + 1)))
        val oldest = s.saved(sam, night(TODAY - 30))
        s.people.clock.now = utc(TODAY + 60, 12)

        assertEquals(Outcome.Failure(AppError.Invalid), s.sleep.createNight(sam, night(TODAY - 29)))
        val edited = s.sleep.updateNight(oldest.id, night(TODAY - 30).copy(quality = 2)).value()
        assertEquals(2, assertIs<SleepSave.Saved<Night>>(edited).value.quality)
        assertEquals(Outcome.Failure(AppError.Invalid), s.sleep.updateNight(oldest.id, night(TODAY - 31)))
    }

    @Test
    fun anInvalidNightIsInvalidAndAnUnknownPersonOrNightIsNotFound() = withSleep { s ->
        val sam = s.people.sam.id
        val backwards = night(TODAY).let { it.copy(wake = it.bed) }
        assertEquals(Outcome.Failure(AppError.Invalid), s.sleep.createNight(sam, backwards))
        assertEquals(Outcome.Failure(AppError.Invalid), s.sleep.createNight(sam, night(TODAY).copy(quality = 9)))
        assertEquals(Outcome.Failure(AppError.NotFound), s.sleep.createNight("nobody", night(TODAY)))
        assertEquals(Outcome.Failure(AppError.NotFound), s.sleep.updateNight("none", night(TODAY)))
        assertEquals(Outcome.Failure(AppError.NotFound), s.sleep.deleteNight("none"))
        assertEquals(
            Outcome.Failure(AppError.NotFound),
            s.sleep.createNap("nobody", NapDetails(utc(TODAY, 9), 20, "UTC")),
        )
        assertEquals(
            Outcome.Failure(AppError.NotFound),
            s.sleep.updateNap("none", NapDetails(utc(TODAY, 9), 20, "UTC")),
        )
        assertEquals(Outcome.Failure(AppError.NotFound), s.sleep.deleteNap("none"))
        assertEquals(Outcome.Failure(AppError.NotFound), s.sleep.prefill("nobody", TODAY))
        assertEquals(0, s.database.count("night"))
    }

    @Test
    fun theIllnessAWakingWasForMustBeThePersons() = withSleep { s ->
        val alexIllness = s.people.illnesses.create(s.people.alex.id, ECZEMA, emptyList()).saved()
        val samIllness = s.people.illnesses.create(s.people.sam.id, ECZEMA, emptyList()).saved()

        assertEquals(
            Outcome.Failure(AppError.Invalid),
            s.sleep.createNight(s.people.sam.id, night(90).copy(wokeForIllnessId = alexIllness.id)),
        )
        val night = s.saved(s.people.sam.id, night(90).copy(wokeForIllnessId = samIllness.id))
        assertEquals(samIllness.id, night.wokeForIllnessId)
        s.database.execute("DELETE FROM illness WHERE id = '${samIllness.id}'")
        assertEquals(listOf(null), s.nights(s.people.sam.id).map { it.wokeForIllnessId })
    }

    @Test
    fun anEditReplacesTheTagsAndDeleteRemovesTheNightAndItsTags() = withSleep { s ->
        val sam = s.people.sam.id
        val one = s.saved(sam, night(90).copy(tags = listOf(SleepTag.LateMeal, SleepTag.Caffeine)))
        assertEquals(2, s.database.count("night_tag"))

        s.sleep.updateNight(one.id, night(90).copy(tags = listOf(SleepTag.Screens))).value()
        assertEquals(listOf(SleepTag.Screens), s.nights(sam).single().tags)
        assertEquals(1, s.database.count("night_tag"))

        assertEquals(Outcome.Success(Unit), s.sleep.deleteNight(one.id))
        assertEquals(0, s.database.count("night_tag"))
        assertEquals(emptyList(), s.nights(sam))
    }

    @Test
    fun napsAreListedByDayAndCanBeEditedAndDeleted() = withSleep { s ->
        val sam = s.people.sam.id
        val nap =
            assertIs<SleepSave.Saved<Nap>>(s.sleep.createNap(sam, NapDetails(utc(90, 14), 30, "UTC")).value()).value
        s.sleep.createNap(sam, NapDetails(utc(100, 14), 30, "UTC")).value()
        assertEquals(listOf(nap), s.naps(sam, 90, 95))

        val moved = s.sleep.updateNap(nap.id, NapDetails(utc(90, 15), 45, "UTC")).value()
        assertEquals(45, assertIs<SleepSave.Saved<Nap>>(moved).value.minutes)
        assertEquals(Outcome.Success(Unit), s.sleep.deleteNap(nap.id))
        assertEquals(1, s.database.count("nap"))
    }

    @Test
    fun everyTableCarriesThePersonAndGoesWhenThePersonDoes() = withSleep { s ->
        val sam = s.people.sam.id
        s.saved(sam, night(90).copy(tags = listOf(SleepTag.Screens)))
        s.sleep.createNap(sam, NapDetails(utc(91, 14), 30, "UTC")).value()
        s.workDays.set(sam, WEEKDAYS).value()
        s.saved(s.people.alex.id, night(90))

        assertEquals(listOf(sam, s.people.alex.id), s.database.persons("night"))
        assertEquals(listOf(sam), s.database.persons("night_tag"))
        assertEquals(listOf(sam), s.database.persons("nap"))
        assertEquals(listOf(sam), s.database.persons("person_setting"))

        assertEquals(Outcome.Success(Unit), s.people.people.delete(sam))
        assertEquals(1, s.database.count("night"))
        assertEquals(0, s.database.count("night_tag"))
        assertEquals(0, s.database.count("nap"))
        assertEquals(0, s.database.count("person_setting"))
    }

    @Test
    fun theLabelIsStoredWhenTheNightIsRecordedAndNeverChanges() = withSleep { s ->
        val sam = s.people.sam.id
        val before = s.saved(sam, night(TODAY - 9))
        s.workDays.set(sam, WEEKDAYS).value()
        val monday = s.saved(sam, night(TODAY - 5))
        val saturday = s.saved(sam, night(TODAY))
        val sunday = s.saved(sam, night(TODAY - 6))

        assertEquals(
            listOf(null, DayKind.Work, DayKind.Free, DayKind.Free),
            listOf(before, monday, saturday, sunday).map { it.dayKind },
        )

        s.workDays.set(sam, setOf(Weekday.Saturday)).value()
        s.sleep.updateNight(monday.id, night(TODAY - 5).copy(quality = 3)).value()
        assertEquals(
            listOf(DayKind.Work),
            s.nights(sam, TODAY - 5, TODAY - 5).map { it.dayKind },
        )
        val later = s.saved(sam, night(TODAY - 1))
        assertEquals(DayKind.Free, later.dayKind)
    }

    @Test
    fun anUnreadableStoredLabelOrTagIsAStorageError() = withSleep { s ->
        val sam = s.people.sam.id
        s.saved(sam, night(90))
        s.database.execute("UPDATE night SET day_kind = 'weekend'")
        assertEquals(Outcome.Failure(AppError.Storage), s.sleep.observeNights(sam, 0, TODAY).first())
        assertEquals(Outcome.Failure(AppError.Storage), s.sleep.prefill(sam, TODAY))
    }
}
