package com.raddware.flaremap.core.common

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemTimeZoneSourceTest {
    @Test
    fun theZoneIsTheSystemsAndOneThatExists() {
        val zoneId = SystemTimeZoneSource().zoneId()

        assertEquals(TimeZone.currentSystemDefault().id, zoneId)
        assertEquals(zoneId, TimeZone.of(zoneId).id)
    }
}
