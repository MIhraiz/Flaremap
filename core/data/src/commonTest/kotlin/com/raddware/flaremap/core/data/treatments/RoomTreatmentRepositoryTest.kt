package com.raddware.flaremap.core.data.treatments

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.ECZEMA
import com.raddware.flaremap.core.data.illnesses.count
import com.raddware.flaremap.core.data.illnesses.persons
import com.raddware.flaremap.core.data.illnesses.saved
import com.raddware.flaremap.core.data.people.execute
import com.raddware.flaremap.core.data.people.value
import com.raddware.flaremap.core.data.sleep.TODAY
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.sleep.utc
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoomTreatmentRepositoryTest {
    private suspend fun TreatmentFixture.listed(personId: String) =
        (treatments.observe(personId).first() as Outcome.Success).value

    private suspend fun TreatmentFixture.doses(personId: String, from: Long = 0, to: Long = TODAY) =
        (treatments.observeDoses(personId, from, to).first() as Outcome.Success).value

    private suspend fun TreatmentFixture.samCream(personId: String = people.sam.id) =
        treatments.create(personId, cream()).value()

    private suspend fun TreatmentFixture.mark(
        id: String,
        day: Long,
        minute: Int,
        status: DoseStatus = DoseStatus.Taken,
    ) = treatments.mark(id, day, minute, status, "UTC")

    @Test
    fun aTreatmentIsStoredWithItsTimesWeekdaysAndLinks() = withTreatments { t ->
        val illness = t.people.illnesses.create(t.people.sam.id, ECZEMA, emptyList()).saved()
        val details = cream(times = listOf(EVENING, MORNING), weekdays = setOf(Weekday.Monday, Weekday.Friday))
            .copy(doseNote = " both arms ", reminderOn = true, illnessIds = listOf(illness.id), stopDay = TODAY + 5)

        val created = t.treatments.create(t.people.sam.id, details).value()

        assertEquals(listOf(MORNING, EVENING), created.times)
        assertEquals("both arms", created.doseNote)
        assertEquals(listOf(created), t.listed(t.people.sam.id))
        assertEquals(emptyList(), t.listed(t.people.alex.id))
        assertEquals(setOf(Weekday.Monday, Weekday.Friday), created.weekdays)
        assertEquals(listOf(illness.id), created.illnessIds)
        assertEquals(true, created.reminderOn)
        assertEquals(TODAY + 5, created.stopDay)
    }

    @Test
    fun anAsNeededTreatmentHasNoTimesAndNoReminder() = withTreatments { t ->
        val created = t.treatments.create(t.people.sam.id, asNeeded().copy(reminderOn = true)).value()

        assertEquals(Triple(true, emptyList<Int>(), false), Triple(created.asNeeded, created.times, created.reminderOn))
        assertEquals(0, t.database.count("treatment_time"))
    }

    @Test
    fun badTreatmentsAreInvalidAndUnknownThingsAreNotFound() = withTreatments { t ->
        val alexIllness = t.people.illnesses.create(t.people.alex.id, ECZEMA, emptyList()).saved()
        val sam = t.people.sam.id

        assertEquals(Outcome.Failure(AppError.Invalid), t.treatments.create(sam, cream(times = emptyList())))
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            t.treatments.create(sam, cream().copy(illnessIds = listOf(alexIllness.id))),
        )
        assertEquals(
            Outcome.Failure(AppError.Invalid),
            t.treatments.create(sam, cream().copy(illnessIds = listOf("missing"))),
        )
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.create("nobody", cream()))
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.update("none", cream()))
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.delete("none"))
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.doseCount("none"))
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.deleteDose("none"))
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.isMarked("none", TODAY, MORNING))
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.next("nobody", "UTC"))
        assertEquals(0, t.database.count("treatment"))
    }

    @Test
    fun anUpdateReplacesTimesAndLinksAndKeepsTheLoggedDoses() = withTreatments { t ->
        val illness = t.people.illnesses.create(t.people.sam.id, ECZEMA, emptyList()).saved()
        val created = t.treatments.create(t.people.sam.id, cream().copy(illnessIds = listOf(illness.id))).value()
        t.mark(created.id, TODAY, MORNING).value()

        val updated = t.treatments.update(created.id, cream(times = listOf(12 * 60)).copy(name = "Lotion")).value()

        assertEquals(
            Triple("Lotion", listOf(12 * 60), emptyList<String>()),
            Triple(updated.name, updated.times, updated.illnessIds),
        )
        assertEquals(1, t.database.count("treatment_time"))
        assertEquals(0, t.database.count("treatment_illness"))
        assertEquals(1, t.database.count("dose"))
        assertEquals(created.id, updated.id)
    }

    @Test
    fun deleteRemovesTheDosesAndAStopDateKeepsThem() = withTreatments { t ->
        val keep = t.treatments.create(t.people.sam.id, cream()).value()
        val gone = t.treatments.create(t.people.sam.id, cream().copy(name = "Other")).value()
        listOf(keep, gone).forEach { x ->
            t.mark(x.id, TODAY, MORNING).value()
            t.mark(x.id, TODAY - 1, EVENING, DoseStatus.Skipped).value()
        }
        assertEquals(Outcome.Success(2), t.treatments.doseCount(gone.id))

        t.treatments.update(keep.id, cream().copy(stopDay = TODAY - 2)).value()
        assertEquals(Outcome.Success(Unit), t.treatments.delete(gone.id))

        assertEquals(listOf(keep.id), t.listed(t.people.sam.id).map { it.id })
        assertEquals(2, t.database.count("dose"))
        assertEquals(listOf(keep.id, keep.id), t.doses(t.people.sam.id).map { it.treatmentId })
        assertEquals(2, t.database.count("treatment_time"))
    }

    @Test
    fun aDoseIsMarkedByTreatmentDayAndMinuteAndMarkingAgainChangesTheMark() = withTreatments { t ->
        val a = t.samCream()
        val b = t.treatments.create(t.people.sam.id, cream().copy(name = "Pill")).value()

        val first = t.mark(a.id, TODAY, MORNING).value()
        val again = t.mark(a.id, TODAY, MORNING, DoseStatus.Skipped).value()

        assertEquals(first.id, again.id)
        assertEquals(DoseStatus.Skipped, again.status)
        assertEquals(1, t.database.count("dose"))
        assertEquals(Outcome.Success(true), t.treatments.isMarked(a.id, TODAY, MORNING))
        assertEquals(Outcome.Success(false), t.treatments.isMarked(b.id, TODAY, MORNING))
        assertEquals(Outcome.Success(false), t.treatments.isMarked(a.id, TODAY, EVENING))
        assertEquals(Outcome.Success(false), t.treatments.isMarked(a.id, TODAY - 1, MORNING))
        assertEquals(utc(TODAY, 12), again.markedAt)
    }

    @Test
    fun aMarkCanBeUndone() = withTreatments { t ->
        val a = t.samCream()
        val dose = t.mark(a.id, TODAY, MORNING).value()

        assertEquals(Outcome.Success(Unit), t.treatments.deleteDose(dose.id))

        assertEquals(Outcome.Success(false), t.treatments.isMarked(a.id, TODAY, MORNING))
        assertEquals(emptyList(), t.doses(t.people.sam.id))
    }

    @Test
    fun onlyAScheduledDoseWithinTheWindowCanBeMarked() = withTreatments { t ->
        val weekly = t.treatments.create(t.people.sam.id, cream(weekdays = setOf(Weekday.Saturday))).value()
        val stopped = t.treatments.create(t.people.sam.id, cream().copy(name = "S", stopDay = TODAY - 3)).value()
        val needed = t.treatments.create(t.people.sam.id, asNeeded()).value()
        val invalid = Outcome.Failure(AppError.Invalid)

        assertEquals(invalid, t.mark(weekly.id, TODAY, MORNING + 1))
        assertEquals(invalid, t.mark(weekly.id, TODAY - 1, MORNING))
        assertEquals(invalid, t.mark(weekly.id, TODAY + 7, MORNING))
        assertEquals(invalid, t.mark(stopped.id, TODAY, MORNING))
        assertEquals(invalid, t.mark(needed.id, TODAY, MORNING))
        assertEquals(invalid, t.treatments.mark(weekly.id, TODAY, MORNING, DoseStatus.Taken, "Not/AZone"))
        assertEquals(Outcome.Failure(AppError.NotFound), t.mark("none", TODAY, MORNING))
        assertEquals(0, t.database.count("dose"))

        val old = t.treatments.create(t.people.sam.id, cream(startDay = TODAY - 60).copy(name = "O")).value()
        assertEquals(invalid, t.mark(old.id, TODAY - 31, MORNING))
        t.mark(old.id, TODAY - 30, MORNING).value()
        t.mark(stopped.id, TODAY - 3, MORNING).value()
    }

    @Test
    fun anAsNeededUseIsLoggedWithAnOptionalReasonAndManyUsesAreAllowed() = withTreatments { t ->
        val needed = t.treatments.create(t.people.sam.id, asNeeded()).value()
        val daily = t.samCream()

        val one = t.treatments.logAsNeeded(needed.id, utc(TODAY, 9), "UTC", "  wheezy ").value()
        val two = t.treatments.logAsNeeded(needed.id, utc(TODAY, 9), "UTC", null).value()

        assertEquals("wheezy", one.reason)
        assertNull(two.reason)
        assertNull(one.scheduledMinute)
        assertEquals(2, t.doses(t.people.sam.id).size)
        val invalid = Outcome.Failure(AppError.Invalid)
        assertEquals(invalid, t.treatments.logAsNeeded(daily.id, utc(TODAY, 9), "UTC", null))
        assertEquals(invalid, t.treatments.logAsNeeded(needed.id, utc(TODAY + 1, 9), "UTC", null))
        assertEquals(invalid, t.treatments.logAsNeeded(needed.id, utc(TODAY - 31, 9), "UTC", null))
        assertEquals(invalid, t.treatments.logAsNeeded(needed.id, utc(TODAY, 9), "UTC", "x".repeat(201)))
        assertEquals(Outcome.Failure(AppError.NotFound), t.treatments.logAsNeeded("none", utc(TODAY, 9), "UTC", null))
    }

    @Test
    fun nextFollowsTheClockAndWhatIsMarked() = withTreatments { t ->
        val sam = t.people.sam.id
        val a = t.samCream()
        t.people.clock.now = utc(TODAY, 7)
        assertEquals(MORNING, t.treatments.next(sam, "UTC").value().singleOrNull()?.minute)

        t.people.clock.now = utc(TODAY, 9)
        assertEquals(MORNING, t.treatments.next(sam, "UTC").value().singleOrNull()?.minute)
        t.mark(a.id, TODAY, MORNING).value()
        assertEquals(EVENING, t.treatments.next(sam, "UTC").value().singleOrNull()?.minute)
        t.mark(a.id, TODAY, EVENING, DoseStatus.Skipped).value()
        assertEquals(emptyList(), t.treatments.next(sam, "UTC").value())
        assertEquals(emptyList(), t.treatments.next(t.people.alex.id, "UTC").value())
    }

    @Test
    fun treatmentsSharingATimeAreAllOnTheCardOneRowEach() = withTreatments { t ->
        val a = t.samCream()
        val b = t.treatments.create(t.people.sam.id, cream().copy(name = "Pill")).value()
        t.people.clock.now = utc(TODAY, 9)

        assertEquals(listOf(a.id, b.id), t.treatments.next(t.people.sam.id, "UTC").value().map { it.treatment.id })
        t.mark(a.id, TODAY, MORNING).value()
        assertEquals(listOf(b.id), t.treatments.next(t.people.sam.id, "UTC").value().map { it.treatment.id })
    }

    @Test
    fun anUnmarkedDoseStaysUntilItsOwnTreatmentsNextDose() = withTreatments { t ->
        val sam = t.people.sam.id
        val metformin = t.treatments.create(sam, cream(listOf(MORNING)).copy(name = "Metformin")).value()
        val vitamin = t.treatments.create(sam, cream(listOf(12 * 60)).copy(name = "Vitamin D")).value()
        t.people.clock.now = utc(TODAY, 12)

        val rows = t.treatments.next(sam, "UTC").value()

        assertEquals(listOf(metformin.id to MORNING, vitamin.id to 12 * 60), rows.map { it.treatment.id to it.minute })
    }

    @Test
    fun dosesAreListedByDayRange() = withTreatments { t ->
        val a = t.samCream()
        t.mark(a.id, TODAY, EVENING).value()
        t.mark(a.id, TODAY, MORNING).value()
        t.mark(a.id, TODAY - 5, MORNING).value()

        assertEquals(listOf(MORNING, EVENING), t.doses(t.people.sam.id, TODAY, TODAY).map { it.scheduledMinute })
        assertEquals(3, t.doses(t.people.sam.id).size)
        assertEquals(emptyList(), t.doses(t.people.alex.id))
    }

    @Test
    fun everyTableCarriesThePersonAndGoesWhenThePersonOrIllnessDoes() = withTreatments { t ->
        val sam = t.people.sam.id
        val illness = t.people.illnesses.create(sam, ECZEMA, emptyList()).saved()
        val a = t.treatments.create(sam, cream().copy(illnessIds = listOf(illness.id))).value()
        t.mark(a.id, TODAY, MORNING).value()
        t.treatments.create(t.people.alex.id, cream()).value()

        assertEquals(listOf(sam, t.people.alex.id), t.database.persons("treatment"))
        assertEquals(listOf(sam, sam), t.database.persons("treatment_time").take(2))
        assertEquals(listOf(sam), t.database.persons("treatment_illness"))
        assertEquals(listOf(sam), t.database.persons("dose"))

        t.database.execute("DELETE FROM illness WHERE id = '${illness.id}'")
        assertEquals(0, t.database.count("treatment_illness"))
        assertEquals(2, t.database.count("treatment"))

        assertEquals(Outcome.Success(Unit), t.people.people.delete(sam))
        assertEquals(1, t.database.count("treatment"))
        assertEquals(2, t.database.count("treatment_time"))
        assertEquals(0, t.database.count("dose"))
    }

    @Test
    fun anUnreadableStoredKindIsAStorageError() = withTreatments { t ->
        t.samCream()
        t.database.execute("UPDATE treatment SET kind = 'potion'")
        assertEquals(Outcome.Failure(AppError.Storage), t.treatments.observe(t.people.sam.id).first())
        assertEquals(Outcome.Failure(AppError.Storage), t.treatments.next(t.people.sam.id, "UTC"))
    }
}
