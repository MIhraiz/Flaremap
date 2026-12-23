package com.raddware.flaremap.feature.settings.impl.logs

import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import org.koin.core.annotation.Factory

/** The screen's toasts, one set for each ViewModel, so Koin can give it to the ViewModel and the Processor. */
@Factory
internal class LogsToasts(toaster: Toaster) : SettingsToasts<LogsIntent>(toaster)
