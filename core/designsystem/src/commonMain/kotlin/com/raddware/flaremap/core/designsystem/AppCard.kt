package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_card_text
import flaremap.core.designsystem.generated.resources.preview_row_title
import org.jetbrains.compose.resources.stringResource

/** The widest a text card gets, so its lines stay readable (`DESIGN_SYSTEM.md` section 10; owner, 2026-12-03, n3). */
private val CardMaxWidth = 720.dp

internal const val CARD_SURFACE_TAG = "AppCard.surface"

/**
 * A card (`DESIGN_SYSTEM.md` sections 3.2, 6, 10 and 11; proof slice design, c5): `surfaceContainer` with
 * `extraLarge` corners, the card padding of section 6 and no shadow; its [content] is in `onSurface`. It fills the
 * width it is given up to 720dp and sits at the start of it, at every window width, so a wide pane leaves the space
 * at its end (n3). Its height comes from its content, so it grows at 200% font (UI-15). It is Material's `Card`
 * (UI-17): no role, name or action of its own, but marked a container, which desktop screen readers read as a group
 * (owner, 2026-12-05; proof slice `REVIEW.md` d35). A tap on it stays on it and reaches nothing behind (d36).
 */
@Composable
public fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.Start)
            .widthIn(max = CardMaxWidth)
            .fillMaxWidth()
            .testTag(CARD_SURFACE_TAG),
        shape = AppTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = AppTheme.colors.surfaceContainer,
            contentColor = AppTheme.colors.onSurface,
        ),
    ) {
        Column(Modifier.padding(AppTheme.spacing.cardPadding), content = content)
    }
}

/** A detail's text card, as the proof slice shows it, in every preview variant. */
@Preview
@Composable
private fun AppCardPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppCard(Modifier.padding(AppTheme.spacing.x4)) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
                AppText(stringResource(Res.string.preview_row_title), style = AppTheme.typography.headlineSmall)
                AppText(stringResource(Res.string.preview_card_text), style = AppTheme.typography.bodyLarge)
            }
        }
    }
}
