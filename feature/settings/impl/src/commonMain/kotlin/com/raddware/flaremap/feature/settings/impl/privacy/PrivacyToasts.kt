package com.raddware.flaremap.feature.settings.impl.privacy

import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import org.koin.core.annotation.Factory

/** Privacy's toasts, one set for each ViewModel, so Koin can give it to the ViewModel and the Processor. */
@Factory
internal class PrivacyToasts(toaster: Toaster) : SettingsToasts<PrivacyIntent>(toaster)
