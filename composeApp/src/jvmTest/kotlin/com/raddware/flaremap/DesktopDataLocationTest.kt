package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DataPlace
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopDataLocationTest {
    @Test
    fun theDataIsOnTheComputerAndItsBackups() =
        assertEquals(DataPlace.ComputerAndItsBackups, DesktopDataLocation().place)
}
