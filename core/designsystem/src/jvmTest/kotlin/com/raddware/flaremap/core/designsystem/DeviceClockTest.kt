package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** The desktop's clock comes from its locale, which a test can set; a phone's comes from its own setting. */
@OptIn(ExperimentalTestApi::class)
class DeviceClockTest {
    private fun clockIn(locale: Locale): Boolean? {
        val before = Locale.getDefault()
        var is24Hour: Boolean? = null
        try {
            Locale.setDefault(locale)
            runComposeUiTest { setContent { is24Hour = deviceUses24HourClock() } }
        } finally {
            Locale.setDefault(before)
        }
        return is24Hour
    }

    @Test
    fun theClockIsTheDevices() {
        assertEquals(false, clockIn(Locale.US))
        assertEquals(true, clockIn(Locale.GERMANY))
    }
}
