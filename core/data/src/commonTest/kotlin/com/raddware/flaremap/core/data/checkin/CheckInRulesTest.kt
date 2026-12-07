package com.raddware.flaremap.core.data.checkin

import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class CheckInRulesTest {
    @Test
    fun theLocalDayFollowsTheZoneTheSheetWasLoggedIn() {
        val lateUtc = Instant.parse("2026-12-06T23:30:00Z")

        assertEquals(20_793, CheckInRules.localDay(lateUtc, "UTC"))
        assertEquals(20_794, CheckInRules.localDay(lateUtc, "Asia/Amman"))
        assertEquals(20_793, CheckInRules.localDay(lateUtc, "America/New_York"))
        assertNull(CheckInRules.localDay(lateUtc, "Mars/Olympus"))
        assertNull(CheckInRules.localDay(lateUtc, ""))
    }

    @Test
    fun aSheetMayBeAddedFromThirtyDaysBackUpToToday() {
        assertTrue(CheckInRules.withinBackfill(day = 100, today = 100))
        assertTrue(CheckInRules.withinBackfill(day = 70, today = 100))
        assertFalse(CheckInRules.withinBackfill(day = 69, today = 100))
        assertFalse(CheckInRules.withinBackfill(day = 101, today = 100))
    }

    @Test
    fun aScaleTakesWholeNumbersFromZeroToTenAndOnlyAScaleMayBeABand() {
        fun scale(value: Double, band: Boolean = false) =
            CheckInRules.isValidReading(MetricType.Scale, ReadingValue.Number(value, band))

        assertTrue(scale(0.0))
        assertTrue(scale(10.0))
        assertTrue(scale(7.0, band = true))
        assertFalse(scale(-1.0))
        assertFalse(scale(11.0))
        assertFalse(scale(2.5))
        assertFalse(scale(Double.NaN))
        assertFalse(CheckInRules.isValidReading(MetricType.Count, ReadingValue.Number(3.0, band = true)))
    }

    @Test
    fun aBandEntryIsOneOfTheFiveBandsLowerValues() {
        fun band(value: Double) = CheckInRules.isValidReading(MetricType.Scale, ReadingValue.Number(value, band = true))

        assertEquals(listOf(1.0, 3.0, 5.0, 7.0, 9.0), CheckInRules.BAND_LOWER_VALUES)
        CheckInRules.BAND_LOWER_VALUES.forEach { assertTrue(band(it), "$it") }
        listOf(0.0, 2.0, 4.0, 6.0, 8.0, 10.0).forEach { assertFalse(band(it), "$it") }
    }

    @Test
    fun theOtherNumberTypesHaveTheirOwnRanges() {
        fun number(type: MetricType, value: Double) = CheckInRules.isValidReading(type, ReadingValue.Number(value))

        assertTrue(number(MetricType.YesNo, 0.0))
        assertTrue(number(MetricType.YesNo, 1.0))
        assertFalse(number(MetricType.YesNo, 2.0))
        assertTrue(number(MetricType.Count, 0.0))
        assertFalse(number(MetricType.Count, -1.0))
        assertFalse(number(MetricType.Count, 1.5))
        assertTrue(number(MetricType.Duration, 90.0))
        assertFalse(number(MetricType.Duration, Double.POSITIVE_INFINITY))
        assertTrue(number(MetricType.Bristol, 1.0))
        assertTrue(number(MetricType.Bristol, 7.0))
        assertFalse(number(MetricType.Bristol, 0.0))
        assertFalse(number(MetricType.Bristol, 8.0))
        assertFalse(number(MetricType.Note, 1.0))
        assertFalse(number(MetricType.Photo, 1.0))
        assertFalse(number(MetricType.BodyArea, 1.0))
    }

    @Test
    fun aNoteTakesTextAndABodyAreaTakesDistinctRegionsWithASeverity() {
        val head = RegionSeverity(BodyRegion.FrontHead, 3)
        fun text(type: MetricType, text: String) = CheckInRules.isValidReading(type, ReadingValue.Text(text))
        fun areas(vararg regions: RegionSeverity) =
            CheckInRules.isValidReading(MetricType.BodyArea, ReadingValue.BodyAreas(regions.toList()))

        assertTrue(text(MetricType.Note, "slept badly"))
        assertFalse(text(MetricType.Note, "  "))
        assertFalse(text(MetricType.Scale, "slept badly"))
        assertTrue(areas(head, RegionSeverity(BodyRegion.BackLowerBack, 10)))
        assertFalse(areas())
        assertFalse(areas(head, head))
        assertFalse(areas(RegionSeverity(BodyRegion.FrontHead, 0)))
        assertFalse(areas(RegionSeverity(BodyRegion.FrontHead, 11)))
        assertFalse(CheckInRules.isValidReading(MetricType.Note, ReadingValue.BodyAreas(listOf(head))))
    }

    @Test
    fun thereAreThirtyNineRegionsWithFrontAndBackIds() {
        val names = BodyRegion.entries.map { it.storedName }

        assertEquals(39, names.size)
        assertEquals(names.size, names.toSet().size)
        assertTrue(names.all { it.startsWith("front_") || it.startsWith("back_") })
        assertEquals(setOf("front_face"), names.filter { it.endsWith("face") }.toSet())
        listOf("hand", "foot").forEach { part ->
            listOf("front", "back").forEach { side ->
                listOf("left", "right").forEach { assertTrue("${side}_${it}_$part" in names) }
            }
        }
    }

    @Test
    fun aValidSheetIsStoredTrimmedWithItsLocalDay() {
        val valid = CheckInRules.validate(
            details(note = "  rough  ", readings = listOf(MetricReading("note", ReadingValue.Text(" hi ")))),
            NOW,
            METRICS,
        )

        assertNotNull(valid)
        assertEquals("rough", valid.details.note)
        assertEquals(listOf(ReadingValue.Text("hi")), valid.details.entries.single().readings.map { it.value })
        assertEquals(CheckInRules.localDay(NOW, "UTC"), valid.localDay)
        assertNull(CheckInRules.validate(details(note = "  "), NOW, METRICS)?.details?.note)
    }

    @Test
    fun aSheetNeedsAnIllnessOfThePersonOnceAndAKnownZone() {
        assertNull(CheckInRules.validate(details().copy(entries = emptyList()), NOW, METRICS))
        assertNull(CheckInRules.validate(details(illnessId = "other"), NOW, METRICS))
        val twice = details().entries + details().entries
        assertNull(CheckInRules.validate(details().copy(entries = twice), NOW, METRICS))
        assertNull(CheckInRules.validate(details().copy(zoneId = "Mars/Olympus"), NOW, METRICS))
    }

    @Test
    fun aReadingNeedsAMetricOfTheIllnessAndAValueItCanTake() {
        fun invalid(vararg readings: MetricReading) =
            assertNull(CheckInRules.validate(details(readings = readings.toList()), NOW, METRICS))

        invalid(MetricReading("nobody", ReadingValue.Number(1.0)))
        invalid(MetricReading("scale", ReadingValue.Number(11.0)))
        invalid(MetricReading("scale", ReadingValue.Number(1.0)), MetricReading("scale", ReadingValue.Number(2.0)))
        invalid(MetricReading("photo", ReadingValue.Number(1.0)))
    }

    @Test
    fun aRetiredMetricIsOnlyAllowedWhereTheSheetAlreadyHasIt() {
        val reading = listOf(MetricReading("retired", ReadingValue.Number(2.0)))

        assertNull(CheckInRules.validate(details(readings = reading), NOW, METRICS))
        val kept = CheckInRules.validate(details(readings = reading), NOW, METRICS, keepMetricIds = setOf("retired"))
        assertNotNull(kept)
    }

    @Test
    fun aNewSheetMustBeWithinThirtyDaysButAnEditMayKeepItsOlderDay() {
        val old = details(time = NOW - 31.days)
        val limit = details(time = NOW - 30.days)
        val oldDay = CheckInRules.localDay(NOW - 31.days, "UTC")

        assertNull(CheckInRules.validate(old, NOW, METRICS))
        assertNotNull(CheckInRules.validate(limit, NOW, METRICS))
        assertNull(CheckInRules.validate(details(time = NOW + 2.days), NOW, METRICS))
        assertNotNull(CheckInRules.validate(old, NOW, METRICS, previousDay = oldDay))
        assertNull(CheckInRules.validate(details(time = NOW - 40.days), NOW, METRICS, previousDay = oldDay))
        assertNotNull(CheckInRules.validate(details(time = NOW + 1.hours), NOW, METRICS))
    }

    private fun details(
        time: Instant = NOW,
        note: String? = null,
        illnessId: String = "i1",
        readings: List<MetricReading> = emptyList(),
    ) = CheckInDetails(
        time,
        "UTC",
        note,
        travel = false,
        stress = false,
        entries = listOf(EntryDetails(illnessId, EntrySource.Sheet, readings)),
    )

    private companion object {
        val NOW: Instant = Instant.parse("2026-12-06T12:00:00Z")

        fun metric(id: String, type: MetricType, retired: Boolean = false) = Metric(
            id = id,
            illnessId = "i1",
            type = type,
            name = id,
            required = false,
            direction = MetricDirection.None,
            unit = null,
            position = 0,
            retiredAt = if (retired) NOW else null,
            replacesMetricId = null,
        )

        val METRICS = mapOf(
            "i1" to listOf(
                metric("scale", MetricType.Scale),
                metric("note", MetricType.Note),
                metric("photo", MetricType.Photo),
                metric("retired", MetricType.Scale, retired = true),
            ),
        )
    }
}
