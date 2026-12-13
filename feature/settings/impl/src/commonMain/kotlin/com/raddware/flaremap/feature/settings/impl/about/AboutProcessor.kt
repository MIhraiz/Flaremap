package com.raddware.flaremap.feature.settings.impl.about

import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.feature.settings.api.SettingsNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val NAVIGATE_KEY = "navigate"

/**
 * Reads the app's version from [buildInfo] and goes where the user asks through [navigation] (NAV-03); it never writes
 * State (MVI-07). Reading the version cannot fail: it is part of the build.
 */
internal class AboutProcessor(private val buildInfo: BuildInfo, private val navigation: SettingsNavigation) :
    Processor<AboutIntent, AboutState, AboutPartial, Nothing> {
    override fun process(intent: AboutIntent, state: () -> AboutState): Flow<Output<AboutPartial, Nothing>> = flow {
        when (intent) {
            AboutIntent.Load -> emit(Output.Partial(AboutPartial.Loaded(buildInfo.appVersion)))
            AboutIntent.OpenLicences -> navigation.openLicences()
            AboutIntent.Back -> navigation.leaveAbout()
            AboutIntent.BackFromLicences -> navigation.leaveLicences()
        }
    }

    override fun failureOutput(intent: AboutIntent, failure: Throwable): Output<AboutPartial, Nothing>? =
        when (intent) {
            // A version that cannot be read is shown as no version: the screen leaves the line out.
            AboutIntent.Load -> Output.Partial(AboutPartial.Loaded(version = ""))

            AboutIntent.OpenLicences, AboutIntent.Back, AboutIntent.BackFromLicences -> null
        }
}

/** How each About intent runs (MVI-12): the version is read once; taps in the same event navigate once. */
internal fun aboutPolicy(intent: AboutIntent): IntentPolicy = when (intent) {
    AboutIntent.Load -> IntentPolicy.Once(LOAD_KEY)
    AboutIntent.OpenLicences, AboutIntent.Back, AboutIntent.BackFromLicences -> IntentPolicy.Once(NAVIGATE_KEY)
}
