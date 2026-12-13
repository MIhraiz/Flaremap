package com.raddware.flaremap.feature.settings.impl.list

import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import org.koin.core.annotation.Factory

/** The Settings list's toasts, one set for each ViewModel, so Koin can give it to the ViewModel and the Processor. */
@Factory
internal class SettingsListToasts(toaster: Toaster) : SettingsToasts<SettingsListIntent>(toaster)
