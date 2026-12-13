package com.raddware.flaremap

import org.koin.core.annotation.Single

/** The three settings that shape how the window looks, which [FlaremapTheme] follows together. */
@Single
internal class AppearanceSettings(
    val theme: ThemeSetting,
    val motion: MotionSetting,
    val displaySize: DisplaySizeSetting,
)
