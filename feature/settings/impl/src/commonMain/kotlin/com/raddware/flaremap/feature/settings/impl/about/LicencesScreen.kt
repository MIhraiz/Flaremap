package com.raddware.flaremap.feature.settings.impl.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.PreviewConfig
import com.raddware.flaremap.core.designsystem.PreviewConfigProvider
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * The open-source licences, a placeholder until the list exists (owner, 2026-12-13): the "Open-source licences" top bar
 * with Back, so the screen can be left on iOS and on desktop, and nothing under it. Its entry uses About's ViewModel,
 * State and intents, so its Back leaves the licences.
 */
@Composable
internal fun LicencesScreen(state: AboutState, onIntent: (AboutIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentSettingsStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(
            title = strings.licences,
            back = AppTopBarBack(strings.back) { onIntent(AboutIntent.BackFromLicences) },
        )
        ScreenStateLayout(phase = state.phase, onRetry = { onIntent(AboutIntent.Load) }) {}
    }
}

@Preview
@Composable
private fun LicencesScreenPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) { LicencesScreen(AboutState(ScreenPhase.Content()), onIntent = {}) }
}
