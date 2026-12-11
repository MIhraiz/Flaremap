package com.raddware.flaremap.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals

class IsolateTest {
    @Test
    fun theValueIsWrappedInFirstStrongAndPopDirectionalIsolates() {
        assertEquals("\u2068Ibuprofen 200 mg\u2069", isolate("Ibuprofen 200 mg"))
    }

    @Test
    fun anEmptyValueIsStillIsolated() {
        assertEquals("\u2068\u2069", isolate(""))
    }
}
