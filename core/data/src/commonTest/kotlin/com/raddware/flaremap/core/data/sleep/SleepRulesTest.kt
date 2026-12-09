package com.raddware.flaremap.core.data.sleep

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours

class SleepRulesTest {
    private val now = utc(TODAY, 12)

    private fun valid(details: NightDetails, previousDay: Long? = null) =
        SleepRules.validateNight(details, now, previousDay)

    private fun nightOf(day: Long, bed: Int, wake: Int, zone: String = "UTC") = Night(
        "n$day", "p", utc(day - 1, bed / 60, bed % 60), utc(day, wake / 60, wake % 60), zone, day, null, null, null,
        null, emptyList(),
    )

    @Test
    fun aNightBelongsToTheLocalDayItEndedOnInItsOwnZone() {
        val wake = utc(90, 20)
        val tokyo = NightDetails(wake - 8.hours, wake, "Asia/Tokyo")
        assertEquals(91L, valid(tokyo)?.wakeDay)
        assertEquals(90L, valid(tokyo.copy(zoneId = "UTC"))?.wakeDay)
        assertNull(valid(tokyo.copy(zoneId = "Not/AZone")))
    }

    @Test
    fun theTimesQualityWakingsAndTagsAreChecked() {
        assertNotNull(valid(night(TODAY)))
        assertNull(valid(night(TODAY).let { it.copy(wake = it.bed) }))
        assertNull(valid(night(TODAY).let { it.copy(wake = it.bed - 1.hours) }))
        assertNotNull(valid(night(TODAY, hours = 24)))
        assertNull(valid(night(TODAY, hours = 25)))
        assertNull(valid(night(TODAY).copy(quality = 0)))
        assertNull(valid(night(TODAY).copy(quality = 6)))
        assertNotNull(valid(night(TODAY).copy(quality = 5, wakings = 0)))
        assertNull(valid(night(TODAY).copy(wakings = -1)))
        assertNull(valid(night(TODAY).copy(wakings = 100)))
        assertNull(valid(night(TODAY).copy(tags = listOf(SleepTag.Screens, SleepTag.Screens))))
    }

    @Test
    fun aNewNightIsAllowedOnlyWithinThirtyDaysAndAnEditKeepsAnOldDay() {
        assertNotNull(valid(night(TODAY - 30)))
        assertNull(valid(night(TODAY - 31)))
        assertNull(valid(night(TODAY + 1)))
        assertNotNull(valid(night(TODAY - 90), previousDay = TODAY - 90))
        assertNull(valid(night(TODAY - 91), previousDay = TODAY - 90))
    }

    @Test
    fun aNapNeedsALengthAndTheSameWindow() {
        val start = utc(TODAY, 9)
        assertNotNull(SleepRules.validateNap(NapDetails(start, 1, "UTC"), now))
        assertNull(SleepRules.validateNap(NapDetails(start, 0, "UTC"), now))
        assertNull(SleepRules.validateNap(NapDetails(start, SleepRules.MAX_NAP_MINUTES + 1, "UTC"), now))
        assertNull(SleepRules.validateNap(NapDetails(utc(TODAY - 31, 9), 20, "UTC"), now))
        assertNotNull(SleepRules.validateNap(NapDetails(utc(TODAY - 31, 9), 20, "UTC"), now, TODAY - 31))
    }

    @Test
    fun anEntryThatStartsWhenAnotherEndsDoesNotOverlapIt() {
        val a = nightOf(5, bed = 23 * 60, wake = 6 * 60)
        val next = Nap("x", "p", a.wake, 20, "UTC", 5)
        assertEquals(false, SleepRules.overlaps(a, next))
        assertEquals(true, SleepRules.overlaps(a, next.copy(start = a.wake - 1.hours)))
        assertNull(SleepRules.firstOverlap(next.start, next.end, listOf(a)))
    }

    @Test
    fun theWeekdayOfADayAndItsLabel() {
        assertEquals(Weekday.Thursday, SleepRules.weekdayOf(0))
        assertEquals(Weekday.Saturday, SleepRules.weekdayOf(TODAY))
        assertEquals(Weekday.Wednesday, SleepRules.weekdayOf(-1))
        assertEquals(Weekday.Monday, SleepRules.weekdayOf(-3))
        assertEquals(Weekday.Sunday, SleepRules.weekdayOf(-4))
        assertEquals(DayKind.Work, SleepRules.dayKindOf(WEEKDAYS, TODAY - 5))
        assertEquals(DayKind.Free, SleepRules.dayKindOf(WEEKDAYS, TODAY))
        assertEquals(DayKind.Free, SleepRules.dayKindOf(emptySet(), TODAY - 5))
    }

    @Test
    fun theTypicalScheduleIsTheDefaultUntilThreeNightsExist() {
        val none = SleepPrefill(23 * 60, 7 * 60, 0)
        assertEquals(none, SleepRules.typicalSchedule(emptyList()))
        assertEquals(none, SleepRules.typicalSchedule(listOf(nightOf(1, 600, 300), nightOf(2, 600, 300))))
        assertEquals(
            SleepPrefill(22 * 60, 6 * 60, 3),
            SleepRules.typicalSchedule(List(3) { nightOf(it + 1L, 22 * 60, 6 * 60) }),
        )
    }

    @Test
    fun theMedianIsTakenAcrossMidnightAndOverTheLastFourteen() {
        val across = listOf(nightOf(3, 23 * 60, 7 * 60), nightOf(2, 23 * 60 + 30, 7 * 60), nightOf(1, 30, 8 * 60))
        assertEquals(23 * 60 + 30, SleepRules.typicalSchedule(across).bedMinute)
        val even = listOf(nightOf(4, 22 * 60, 6 * 60), nightOf(3, 23 * 60, 8 * 60)) +
            List(2) { nightOf(it + 1L, 22 * 60, 7 * 60) }
        assertEquals(7 * 60, SleepRules.typicalSchedule(even).wakeMinute)
        val newest = List(14) { nightOf(100L - it, 21 * 60, 5 * 60) }
        val older = List(20) { nightOf(50L - it, 1 * 60, 11 * 60) }
        assertEquals(SleepPrefill(21 * 60, 5 * 60, 14), SleepRules.typicalSchedule(newest + older))
    }

    @Test
    fun eachNightIsReadOnTheClockOfItsOwnZone() {
        val tokyo = nightOf(5, 0, 0).copy(bed = utc(4, 14), wake = utc(4, 22), zoneId = "Asia/Tokyo")
        val schedule = SleepRules.typicalSchedule(List(3) { tokyo.copy(id = "t$it") })
        assertEquals(SleepPrefill(23 * 60, 7 * 60, 3), schedule)
    }
}
