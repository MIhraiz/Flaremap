package com.raddware.flaremap.core.data.illnesses

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IllnessRulesTest {
    @Test
    fun aNameIsTrimmedAndABlankOneIsNotValid() {
        assertEquals("Eczema", IllnessRules.validName("  Eczema\t"))
        assertNull(IllnessRules.validName(""))
        assertNull(IllnessRules.validName(" \n "))
    }

    @Test
    fun aMetricWithABlankNameCannotBeSaved() {
        assertNull(IllnessRules.validMetric(details(name = "  ")))
        assertEquals("Itch", IllnessRules.validMetric(details(name = " Itch "))?.name)
    }

    @Test
    fun aNameIsRepeatedWhateverItsCaseOrTheSpacesAroundIt() {
        assertNull(IllnessRules.repeatedName(emptyList()))
        assertNull(IllnessRules.repeatedName(listOf("Itch", "Itching", "الحكة")))
        assertEquals("itch", IllnessRules.repeatedName(listOf("Itch", "Sleep", " itch ")))
        assertEquals("الحكة", IllnessRules.repeatedName(listOf("الحكة", "الحكة")))
    }

    @Test
    fun aNameIsTakenByAnyOfTheOthers() {
        assertEquals(true, IllnessRules.isNameTaken(" ITCH ", listOf("Sleep", "Itch")))
        assertEquals(false, IllnessRules.isNameTaken("Itch", listOf("Sleep", "Itching")))
        assertEquals(false, IllnessRules.isNameTaken("Itch", emptyList()))
    }

    @Test
    fun aTypeWithoutADirectionIsStoredWithNone() {
        val types = MetricType.entries.filterNot { it.hasDirection }
        assertEquals(
            listOf(MetricType.YesNo, MetricType.Bristol, MetricType.BodyArea, MetricType.Photo, MetricType.Note),
            types,
        )
        types.forEach { type ->
            val valid = IllnessRules.validMetric(details(type = type, direction = MetricDirection.Higher))
            assertEquals(MetricDirection.None, valid?.direction, "$type")
        }
    }

    @Test
    fun aTypeWithADirectionKeepsItAndCannotBeSavedWithNone() {
        MetricType.entries.filter { it.hasDirection }.forEach { type ->
            assertEquals(
                MetricDirection.Higher,
                IllnessRules.validMetric(details(type = type, direction = MetricDirection.Higher))?.direction,
                "$type",
            )
            assertNull(IllnessRules.validMetric(details(type = type, direction = MetricDirection.None)), "$type")
        }
    }

    @Test
    fun onlyACountKeepsItsUnitTrimmedAndABlankOneIsNone() {
        assertEquals("episodes", IllnessRules.validMetric(details(MetricType.Count, unit = " episodes "))?.unit)
        assertNull(IllnessRules.validMetric(details(MetricType.Count, unit = "  "))?.unit)
        assertNull(IllnessRules.validMetric(details(MetricType.Scale, unit = "episodes"))?.unit)
        assertNull(IllnessRules.validMetric(details(MetricType.Duration, unit = "min"))?.unit)
    }

    @Test
    fun aChangeOfTypeOrUnitNeedsAReplacementAndNothingElseDoes() {
        val count = metric(MetricType.Count, unit = "puffs")

        assertTrue(IllnessRules.needsReplacement(count, details(MetricType.Scale)))
        assertTrue(IllnessRules.needsReplacement(count, details(MetricType.Count, unit = "doses")))
        assertTrue(IllnessRules.needsReplacement(count, details(MetricType.Count, unit = null)))
        val renamed = details(MetricType.Count, "Renamed", false, MetricDirection.Higher, unit = "puffs")
        assertFalse(IllnessRules.needsReplacement(count, renamed))
    }

    /** A form compares the details it was filled with by the same rule. */
    @Test
    fun theRuleIsTheSameForAMetricKnownByItsDetails() {
        val count = details(MetricType.Count, unit = "puffs")

        assertTrue(IllnessRules.needsReplacement(count, details(MetricType.Scale, unit = "puffs")))
        assertTrue(IllnessRules.needsReplacement(count, details(MetricType.Count, unit = "doses")))
        assertTrue(IllnessRules.needsReplacement(count, details(MetricType.Count, unit = null)))
        val renamed = details(MetricType.Count, "Renamed", false, MetricDirection.Higher, unit = "puffs")
        assertFalse(IllnessRules.needsReplacement(count, renamed))
    }

    @Test
    fun anOrderMustListEveryActiveIdOnce() {
        assertTrue(IllnessRules.isCompleteOrder(listOf("a", "b", "c"), listOf("c", "a", "b")))
        assertTrue(IllnessRules.isCompleteOrder(emptyList(), emptyList()))
        assertFalse(IllnessRules.isCompleteOrder(listOf("a", "b"), listOf("a")))
        assertFalse(IllnessRules.isCompleteOrder(listOf("a", "b"), listOf("a", "a")))
        assertFalse(IllnessRules.isCompleteOrder(listOf("a", "b"), listOf("a", "x")))
        assertFalse(IllnessRules.isCompleteOrder(listOf("a", "b"), listOf("a", "b", "c")))
    }

    private fun details(
        type: MetricType = MetricType.Scale,
        name: String = "Itch",
        required: Boolean = true,
        direction: MetricDirection = MetricDirection.Lower,
        unit: String? = null,
    ) = MetricDetails(type, name, required, direction, unit)

    private fun metric(type: MetricType, unit: String?) =
        Metric("m", "i", type, "Name", true, MetricDirection.Lower, unit, 0, null, null)
}
