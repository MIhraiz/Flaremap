package com.raddware.flaremap.core.data.meals

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class MealRulesTest {
    private val now = Instant.parse("2026-12-06T12:00:00Z")
    private val known = setOf("t1", "t2", "t3")

    private fun details(
        name: String? = "Porridge",
        time: Instant = now,
        zone: String = "UTC",
        tags: List<String> = listOf("t1"),
    ) = MealDetails(name, Portion.Small, time, zone, false, tags)

    private fun meal(id: String, name: String?, portion: Portion, vararg tags: String, minutes: Int = 0) = Meal(
        id, "p1", name, portion, now.minus(minutes.days), "UTC", 0, false, null, tags.toList(),
    )

    @Test
    fun theNameIsTrimmedAndBlankIsNoName() {
        assertEquals("Porridge", MealRules.validate(details(name = "  Porridge "), now, known)?.details?.name)
        assertNull(MealRules.validate(details(name = "   "), now, known)?.details?.name)
        assertNull(MealRules.validate(details(name = "x".repeat(MealRules.MAX_NAME + 1)), now, known))
    }

    @Test
    fun tagsMustBeKnownDistinctAndFew() {
        assertNull(MealRules.validate(details(tags = listOf("t9")), now, known))
        assertNull(MealRules.validate(details(tags = listOf("t1", "t1")), now, known))
        assertTrue(MealRules.validate(details(tags = emptyList()), now, known) != null)
        val many = (1..MealRules.MAX_TAGS + 1).map { "x$it" }
        assertNull(MealRules.validate(details(tags = many), now, many.toSet()))
    }

    @Test
    fun theDayIsTodayBackThirtyDaysInTheMealsZone() {
        assertTrue(MealRules.validate(details(time = now - 30.days), now, known) != null)
        assertNull(MealRules.validate(details(time = now - 31.days), now, known))
        assertNull(MealRules.validate(details(zone = "Nowhere/Land"), now, known))
        val late = Instant.parse("2026-12-06T23:30:00Z")
        assertEquals(20_793L, MealRules.validate(details(time = late), late, known)?.localDay)
        assertEquals(20_794L, MealRules.validate(details(time = late, zone = "Asia/Amman"), late, known)?.localDay)
    }

    @Test
    fun anEditMayKeepAnOldDayButNeverMoveToOneOutsideTheWindow() {
        val old = now - 40.days
        val oldDay = MealRules.validate(details(time = old), old, known)?.localDay

        assertNull(MealRules.validate(details(time = old), now, known))
        assertEquals(oldDay, MealRules.validate(details(time = old), now, known, previousDay = oldDay)?.localDay)
        assertNull(MealRules.validate(details(time = old + 1.days), now, known, previousDay = oldDay))
    }

    @Test
    fun aUsualMealNeedsANameAndKnownTags() {
        assertEquals(
            "Oats",
            MealRules.validateUsual(UsualMealDetails(" Oats ", Portion.Large, listOf("t1")), known)?.name,
        )
        assertNull(MealRules.validateUsual(UsualMealDetails("  ", Portion.Large, emptyList()), known))
        assertNull(MealRules.validateUsual(UsualMealDetails("Oats", Portion.Large, listOf("t9")), known))
    }

    @Test
    fun recentIsTheFirstTenDistinctMealsAndSameMeansNamePortionAndTags() {
        val newestFirst = listOf(
            meal("a", "Oats", Portion.Small, "t1", "t2"),
            meal("b", "oats", Portion.Small, "t2", "t1"),
            meal("c", "Oats", Portion.Large, "t1", "t2"),
            meal("d", null, Portion.Small),
            meal("e", null, Portion.Small),
            meal("f", "Oats", Portion.Small, "t1"),
        )

        assertEquals(listOf("a", "c", "d", "f"), MealRules.recent(newestFirst).map { it.id })
        val many = (1..25).map { meal("m$it", "Meal $it", Portion.Small) }
        assertEquals(MealRules.RECENT_COUNT, MealRules.recent(many).size)
        assertEquals("m1", MealRules.recent(many).first().id)
    }

    @Test
    fun aTagNameIsTrimmedNotBlankAndCompareByLowerCase() {
        assertEquals("Dairy", TagRules.validName(" Dairy "))
        assertNull(TagRules.validName(" "))
        assertNull(TagRules.validName("x".repeat(TagRules.MAX_NAME + 1)))
        assertEquals(TagRules.key("DAIRY"), TagRules.key(" dairy"))
    }
}
