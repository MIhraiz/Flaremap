package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

internal const val NOTE_SURFACE_TAG = "AppNote.surface"

/**
 * A neutral note in place of a control the device cannot offer (settings design, `HANDOFF.md` part 2, "Not
 * available"; ARCH-02): Material's `Surface` (UI-17) in `surfaceContainerHigh` with `large` corners, holding [text] in
 * `bodyMedium` and `onSurfaceVariant`. It fills the width it is given and its height comes from its text, so it grows
 * at 200% font (UI-15). It has no role or action: screen readers read its text.
 */
@Composable
public fun AppNote(text: String, modifier: Modifier = Modifier) {
    val spacing = AppTheme.spacing
    Surface(
        modifier = modifier.fillMaxWidth().testTag(NOTE_SURFACE_TAG),
        shape = AppTheme.shapes.large,
        color = AppTheme.colors.surfaceContainerHigh,
        contentColor = AppTheme.colors.onSurfaceVariant,
    ) {
        AppText(
            text = text,
            modifier = Modifier.padding(horizontal = spacing.x4, vertical = spacing.x3),
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
}

@Preview
@Composable
private fun AppNotePreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppNote(currentDesignSystemStrings().sampleRowLine, Modifier.padding(AppTheme.spacing.x4))
    }
}
