package com.raddware.flaremap.core.analysis.sleep

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * Tests of the sleep measures (SPEC B3, P1 plan A7) over synthetic series. Days are UTC days; day 0 starts at the
 * epoch.
 * The gates and windows are the owner's constants where a case is built from them, and test values otherwise.
 */
class SleepTest {
    private fun instant(day: Long, hour: Int, minute: Int = 0) =
        Instant.fromEpochSeconds(day * SECONDS_PER_DAY + hour * SECONDS_PER_HOUR + minute * SECONDS_PER_MINUTE)

    /** A night that ends on [wakeDay] at [wakeHour], begins [startHourBefore] hours earlier, with a zero offset. */
    private fun night(
        wakeDay: Long,
        startHour: Int = 23,
        wakeHour: Int = 7,
        kind: DayKind? = null,
        offset: Int = 0,
    ): SleepEpisode {
        val start = if (startHour >= wakeHour) instant(wakeDay - 1, startHour) else instant(wakeDay, startHour)
        return SleepEpisode(
            kind = SleepKind.Night,
            start = start,
            end = instant(wakeDay, wakeHour),
            startOffsetSeconds = offset,
            endOffsetSeconds = offset,
            day = wakeDay,
            dayKind = kind,
        )
    }

    private fun nap(day: Long, hour: Int, minutes: Int = 60) = SleepEpisode(
        kind = SleepKind.Nap,
        start = instant(day, hour),
        end = instant(day, hour, minutes),
        startOffsetSeconds = 0,
        endOffsetSeconds = 0,
        day = day,
    )

    private fun grid(day: Long, zone: String = "UTC", without: Set<Int> = emptySet()) = SleepDayGrid(
        epochDay = day,
        zoneId = zone,
        slots = (0 until SLOTS_PER_DAY).filter { it !in without }
            .map { ClockSlot(it, instant(day, 0, it * SLOT_MINUTES)) },
    )

    private fun <T> success(outcome: Outcome<T>): T {
        val result = outcome as? Outcome.Success
        assertNotNull(result, "expected success but got $outcome")
        return result.value
    }

    private fun established(outcome: Outcome<SleepRegularity>): SleepRegularity.Established {
        val value = success(outcome) as? SleepRegularity.Established
        assertNotNull(value, "expected an established index but got $outcome")
        return value
    }

    private val invalid = Outcome.Failure(AppError.Invalid)

    /** Days 0 to 13 with grids, and nights with wake days 0 to 14, so the rolling window ending on day 13 is full. */
    private val fullGrids = (0L..13L).map { grid(it) }
    private val steadyNights = (0L..14L).map { night(it) }

    // ---- Regularity ----------------------------------------------------------------------------------------------

    @Test
    fun identicalNightsGiveAnIndexOf100AcrossThirteenPairs() {
        val result = established(rollingSleepRegularity(fullGrids, steadyNights, 13, SRI_MIN_VALID_PAIRS))
        assertEquals(SleepRegularity.Established(100.0, 13, 13 * 48), result)
    }

    @Test
    fun alternatingNightsGiveTheHandCountedIndex() {
        // Even wake days sleep 23:00 to 07:00, odd ones 01:00 to 09:00: eight slots differ in each pair of days.
        val nights = (0L..14L).map { if (it % 2 == 0L) night(it) else night(it, startHour = 1, wakeHour = 9) }
        val result = established(rollingSleepRegularity(fullGrids, nights, 13, SRI_MIN_VALID_PAIRS))
        assertEquals(13, result.validPairs)
        assertEquals(-100.0 + 200.0 * 40 / 48, result.index, 1e-9)
    }

    @Test
    fun napsCountInTheIndex() {
        // A nap on day 5 from 12:00 to 13:00 makes two slots differ in each of the two pairs it is in.
        val result = established(rollingSleepRegularity(fullGrids, steadyNights + nap(5, 12), 13, SRI_MIN_VALID_PAIRS))
        assertEquals(-100.0 + 200.0 * (624 - 4) / 624, result.index, 1e-9)
    }

