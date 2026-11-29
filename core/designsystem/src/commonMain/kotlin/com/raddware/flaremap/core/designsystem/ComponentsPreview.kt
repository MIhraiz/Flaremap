package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_action
import flaremap.core.designsystem.generated.resources.preview_field
import flaremap.core.designsystem.generated.resources.preview_loading
import flaremap.core.designsystem.generated.resources.preview_switch
import flaremap.core.designsystem.generated.resources.preview_value
import org.jetbrains.compose.resources.stringResource

/** The first components together, in every preview variant. */
@Preview
@Composable
private fun ComponentsPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) { Components() }
}

/** The same, right to left with the Arabic strings, through the annotation's locale (D15; unproven until seen). */
@Preview(locale = "ar")
@Composable
private fun ComponentsArabicPreview() {
    AppPreview(PreviewConfig.Rtl) { Components() }
}

@Composable
private fun Components() {
    Column(
        modifier = Modifier.padding(AppTheme.spacing.x4),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3),
    ) {
        AppText(stringResource(Res.string.preview_field), style = AppTheme.typography.titleMedium)
        AppButton(text = stringResource(Res.string.preview_action), onClick = {})
        AppTextField(
            value = stringResource(Res.string.preview_value),
            onValueChange = {},
            label = stringResource(Res.string.preview_field),
        )
        AppSwitch(checked = true, onCheckedChange = {}, label = stringResource(Res.string.preview_switch))
        AppProgressIndicator(contentDescription = stringResource(Res.string.preview_loading))
    }
}
