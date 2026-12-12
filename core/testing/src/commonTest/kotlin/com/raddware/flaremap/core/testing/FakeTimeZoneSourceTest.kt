package com.raddware.flaremap.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals

class FakeTimeZoneSourceTest {
    @Test
    fun itGivesTheZoneTheTestSets() {
        val source = FakeTimeZoneSource()
        assertEquals("UTC", source.zoneId())

        source.zone = "Asia/Amman"

        assertEquals("Asia/Amman", source.zoneId())
    }
}