    @Test
    fun aSlotIsAsleepFromFifteenCoveredMinutes() {
        // Nap 12:00 to 12:15 covers 15 of the slot's 30 minutes, 12:00 to 12:14 covers 14.
        val fifteen = established(
            rollingSleepRegularity(fullGrids, steadyNights + nap(5, 12, 15), 13, SRI_MIN_VALID_PAIRS),
        )
        val fourteen = established(
            rollingSleepRegularity(fullGrids, steadyNights + nap(5, 12, 14), 13, SRI_MIN_VALID_PAIRS),
        )
        assertEquals(-100.0 + 200.0 * (624 - 2) / 624, fifteen.index, 1e-9)
        assertEquals(100.0, fourteen.index)
    }

    @Test
    fun aDayWithAnUnloggedNightIsNotValidAndTakesItsPairsWithIt() {
        // No night with wake day 7: days 6 and 7 are not valid, so only days 0 to 5 (5 pairs) and 8 to 13 (5 pairs).
        val nights = steadyNights.filter { it.day != 7L }
        val result = established(rollingSleepRegularity(fullGrids, nights, 13, SRI_MIN_VALID_PAIRS))
        assertEquals(10, result.validPairs)
    }

    @Test
    fun theNewestDayIsNotValidUntilItsNextNightIsLogged() {
        val withoutLast = steadyNights.filter { it.day != 14L }
        assertEquals(
            12,
            established(rollingSleepRegularity(fullGrids, withoutLast, 13, SRI_MIN_VALID_PAIRS)).validPairs,
        )
    }

    @Test
    fun aPairAcrossATimeZoneChangeIsDropped() {
        val grids = (0L..13L).map { grid(it, zone = if (it >= 7) "Other" else "UTC") }
        val result = established(rollingSleepRegularity(grids, steadyNights, 13, SRI_MIN_VALID_PAIRS))
        assertEquals(12, result.validPairs)
    }

    @Test
    fun aDaylightSavingDayIsComparedOnTheClockSlotsBothDaysHave() {
        // Day 6 lacks clock slots 4 and 5 (02:00 to 03:00); a nap in that stretch must not count as a difference.
        val grids = (0L..13L).map { if (it == 6L) grid(it, without = setOf(4, 5)) else grid(it) }
        val result = established(rollingSleepRegularity(grids, steadyNights + nap(6, 2), 13, SRI_MIN_VALID_PAIRS))
        assertEquals(13, result.validPairs)
        assertEquals(11 * 48 + 2 * 46, result.comparedSlots)
        assertEquals(100.0, result.index)
    }

    /**
     * A 50-slot autumn day: the 48 normal slots, and the repeated hour's two slots (clock indices 4 and 5, occurrence
     * 1). Their start instants are chosen here to fall at 12:00 and 12:30, so a nap at noon is in them.
     */
    private fun autumnGrid(day: Long) = SleepDayGrid(
        epochDay = day,
        zoneId = "UTC",
        slots = grid(day).slots + listOf(4, 5).map { ClockSlot(it, instant(day, 12, (it - 4) * SLOT_MINUTES), 1) },
    )

    @Test
    fun aFiftySlotAutumnDayIsValidAndComparedOnTheSlotsBothDaysHave() {
        // The 50-slot day 6 shares its 48 normal slots with each neighbour; the repeated slots are on one day only.
        // The noon nap on day 6 makes slots 24 and 25 differ in its two pairs; the repeated slots do not count.
        val grids = (0L..13L).map { if (it == 6L) autumnGrid(it) else grid(it) }
        val result = established(rollingSleepRegularity(grids, steadyNights + nap(6, 12), 13, SRI_MIN_VALID_PAIRS))
        assertEquals(13, result.validPairs)
        assertEquals(13 * 48, result.comparedSlots)
        assertEquals(-100.0 + 200.0 * (624 - 4) / 624, result.index, 1e-9)
    }

    @Test
    fun twoAutumnDaysCompareTheirRepeatedSlotsToEachOther() {
        // Days 5 and 6 both have the repeated hour. Pair (5, 6) compares 50 slots and differs in four with the noon nap
        // on day 6 (slots 24 and 25, and both repeated slots); pair (6, 7) compares 48 and differs in two.
        val grids = (0L..13L).map { if (it == 5L || it == 6L) autumnGrid(it) else grid(it) }
        val result = established(rollingSleepRegularity(grids, steadyNights + nap(6, 12), 13, SRI_MIN_VALID_PAIRS))
        assertEquals(10 * 48 + 48 + 50 + 48, result.comparedSlots)
        assertEquals(-100.0 + 200.0 * (626 - 6) / 626, result.index, 1e-9)
    }

