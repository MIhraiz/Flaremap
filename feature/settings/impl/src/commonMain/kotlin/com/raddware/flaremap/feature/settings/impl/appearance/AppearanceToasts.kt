package com.raddware.flaremap.feature.settings.impl.appearance

import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import org.koin.core.annotation.Factory

/** Appearance's toasts, one set for each ViewModel, so Koin can give it to the ViewModel and the Processor. */
@Factory
internal class AppearanceToasts(toaster: Toaster) : SettingsToasts<AppearanceIntent>(toaster)
