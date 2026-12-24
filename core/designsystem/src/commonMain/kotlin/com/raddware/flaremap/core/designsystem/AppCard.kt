package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

internal const val CARD_SURFACE_TAG = "AppCard.surface"

/**
 * A card (`DESIGN_SYSTEM.md` sections 3.2, 6, 10 and 11; proof slice design, c5): `surfaceContainer` with
 * `extraLarge` corners, the card padding of section 6 and no shadow; its [content] is in `onSurface`. It fills the
 * width it is given up to 720dp and sits at the start of it, at every window width, so a wide pane leaves the space
 * at its end (n3). Its height comes from its content, so it grows at 200% font (UI-15). It is Material's `Card`
 * (UI-17): no role, name or action of its own, but marked a container, which desktop screen readers read as a group
 * (owner, 2026-12-05; proof slice `REVIEW.md` d35). A tap on it stays on it and reaches nothing behind (d36).
 *
 * It is also the bento card of section 11; the form that takes a tap is the overload with `onClick`. A tile of the
 * bento grid passes [readableWidth] false, and the card then fills the whole width it is given: the 720dp rule is for a
 * detail's text card.
 */
@Composable
public fun AppCard(
    modifier: Modifier = Modifier,
    readableWidth: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .cardWidth(readableWidth)
            .testTag(CARD_SURFACE_TAG),
        shape = AppTheme.shapes.extraLarge,
        colors = appCardColors(),
    ) {
        Column(Modifier.padding(AppTheme.spacing.cardPadding), content = content)
    }
}

/**
 * The [AppCard] that is one button, such as the suspect card on Today: the same surface, width and padding, on
 * Material's clickable `Card` (UI-17). It is read as a button, with the texts of its [content] merged into one name,
 * keyboard focus draws the focus ring around it, and it casts no shadow at rest, pressed, focused or hovered.
 */
@Composable
public fun AppCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    readableWidth: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLarge
    Card(
        onClick = onClick,
        modifier = modifier
            .cardWidth(readableWidth)
            .testTag(CARD_SURFACE_TAG)
            .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
            .semantics { role = Role.Button },
        shape = shape,
        colors = appCardColors(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            draggedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        interactionSource = interaction,
    ) {
        Column(Modifier.padding(AppTheme.spacing.cardPadding), content = content)
    }
}

private fun Modifier.cardWidth(readable: Boolean): Modifier = if (readable) appReadableWidth() else fillMaxWidth()

@Composable
private fun appCardColors(): CardColors = CardDefaults.cardColors(
    containerColor = AppTheme.colors.surfaceContainer,
    contentColor = AppTheme.colors.onSurface,
)

/** A detail's text card, as the proof slice shows it, and the same as a button, in every preview variant. */
@Preview
@Composable
private fun AppCardPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        Column(Modifier.padding(AppTheme.spacing.x4), Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
                    AppText(strings.sampleRowTitle, style = AppTheme.typography.headlineSmall)
                    AppText(strings.sampleCardText, style = AppTheme.typography.bodyLarge)
                }
            }
            AppCard(onClick = {}) {
                AppText(strings.sampleRowTitleSecond, style = AppTheme.typography.titleMedium)
                AppText(strings.sampleRowLine, style = AppTheme.typography.bodyMedium)
            }
        }
    }
}
