package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

internal const val NOTE_SURFACE_TAG = "AppNote.surface"

/**
 * A neutral note in place of a control the device cannot offer (settings design, `HANDOFF.md` part 2, "Not
 * available"; ARCH-02): Material's `Surface` (UI-17) in `surfaceContainerHigh` with `large` corners, holding [text] in
 * `bodyMedium` and `onSurfaceVariant`. It fills the width it is given and its height comes from its text, so it grows
 * at 200% font (UI-15). It has no role or action: screen readers read its text.
 *
 * With [action], a tonal button under the text, it also says that something did not work ("The export didn't finish",
 * "Try again"; settings `REVIEW.md` c3). Such a note comes while the screen is open, so screen readers are told of it.
 */
@Composable
public fun AppNote(text: String, modifier: Modifier = Modifier, action: AppNoteAction? = null) {
    val spacing = AppTheme.spacing
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(NOTE_SURFACE_TAG)
            .semantics { if (action != null) liveRegion = LiveRegionMode.Polite },
        shape = AppTheme.shapes.large,
        color = AppTheme.colors.surfaceContainerHigh,
        contentColor = AppTheme.colors.onSurfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = spacing.x4, vertical = spacing.x3),
            verticalArrangement = Arrangement.spacedBy(spacing.x2),
        ) {
            AppText(
                text = text,
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.onSurfaceVariant,
            )
            action?.let { OnCardAppButton(it.label, it.onClick, leadingIcon = it.icon) }
        }
    }
}

/** The button under an [AppNote]: its [label], an optional [icon] before it, and what it does. */
public class AppNoteAction(
    public val label: String,
    public val icon: AppIconSource? = null,
    public val onClick: () -> Unit,
)

@Preview
@Composable
private fun AppNotePreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column {
            AppNote(strings.sampleRowLine, Modifier.padding(AppTheme.spacing.x4))
            AppNote(
                strings.sampleRowLine,
                Modifier.padding(AppTheme.spacing.x4),
                AppNoteAction(strings.sampleRowTitle, AppIcons.Retry) {},
            )
        }
    }
}
