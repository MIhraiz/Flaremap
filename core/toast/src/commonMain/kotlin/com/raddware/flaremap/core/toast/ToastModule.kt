package com.raddware.flaremap.core.toast

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import kotlin.time.TimeSource

/** The toast module's definitions (ADR 0005): one [ToastCenter] for the app, which features receive as [Toaster]. */
@Module
@ComponentScan
public class ToastModule {
    /** The toast store, timed from the monotonic source, the one place it is named (KT-05). */
    @Single
    internal fun toastCenter(): ToastCenter = ToastCenter(TimeSource.Monotonic.markNow())

    @Single
    internal fun toaster(center: ToastCenter): Toaster = center
}
