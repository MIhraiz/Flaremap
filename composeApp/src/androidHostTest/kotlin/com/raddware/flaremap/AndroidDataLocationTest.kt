package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DataPlace
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidDataLocationTest {
    @Test
    fun theDataIsOnThePhoneAndInNoCloudBackup() = assertEquals(DataPlace.PhoneOnly, AndroidDataLocation().place)
}
