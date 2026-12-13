package com.raddware.flaremap.feature.settings.impl.about

import com.raddware.flaremap.core.mvi.ScreenPhase

/**
 * About (design 16, `about-content`; review 16-b10): the app's name, its [version], what it is and the licences
 * button. [version] is empty when the build has no version, as the desktop run has none (`BuildInfo`).
 */
internal data class AboutState(val phase: ScreenPhase = ScreenPhase.Loading, val version: String = "")

internal sealed interface AboutIntent {
    /** A start intent: reads the version. */
    data object Load : AboutIntent

    /** "Open-source licences". */
    data object OpenLicences : AboutIntent

    /** About's top bar's Back. */
    data object Back : AboutIntent

    /** The licences screen's top bar's Back: the licences share About's ViewModel but leave on their own. */
    data object BackFromLicences : AboutIntent
}

internal sealed interface AboutPartial {
    data class Loaded(val version: String) : AboutPartial
}
