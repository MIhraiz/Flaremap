package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.designsystem.PreviewConfig
import com.raddware.flaremap.core.designsystem.PreviewConfigProvider
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction

/**
 * Shown in place of the app while the data cannot be opened (ADR 0014, decision 1; ADR 0015; S910, S1004): never
 * onboarding, which would look like lost data. It leaves by itself once an attempt works.
 */
@Composable
internal fun StartErrorScreen(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalAppStrings.current
    AppScaffold(modifier) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            ErrorState(
                message = strings.shell.startDidNotLoad,
                action = ErrorStateAction(strings.ui.retry, onClick = onRetry, icon = AppIcons.Retry),
            )
        }
    }
}

@Preview
@Composable
private fun StartErrorScreenPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        ProvideAppStrings(LocalAppLanguage.current) { StartErrorScreen(onRetry = {}) }
    }
}
