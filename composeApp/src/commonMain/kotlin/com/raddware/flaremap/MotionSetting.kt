package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.whenOpen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Single

/** The stored text of [SettingKey.MotionMode]: follow the device. */
internal const val MOTION_SYSTEM: String = "system"

/** The stored text of [SettingKey.MotionMode]: always reduced. */
internal const val MOTION_REDUCED: String = "reduced"

/** The stored text of [SettingKey.MotionMode]: always full. */
internal const val MOTION_FULL: String = "full"

/** The motion the user chose in Settings (SPEC H4; owner, 2026-11-30). [System], the default, follows the device. */
internal enum class MotionMode {
    System,
    Reduced,
    Full,
    ;

    /**
     * Whether motion is reduced in this mode on a device that does or does not [deviceAsksForReducedMotion]
     * (`DESIGN_SYSTEM.md` section 7). Flare mode, once built, also reduces motion: it joins here as one more reason,
     * whatever the mode.
     */
    fun isReduced(deviceAsksForReducedMotion: Boolean): Boolean = when (this) {
        System -> deviceAsksForReducedMotion
        Reduced -> true
        Full -> false
    }
}

/** [text] as a mode; anything but [MOTION_REDUCED] and [MOTION_FULL] is the default (ARCH-04). */
internal fun motionModeOf(text: String?): MotionMode = when (text) {
    MOTION_REDUCED -> MotionMode.Reduced
    MOTION_FULL -> MotionMode.Full
    else -> MotionMode.System
}

/**
 * The motion the user chose, read from the stored setting like [ThemeSetting], and the device's own preference. A
 * single, so it outlives an Android activity: [lastMode] and [lastDeviceValue] let a recreated root start with the
 * motion already in use.
 */
@Single
internal class MotionSetting(
    private val settings: SettingsStore,
    private val opening: DataOpening,
    private val device: SystemReducedMotion,
) {
    private val lastStored = MutableStateFlow(MotionMode.System)
    private val lastDevice = MutableStateFlow(false)

    /** The mode [modes] last gave in this process; [MotionMode.System] before the first read. */
    val lastMode: MotionMode get() = lastStored.value

    /** The value [deviceAsksForReducedMotion] last gave in this process; no preference before the first read. */
    val lastDeviceValue: Boolean get() = lastDevice.value

    /**
     * The stored mode once the data is open, then each change. Not set, or a text that is none of the three, is
     * [MotionMode.System]. A failed read gives nothing, so the motion keeps its mode, and changes are not followed
     * until [modes] is collected again, as for the theme. The device's value is followed meanwhile, because it is read
     * apart.
     */
    fun modes(): Flow<MotionMode> = opening.whenOpen { settings.observe(SettingKey.MotionMode) }.mapNotNull { outcome ->
        when (outcome) {
            is Outcome.Failure -> null
            is Outcome.Success -> motionModeOf(outcome.value)
        }
    }.onEach { lastStored.value = it }

    /** Whether the device asks for reduced motion, then each change. */
    fun deviceAsksForReducedMotion(): Flow<Boolean> = device.observe().onEach { lastDevice.value = it }
}
