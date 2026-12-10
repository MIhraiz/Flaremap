package com.raddware.flaremap.core.analysis.gate

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals

class DataGateTest {
    private data class Case(
        val name: String,
        val days: List<Long>,
        val from: Long = 100,
        val to: Long = 113,
        val span: Int = GATE_MIN_SPAN_DAYS,
        val needed: Int = GATE_MIN_DAYS_WITH_ENTRIES,
        val expected: Outcome<Boolean>,
    )

    private val met = Outcome.Success(true)
    private val notMet = Outcome.Success(false)
    private val invalid = Outcome.Failure(AppError.Invalid)

    private val cases = listOf(
        Case("14 days with 7 entry days meets it", (100L..106L).toList(), expected = met),
        Case("6 entry days do not", (100L..105L).toList(), expected = notMet),
        Case("13 days with plenty of entries do not", (100L..112L).toList(), to = 112, expected = notMet),
        Case("a longer range with 7 entry days meets it", (100L..106L).toList(), to = 200, expected = met),
        Case("repeated days count once", List(10) { 100L }, expected = notMet),
        Case("days outside the range count for nothing", (90L..99L).toList() + (114L..120L), expected = notMet),
        Case("7 days inside plus others outside meets it", (96L..102L).toList() + (110L..113L), expected = met),
        Case("a range ending before it starts is invalid", emptyList(), from = 5, to = 4, expected = invalid),
        Case("a span under 1 is invalid", emptyList(), span = 0, expected = invalid),
        Case("entry days under 1 are invalid", emptyList(), needed = 0, expected = invalid),
        Case("more entry days than span days is invalid", emptyList(), span = 5, needed = 6, expected = invalid),
    )

    @Test
    fun theGateIsMetOnlyWithTheSpanAndTheEntryDays() {
        val failures = cases.mapNotNull { case ->
            val actual = dataGateIsMet(case.days, case.from, case.to, case.span, case.needed)
            if (actual == case.expected) null else "${case.name}: $actual"
        }
        assertEquals(emptyList(), failures)
    }

    @Test
    fun theGateValuesAreTheOwners() {
        assertEquals(listOf(14, 7), listOf(GATE_MIN_SPAN_DAYS, GATE_MIN_DAYS_WITH_ENTRIES))
    }
}
