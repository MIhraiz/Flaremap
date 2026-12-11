package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/** The first components together, in every preview variant. */
@Preview
@Composable
private fun ComponentsPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) { Components() }
}

/** The same, right to left, with the Arabic strings the theme's language gives. */
@Preview(locale = "ar")
@Composable
private fun ComponentsArabicPreview() {
    AppPreview(PreviewConfig.Rtl) { Components() }
}

@Composable
private fun Components() {
    val strings = currentDesignSystemStrings()
    Column(
        modifier = Modifier.padding(AppTheme.spacing.x4),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x3),
    ) {
        AppText(strings.sampleField, style = AppTheme.typography.titleMedium)
        AppButton(text = strings.sampleAction, onClick = {})
        AppTextField(
            value = strings.sampleValue,
            onValueChange = {},
            label = strings.sampleField,
        )
        AppSwitch(checked = true, onCheckedChange = {}, label = strings.sampleSwitch)
        AppProgressIndicator(contentDescription = strings.sampleLoading)
    }
}
