package com.raddware.flaremap

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeSettingsStore

/** A [BuildInfo] of [platform] for tests; the rest is fixed. */
internal fun buildInfoOf(platform: String): BuildInfo = object : BuildInfo {
    override val isDebug: Boolean = true
    override val appVersion: String = "1.0.0"
    override val platform: String = platform
    override val buildNumber: String = "1"
    override val systemVersion: String = "Test 1"
}

/** The settings of the window's look; the display size, unless given, is an unset one on a phone. */
internal fun appearanceOf(
    theme: ThemeSetting,
    motion: MotionSetting,
    displaySize: DisplaySizeSetting =
        DisplaySizeSetting(FakeSettingsStore(), FakeDataOpening(), buildInfoOf("Android")),
): AppearanceSettings = AppearanceSettings(theme, motion, displaySize)