    @Test
    fun aGridWithTheSameClockSlotAndOccurrenceTwiceIsInvalid() {
        val twice = autumnGrid(1).copy(slots = grid(1).slots + ClockSlot(4, instant(1, 12), occurrence = 0))
        val badOccurrence = grid(1).copy(slots = listOf(ClockSlot(4, instant(1, 12), occurrence = 2)))
        assertEquals(
            listOf(invalid, invalid),
            listOf(
                sleepRegularityIndex(listOf(twice), steadyNights, 0, 13, 7),
                sleepRegularityIndex(listOf(badOccurrence), steadyNights, 0, 13, 7),
            ),
        )
    }

    @Test
    fun tooFewValidPairsIsTheExplicitAbsenceOfAnIndex() {
        val result = success(sleepRegularityIndex(fullGrids, steadyNights, 0, 6, SRI_MIN_VALID_PAIRS))
        assertEquals(SleepRegularity.NotEnoughNights(validPairs = 6, pairsNeeded = SRI_MIN_VALID_PAIRS), result)
        val seven = established(sleepRegularityIndex(fullGrids, steadyNights, 0, 7, SRI_MIN_VALID_PAIRS))
        assertEquals(7, seven.validPairs)
    }

    @Test
    fun theIndexForAChosenRangeUsesOnlyThatRange() {
        // Nights alternate only after day 8, so the first range is perfectly regular and the second is not.
        val nights = (0L..14L).map { if (it > 8 && it % 2 == 1L) night(it, startHour = 1, wakeHour = 9) else night(it) }
        val early = established(sleepRegularityIndex(fullGrids, nights, 0, 7, SRI_MIN_VALID_PAIRS))
        val late = established(sleepRegularityIndex(fullGrids, nights, 9, 13, 1))
        assertEquals(100.0, early.index)
        assertTrue(late.index < 100.0)
    }

    @Test
    fun badRegularityInputIsInvalid() {
        val twoNights = steadyNights + night(3)
        val backwards = night(3).copy(end = instant(3, 6), start = instant(3, 7))
        val repeatedSlot = grid(1).copy(slots = grid(1).slots + grid(1).slots.first())
        val outOfRange = grid(1).copy(slots = listOf(ClockSlot(48, instant(1, 0))))
        assertEquals(
            List(8) { invalid },
            listOf(
                sleepRegularityIndex(fullGrids, steadyNights, 5, 4, 7),
                sleepRegularityIndex(fullGrids, steadyNights, 0, 13, 0),
                sleepRegularityIndex(fullGrids, twoNights, 0, 13, 7),
                sleepRegularityIndex(fullGrids, steadyNights + backwards, 0, 13, 7),
                sleepRegularityIndex(fullGrids + grid(1), steadyNights, 0, 13, 7),
                sleepRegularityIndex(listOf(repeatedSlot), steadyNights, 0, 13, 7),
                sleepRegularityIndex(listOf(outOfRange), steadyNights, 0, 13, 7),
                sleepRegularityIndex(fullGrids, steadyNights, 0, 13, -1),
            ),
        )
    }

    // ---- Timing --------------------------------------------------------------------------------------------------

    private fun timing(outcome: Outcome<SleepTiming>): SleepTiming.Established {
        val value = success(outcome) as? SleepTiming.Established
        assertNotNull(value, "expected timing but got $outcome")
        return value
    }

    private fun distance(a: Double, b: Double): Double {
        val d = abs(a - b) % 1440
        return minOf(d, 1440 - d)
    }

    @Test
    fun steadyNightsHaveTheirClockTimesAndNoSpread() {
        val result = timing(sleepTiming(steadyNights, 0, 13, SLEEP_TIMING_MIN_NIGHTS))
        assertEquals(14, result.nights)
        assertEquals(180.0, result.meanMidpointMinute, 1e-6)
        assertEquals(1380.0, result.meanOnsetMinute, 1e-6)
        assertEquals(420.0, result.meanWakeMinute, 1e-6)
        assertEquals(0.0, result.midpointSpreadMinutes, 1e-6)
        assertEquals(480.0, result.meanDurationMinutes, 1e-9)
    }

