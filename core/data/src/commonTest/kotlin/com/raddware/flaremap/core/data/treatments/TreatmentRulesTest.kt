package com.raddware.flaremap.core.data.treatments

import com.raddware.flaremap.core.data.sleep.TODAY
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.sleep.utc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TreatmentRulesTest {
    private fun treatment(id: String, name: String, details: TreatmentDetails = cream()) = Treatment(
        id, "p", name, details.kind, details.doseNote, details.asNeeded, details.times, details.weekdays,
        details.startDay, details.stopDay, details.reminderOn, details.illnessIds,
    )

    private fun mark(treatment: Treatment, day: Long, minute: Int, status: DoseStatus = DoseStatus.Taken) = Dose(
        "d${treatment.id}$minute", "p", treatment.id, day, minute, status, utc(day, 12), "UTC", null,
    )

    private val a = treatment("a", "Cream A")
    private val b = treatment("b", "Pill B", cream(listOf(MORNING, EVENING)))

    private fun nextAll(hour: Int, minute: Int = 0, doses: List<Dose> = emptyList(), all: List<Treatment> = listOf(a)) =
        TreatmentRules.next(all, doses, utc(TODAY, hour, minute), "UTC")

    private fun next(hour: Int, minute: Int = 0, doses: List<Dose> = emptyList(), all: List<Treatment> = listOf(a)) =
        nextAll(hour, minute, doses, all).singleOrNull()

    @Test
    fun aTreatmentIsCheckedAndTrimmed() {
        val valid =
            assertNotNull(TreatmentRules.validate(cream(times = listOf(EVENING, MORNING)).copy(name = " Cream ")))
        assertEquals("Cream", valid.details.name)
        assertEquals(listOf(MORNING, EVENING), valid.details.times)
        assertNull(TreatmentRules.validate(cream().copy(name = "  ")))
        assertNull(TreatmentRules.validate(cream().copy(name = "x".repeat(81))))
        assertNull(TreatmentRules.validate(cream().copy(doseNote = "x".repeat(201))))
        assertNull(TreatmentRules.validate(cream(times = emptyList())))
        assertNull(TreatmentRules.validate(cream(weekdays = emptySet())))
        assertNull(TreatmentRules.validate(cream(times = listOf(MORNING, MORNING))))
        assertNull(TreatmentRules.validate(cream(times = listOf(24 * 60))))
        assertNull(TreatmentRules.validate(cream(times = listOf(-1))))
        assertNull(TreatmentRules.validate(cream(times = List(13) { it * 60 })))
        assertNull(TreatmentRules.validate(cream().copy(stopDay = TODAY - 11)))
        assertNotNull(TreatmentRules.validate(cream().copy(stopDay = TODAY - 10)))
        assertNull(TreatmentRules.validate(cream().copy(illnessIds = listOf("i", "i"))))
    }

    @Test
    fun anAsNeededTreatmentKeepsNoTimesWeekdaysOrReminder() {
        val valid = assertNotNull(
            TreatmentRules.validate(
                asNeeded().copy(times = listOf(MORNING), weekdays = setOf(Weekday.Monday), reminderOn = true),
            ),
        )
        assertEquals(emptyList(), valid.details.times)
        assertEquals(emptySet(), valid.details.weekdays)
        assertEquals(false, valid.details.reminderOn)
    }

    @Test
    fun aDoseExistsOnlyOnItsDaysTimesAndWhileTheTreatmentRuns() {
        val weekdays = treatment("w", "W", cream(weekdays = setOf(Weekday.Saturday), startDay = TODAY - 7))
        assertTrue(TreatmentRules.hasDose(weekdays, TODAY, MORNING))
        assertEquals(false, TreatmentRules.hasDose(weekdays, TODAY - 1, MORNING))
        assertEquals(false, TreatmentRules.hasDose(weekdays, TODAY, MORNING + 1))
        assertEquals(false, TreatmentRules.hasDose(weekdays, TODAY - 14, MORNING))
        val stopped = treatment("s", "S", cream().copy(stopDay = TODAY - 1))
        assertTrue(TreatmentRules.hasDose(stopped, TODAY - 1, MORNING))
        assertEquals(false, TreatmentRules.hasDose(stopped, TODAY, MORNING))
        assertEquals(false, TreatmentRules.hasDose(treatment("n", "N", asNeeded()), TODAY, MORNING))
    }

    @Test
    fun nextIsTheFirstDoseToComeBeforeItsTime() {
        assertEquals(MORNING, next(7)?.minute)
        assertEquals(MORNING, next(8)?.minute)
    }

    @Test
    fun anUnmarkedDoseStaysUntilTheNextScheduledDoseReplacesIt() {
        assertEquals(MORNING, next(9)?.minute)
        assertEquals(MORNING, next(19, 59)?.minute)
        assertEquals(EVENING, next(20)?.minute)
        assertEquals(EVENING, next(23, 59)?.minute)
    }

    @Test
    fun aMarkedDoseIsNotShownAndTheNextOneIs() {
        assertEquals(EVENING, next(9, doses = listOf(mark(a, TODAY, MORNING)))?.minute)
        assertEquals(EVENING, next(9, doses = listOf(mark(a, TODAY, MORNING, DoseStatus.Skipped)))?.minute)
        assertNull(next(21, doses = listOf(mark(a, TODAY, MORNING), mark(a, TODAY, EVENING))))
    }

    @Test
    fun aReplacedUnmarkedDoseIsNotShownAgainAfterTheLaterOneIsMarked() {
        assertNull(next(21, doses = listOf(mark(a, TODAY, EVENING))))
    }

    @Test
    fun aMarkCountsOnlyForTheExactDose() {
        val onB = mark(b, TODAY, MORNING)
        assertEquals(listOf("a"), nextAll(9, doses = listOf(onB), all = listOf(a, b)).map { it.treatment.id })
        assertEquals(MORNING, next(9, doses = listOf(mark(a, TODAY - 1, MORNING)))?.minute)
        assertEquals(MORNING, next(9, doses = listOf(mark(a, TODAY, MORNING + 1)))?.minute)
        assertEquals(
            listOf("b"),
            nextAll(9, doses = listOf(mark(a, TODAY, MORNING)), all = listOf(a, b)).map { it.treatment.id },
        )
    }

    @Test
    fun dosesSharingATimeAreAllShownOneRowEach() {
        assertEquals(listOf("a", "b"), nextAll(9, all = listOf(a, b)).map { it.treatment.id })
        assertEquals(listOf("a", "b"), nextAll(7, all = listOf(a, b)).map { it.treatment.id })
        assertEquals(listOf("a", "b"), nextAll(20, 30, all = listOf(a, b)).map { it.treatment.id })
        assertEquals(listOf(EVENING, EVENING), nextAll(20, 30, all = listOf(a, b)).map { it.minute })
    }

    private val metformin = treatment("m", "Metformin", cream(listOf(MORNING)))
    private val vitaminD = treatment("v", "Vitamin D", cream(listOf(12 * 60)))
    private val both = listOf(metformin, vitaminD)

    private fun ids(hour: Int, doses: List<Dose> = emptyList()) =
        nextAll(hour, doses = doses, all = both).map { it.treatment.id to it.minute }

    @Test
    fun aTreatmentsUnmarkedDoseStaysUntilItsOwnNextDoseNotAnotherTreatmentsDose() {
        assertEquals(listOf("m" to MORNING, "v" to 12 * 60), ids(12))
        assertEquals(listOf("m" to MORNING, "v" to 12 * 60), ids(15))
        assertEquals(listOf("m" to MORNING), ids(9))
        assertEquals(listOf("v" to 12 * 60), ids(12, listOf(mark(metformin, TODAY, MORNING))))
        assertEquals(listOf("m" to MORNING), ids(12, listOf(mark(vitaminD, TODAY, 12 * 60))))
        assertEquals(emptyList(), ids(12, listOf(mark(metformin, TODAY, MORNING), mark(vitaminD, TODAY, 12 * 60))))
    }

    @Test
    fun aTreatmentWithTwoTimesShowsOnlyItsLatestStartedDose() {
        val twice = listOf(a, vitaminD)
        assertEquals(
            listOf("v" to 12 * 60, "a" to EVENING),
            nextAll(20, all = twice).map { it.treatment.id to it.minute },
        )
        assertEquals(
            listOf("v" to 12 * 60),
            nextAll(20, doses = listOf(mark(a, TODAY, EVENING)), all = twice).map { it.treatment.id to it.minute },
        )
    }

    @Test
    fun upcomingDosesShowOnlyWhenNoStartedDoseIsShown() {
        assertEquals(listOf("m" to MORNING), ids(7))
        assertEquals(listOf("v" to 12 * 60), ids(9, listOf(mark(metformin, TODAY, MORNING))))
        assertEquals(emptyList(), ids(13, listOf(mark(metformin, TODAY, MORNING), mark(vitaminD, TODAY, 12 * 60))))
    }

    @Test
    fun nothingIsDueWithoutScheduledDosesToday() {
        assertEquals(emptyList(), nextAll(12, all = emptyList()))
        assertNull(next(12, all = listOf(treatment("n", "N", asNeeded()))))
        val stopped = treatment("s", "S", cream().copy(stopDay = TODAY - 1))
        assertNull(next(12, all = listOf(stopped)))
        val notToday = treatment("w", "W", cream(weekdays = setOf(Weekday.Monday)))
        assertNull(next(12, all = listOf(notToday)))
    }

    @Test
    fun theDayIsTheLocalDayOfTheZone() {
        val tokyo = TreatmentRules.next(listOf(a), emptyList(), utc(TODAY, 23), "Asia/Tokyo").single()
        assertEquals(TODAY + 1, tokyo.localDay)
        assertEquals(MORNING, tokyo.minute)
    }
}
