package com.raddware.flaremap.feature.settings.impl.privacy

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The texts Privacy writes are the ones the rest of the app reads (S775): `:composeApp`'s `MaskingSwitch` reads
 * "on" for the masking, and the `lock` feature will read the lock and its timeout. The literals here are this side's
 * half; `MaskingSwitchTest` in `:composeApp` holds the other.
 */
class LockTimeoutTest {
    @Test
    fun eachSettingIsStoredAsItsAgreedText() {
        assertEquals(listOf("0", "1", "5", "15"), LockTimeout.entries.map { it.storedText })
        assertEquals("on", PRIVACY_ON)
        assertEquals("off", PRIVACY_OFF)
    }

    @Test
    fun eachStoredTextReadsBackAndAnythingElseIsTheDefault() {
        LockTimeout.entries.forEach { assertEquals(it, lockTimeoutOf(it.storedText)) }
        for (text in listOf(null, "", "2", "01", "one")) assertEquals(LockTimeout.OneMinute, lockTimeoutOf(text))
        assertEquals(listOf(true, false, false, false), listOf("on", "off", null, "ON").map(::privacyOn))
    }
}
