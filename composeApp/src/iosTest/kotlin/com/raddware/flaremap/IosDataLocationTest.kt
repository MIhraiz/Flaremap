package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DataPlace
import kotlin.test.Test
import kotlin.test.assertEquals

class IosDataLocationTest {
    @Test
    fun theDataIsOnThePhoneAndInItsBackups() = assertEquals(DataPlace.PhoneAndItsBackups, IosDataLocation().place)
}
