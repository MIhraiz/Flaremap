package com.raddware.flaremap.feature.settings.impl.trackers

import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import org.koin.core.annotation.Factory

/** Trackers' toasts, one set for each ViewModel, so Koin can give it to the ViewModel and the Processor. */
@Factory
internal class TrackersToasts(toaster: Toaster) : SettingsToasts<TrackersIntent>(toaster)
