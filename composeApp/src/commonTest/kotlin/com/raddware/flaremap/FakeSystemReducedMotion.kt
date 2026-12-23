package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/** The device's preference as the test sets it; each collector sees the current value, then each change. */
internal class FakeSystemReducedMotion(asksForReducedMotion: Boolean = false) : SystemReducedMotion {
    private val value = MutableStateFlow(asksForReducedMotion)

    fun set(asksForReducedMotion: Boolean) {
        value.value = asksForReducedMotion
    }

    override fun observe(): Flow<Boolean> = value
}

/** Full motion: no stored motion setting, on a device without a preference. */
internal fun fullMotionSetting(): MotionSetting =
    MotionSetting(NothingStoredSettingsStore, FakeDataOpening(), FakeSystemReducedMotion())

/** A store in which no setting is set. */
private object NothingStoredSettingsStore : SettingsStore {
    override fun observe(key: SettingKey): Flow<Outcome<String?>> = flowOf(Outcome.Success(null))

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}