    @Test
    fun nightsAcrossMidnightAreAveragedAsACircle() {
        // Onsets 23:00 and 01:00 (their mean is midnight), midpoints 03:00 and 05:00 (mean 04:00, spread 60 each way).
        val nights = (0L..13L).map { if (it % 2 == 0L) night(it) else night(it, startHour = 1, wakeHour = 9) }
        val result = timing(sleepTiming(nights, 0, 13, SLEEP_TIMING_MIN_NIGHTS))
        assertTrue(distance(result.meanOnsetMinute, 0.0) < 1e-6, "onset ${result.meanOnsetMinute}")
        assertEquals(240.0, result.meanMidpointMinute, 1e-6)
        assertEquals(60.0 * sqrt(14.0 / 13.0), result.midpointSpreadMinutes, 1e-6)
    }

    @Test
    fun midpointsOnBothSidesOfMidnightAverageAndSpreadAroundMidnight() {
        // Midpoints 23:30 and 00:30 alternate: their circular mean is 00:00 and each is 30 minutes from it.
        val nights = (0L..13L).map { if (it % 2 == 0L) night(it, startHour = 20, wakeHour = 3) else night(it, 21, 4) }
        val result = timing(sleepTiming(nights, 0, 13, SLEEP_TIMING_MIN_NIGHTS))
        assertTrue(distance(result.meanMidpointMinute, 0.0) < 1e-6, "midpoint ${result.meanMidpointMinute}")
        assertEquals(30.0 * sqrt(14.0 / 13.0), result.midpointSpreadMinutes, 1e-6)
    }

    @Test
    fun aDaySleeperKeepsItsClockTimeAndNapsAreLeftOutOfTiming() {
        val nights = (0L..6L).map { night(it, startHour = 9, wakeHour = 17) }
        val result = timing(sleepTiming(nights + nap(3, 2), 0, 6, SLEEP_TIMING_MIN_NIGHTS))
        assertEquals(780.0, result.meanMidpointMinute, 1e-6)
        assertEquals(7, result.nights)
    }

    @Test
    fun theLocalClockUsesEachNightsOwnOffset() {
        // The same instants as steady nights, with a local clock one hour ahead: onset 00:00, midpoint 04:00.
        val result = timing(sleepTiming((0L..6L).map { night(it, offset = 3600) }, 0, 6, SLEEP_TIMING_MIN_NIGHTS))
        assertEquals(240.0, result.meanMidpointMinute, 1e-6)
        assertTrue(distance(result.meanOnsetMinute, 0.0) < 1e-6)
    }

    @Test
    fun aNightWhoseOffsetChangesKeepsItsWallClockMidpointAndItsElapsedDuration() {
        // Each night starts at 22:00 local (offset 0) and ends at 07:00 local (offset +1 h), 06:00 UTC: 8 hours
        // really elapsed, 9 on the wall clock.
        // The midpoint is the middle of the wall times, 02:30; the duration is 8 hours.
        val shifted = (0L..6L).map { day ->
            night(day, startHour = 22, wakeHour = 6).copy(startOffsetSeconds = 0, endOffsetSeconds = 3600)
        }
        val result = timing(sleepTiming(shifted, 0, 6, SLEEP_TIMING_MIN_NIGHTS))
        assertEquals(150.0, result.meanMidpointMinute, 1e-6)
        assertEquals(1320.0, result.meanOnsetMinute, 1e-6)
        assertEquals(420.0, result.meanWakeMinute, 1e-6)
        assertEquals(480.0, result.meanDurationMinutes, 1e-9)
        val volume = success(sleepVolume(shifted, 0, 6))
        assertEquals(480.0, volume.meanNightMinutes)
    }

    @Test
    fun fewerThanTheNeededNightsIsTheExplicitAbsenceOfTiming() {
        assertEquals(
            SleepTiming.NotEnoughNights(nights = 6, nightsNeeded = SLEEP_TIMING_MIN_NIGHTS),
            success(sleepTiming(steadyNights, 0, 5, SLEEP_TIMING_MIN_NIGHTS)),
        )
        assertEquals(7, timing(sleepTiming(steadyNights, 0, 6, SLEEP_TIMING_MIN_NIGHTS)).nights)
    }

