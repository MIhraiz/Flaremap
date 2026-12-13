package com.raddware.flaremap.core.testing

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FakeSettingsStoreTest {
    @Test
    fun anUnsetKeyIsNullAndAWriteIsSeenByTheNextRead() = runTest {
        val store = FakeSettingsStore()
        assertEquals(Outcome.Success(null), store.observe(SettingKey.ThemeMode).first())

        assertEquals(Outcome.Success(Unit), store.put(SettingKey.ThemeMode, "dark"))

        assertEquals(Outcome.Success("dark"), store.observe(SettingKey.ThemeMode).first())
        assertEquals(listOf(SettingKey.ThemeMode to "dark"), store.writes)
        assertNull(store.valueOf(SettingKey.MotionMode))
    }

    @Test
    fun aFailedWriteStoresNothingAndAFailedReadEndsTheFlow() = runTest {
        val store = FakeSettingsStore(mapOf(SettingKey.Haptics to "off"))
        store.writeFailure = AppError.Storage
        store.readFailure = AppError.Storage

        assertEquals(Outcome.Failure(AppError.Storage), store.put(SettingKey.Haptics, "on"))
        assertEquals("off", store.valueOf(SettingKey.Haptics))
        assertEquals(emptyList(), store.writes)
        assertEquals(listOf(Outcome.Failure(AppError.Storage)), store.observe(SettingKey.Haptics).toList())
    }
}
