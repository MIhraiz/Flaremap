package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.treatments.DoseStatus
import com.raddware.flaremap.core.data.treatments.TreatmentDetails
import com.raddware.flaremap.core.data.treatments.TreatmentKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class FakeTreatmentTest {
    private val today = 100L
    private val clock = TestClock(Instant.fromEpochMilliseconds(0) + today.days + 9.hours)
    private val treatments = FakeTreatmentRepository(clock)
    private val details = TreatmentDetails(
        "Cream",
        TreatmentKind.Cream,
        null,
        false,
        listOf(480, 1200),
        Weekday.entries.toSet(),
        today - 5,
    )

    private suspend fun created() = (treatments.create("p1", details) as Outcome.Success).value

    @Test
    fun aDoseIsMarkedExactlyAndNextFollowsTheMarks() = runTest {
        val cream = created()
        assertEquals(480, (treatments.next("p1", "UTC") as Outcome.Success).value.single().minute)

        treatments.mark(cream.id, today, 480, DoseStatus.Taken, "UTC")
        assertEquals(Outcome.Success(true), treatments.isMarked(cream.id, today, 480))
        assertEquals(Outcome.Success(false), treatments.isMarked(cream.id, today, 1200))
        assertEquals(1200, (treatments.next("p1", "UTC") as Outcome.Success).value.single().minute)

        treatments.mark(cream.id, today, 1200, DoseStatus.Skipped, "UTC")
        assertEquals(emptyList(), (treatments.next("p1", "UTC") as Outcome.Success).value)
        assertEquals(Outcome.Failure(AppError.Invalid), treatments.mark(cream.id, today, 481, DoseStatus.Taken, "UTC"))
    }

    @Test
    fun deleteRemovesTheDosesAndAStopDateKeepsThem() = runTest {
        val cream = created()
        val dose = (treatments.mark(cream.id, today, 480, DoseStatus.Taken, "UTC") as Outcome.Success).value
        val again = (treatments.mark(cream.id, today, 480, DoseStatus.Skipped, "UTC") as Outcome.Success).value
        assertEquals(dose.id, again.id)
        assertEquals(1, treatments.doses.size)

        treatments.update(cream.id, details.copy(stopDay = today - 1))
        assertEquals(1, treatments.doses.size)
        assertEquals(Outcome.Success(1), treatments.doseCount(cream.id))
        treatments.delete(cream.id)
        assertEquals(0, treatments.doses.size)
    }

    @Test
    fun asNeededUsesAreLoggedAndUndone() = runTest {
        val needed = (treatments.create("p1", details.copy(asNeeded = true)) as Outcome.Success).value
        val use = (treatments.logAsNeeded(needed.id, clock.now(), "UTC", " itchy ") as Outcome.Success).value
        assertEquals("itchy", use.reason)
        assertEquals(1, treatments.observeDoses("p1", 0, today).first().let { (it as Outcome.Success).value.size })
        treatments.deleteDose(use.id)
        assertEquals(0, treatments.doses.size)
    }

    @Test
    fun aFailureMakesEveryCallFailAndAFlowEmitItOnce() = runTest {
        treatments.failure = AppError.Storage
        assertEquals(Outcome.Failure(AppError.Storage), treatments.create("p1", details))
        assertEquals(listOf<Outcome<Any>>(Outcome.Failure(AppError.Storage)), treatments.observe("p1").toList())
    }
}