    @Test
    fun nightsOutsideTheRangeAreIgnored() {
        val nights = steadyNights.map { if (it.day > 6) night(it.day, startHour = 3, wakeHour = 11) else it }
        assertEquals(180.0, timing(sleepTiming(nights, 0, 6, SLEEP_TIMING_MIN_NIGHTS)).meanMidpointMinute, 1e-6)
    }

    @Test
    fun badTimingInputIsInvalid() {
        assertEquals(
            List(4) { invalid },
            listOf(
                sleepTiming(steadyNights, 5, 4, 7),
                sleepTiming(steadyNights, 0, 13, 1),
                sleepTiming(steadyNights + night(2), 0, 13, 7),
                sleepTiming(steadyNights + night(2).copy(end = instant(2, 0)), 0, 13, 7),
            ),
        )
    }

    // ---- Social jetlag ---------------------------------------------------------------------------------------------

    @Test
    fun socialJetlagIsTheFreeMidpointMinusTheWorkMidpoint() {
        val work = (0L..3L).map { night(it, kind = DayKind.Work) }
        val free = (4L..7L).map { night(it, startHour = 1, wakeHour = 9, kind = DayKind.Free) }
        val result = success(socialJetlag(work + free, 0, 7, SOCIAL_JETLAG_MIN_NIGHTS_PER_KIND))
        val established = result as? SocialJetlag.Established
        assertNotNull(established)
        assertEquals(120.0, established.minutes, 1e-6)
        assertEquals(4, established.workNights)
        assertEquals(4, established.freeNights)
    }

    @Test
    fun socialJetlagIsMeasuredAroundMidnightAndCanBeNegative() {
        // Free midpoint 00:30, work midpoint 23:30: free sleep is one hour later. Swapped, it is one hour earlier.
        val work = (0L..2L).map { night(it, startHour = 20, wakeHour = 3, kind = DayKind.Work) }
        val free = (3L..5L).map { night(it, startHour = 21, wakeHour = 4, kind = DayKind.Free) }
        val later = success(socialJetlag(work + free, 0, 5, 2)) as SocialJetlag.Established
        val earlier = success(
            socialJetlag(
                work.map { it.copy(dayKind = DayKind.Free) } + free.map { it.copy(dayKind = DayKind.Work) },
                0,
                5,
                2,
            ),
        ) as SocialJetlag.Established
        assertEquals(60.0, later.minutes, 1e-6)
        assertEquals(-60.0, earlier.minutes, 1e-6)
    }

    @Test
    fun socialJetlagNeedsEnoughNightsOfBothKindsAndIgnoresUnlabelledNights() {
        val work = (0L..3L).map { night(it, kind = DayKind.Work) }
        val oneFree = listOf(night(4, kind = DayKind.Free))
        val unlabelled = (5L..9L).map { night(it, startHour = 3, wakeHour = 11) }
        assertEquals(
            SocialJetlag.NotEnoughNights(workNights = 4, freeNights = 1, nightsNeededPerKind = 2),
            success(socialJetlag(work + oneFree + unlabelled, 0, 9, 2)),
        )
        assertEquals(invalid, socialJetlag(work, 0, 3, 0))
    }

    // ---- Counts ----------------------------------------------------------------------------------------------------

    @Test
    fun theCountsGiveNightsTheirMeanLengthAndTheNaps() {
        val nights = listOf(night(1), night(2, startHour = 0, wakeHour = 6), night(30))
        val result = success(sleepVolume(nights + nap(1, 13, 30) + nap(2, 15, 90) + nap(40, 13), 0, 10))
        assertEquals(SleepVolume(nights = 2, meanNightMinutes = 420.0, napCount = 2, napMinutes = 120.0), result)
        assertEquals(SleepVolume(0, null, 0, 0.0), success(sleepVolume(emptyList(), 0, 10)))
        assertEquals(invalid, sleepVolume(nights, 5, 4))
    }

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
        const val SECONDS_PER_HOUR = 3_600L
        const val SECONDS_PER_MINUTE = 60L
    }
}
