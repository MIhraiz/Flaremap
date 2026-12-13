package com.raddware.flaremap.feature.settings.impl.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * About (settings design, part 2): the "About" top bar with Back, then the app's name, its version, the
 * not-medical-advice line and the tonal "Open-source licences" button, which opens a placeholder (owner, 2026-12-13).
 * The version line is left out when the build has none, as on a desktop run (S564). Nothing here can fail to load.
 */
@Composable
internal fun AboutScreen(state: AboutState, onIntent: (AboutIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentSettingsStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(title = strings.about, back = AppTopBarBack(strings.back) { onIntent(AboutIntent.Back) })
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(AboutIntent.Load) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            AboutContent(state, onIntent)
        }
    }
}

@Composable
private fun AboutContent(state: AboutState, onIntent: (AboutIntent) -> Unit) {
    val strings = currentSettingsStrings()
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(sideBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppTheme.spacing.x4, vertical = AppTheme.spacing.x2),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
    ) {
        AppText(text = strings.appName, style = AppTheme.typography.headlineLarge)
        if (state.version.isNotBlank()) {
            AppText(
                text = strings.version(state.version),
                style = AppTheme.typography.bodyLarge,
                color = AppTheme.colors.onSurfaceVariant,
            )
        }
        AppText(text = strings.aboutLine, style = AppTheme.typography.bodyMedium)
        AppButton(text = strings.licences, onClick = { onIntent(AboutIntent.OpenLicences) })
    }
}

@Preview
@Composable
private fun AboutScreenPreview(
    @PreviewParameter(AboutPreviewProvider::class) preview: ThemedPreviewParameter<AboutState>,
) {
    AppPreview(preview.config) {
        AboutScreen(state = preview.value, onIntent = {})
    }
}
