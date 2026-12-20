package com.raddware.flaremap.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals

class GroupedNumberTest {
    @Test
    fun theThousandsAreSeparated() {
        val shown = listOf(0, 7, 412, 1_000, 2_100, 12_345, 804_000, 1_000_000, -100, -2_100, Int.MIN_VALUE)
            .map(::groupedNumber)

        assertEquals(
            listOf(
                "0",
                "7",
                "412",
                "1,000",
                "2,100",
                "12,345",
                "804,000",
                "1,000,000",
                "-100",
                "-2,100",
                "-2,147,483,648",
            ),
            shown,
        )
    }
}
