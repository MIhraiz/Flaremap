package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The illness card's minimum height at Default and at Compact density (`DESIGN_SYSTEM.md` sections 6 and 6.1). */
internal val IllnessCardMinHeight = 72.dp
internal val CompactIllnessCardMinHeight = 56.dp

internal const val ILLNESS_CARD_MARK_TAG = "AppIllnessCard.mark"
internal const val ILLNESS_CARD_VALUE_TAG = "AppIllnessCard.value"
internal const val ILLNESS_CARD_FORWARD_TAG = "AppIllnessCard.forward"

/**
 * What an illness card says beside the name: its [line] ("Today", "No entry yet"), its [value] as shown (a number, a
 * band such as "7–8", or a dash), and the value as a screen reader says it, [spokenValue], which the caller words when
 * the shown form does not read well (a dash, a band).
 */
@Immutable
public data class AppIllnessCardText(val line: String, val value: String, val spokenValue: String = value)

/**
 * One illness in the Illnesses list (`DESIGN_SYSTEM.md` sections 6 and 11; illness profiles design, 04-b8): a
 * `surfaceContainer` card with `extraLarge` corners, at least 72dp high (56dp at Compact density) and growing with its
 * text at 200% (UI-15). It holds the illness's mark, its identity shape in its accent container with its initial
 * (owner, 2026-12-12, "Identity shape now", in place of the severity shape drawn in 04-b8), then the name in
 * `titleMedium` with [text]'s line under it in `bodyMedium` `onSurfaceVariant`, the value in `titleLarge` and
 * `ic_forward`, which mirrors right to left (UI-05).
 *
 * The whole card is one button, read as the name, the line, then the spoken value (A11Y-03); the mark only decorates.
 * [selected] marks the illness open beside the list: the card turns `primaryContainer` with its content in
 * `onPrimaryContainer` and is read as "selected", so the selection is not colour alone (A11Y-04); an unselected card
 * has no selected state. It is Material's clickable `Card` (UI-17); keyboard focus draws the focus ring.
 */
@Composable
public fun AppIllnessCard(
    identity: AppIdentity,
    text: AppIllnessCardText,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val colors = AppTheme.colors
    val compact = AppTheme.density == AppDensity.Compact
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLarge
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    val secondary = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = cardMinHeight(compact))
            .semantics {
                role = Role.Button
                if (selected) this.selected = true
            },
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
            contentColor = content,
        ),
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = cardMinHeight(compact))
                .padding(horizontal = AppTheme.spacing.cardPadding, vertical = verticalPadding(compact)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) AppTheme.spacing.x3 else AppTheme.spacing.x4),
        ) {
            AvatarMark(
                initial = identity.name.firstLetter(),
                shape = identity.shape,
                colors = identity.accent,
                tag = ILLNESS_CARD_MARK_TAG,
            )
            Column(Modifier.weight(1f)) {
                AppText(text = identity.name, style = AppTheme.typography.titleMedium, color = content)
                AppText(text = text.line, style = AppTheme.typography.bodyMedium, color = secondary)
            }
            AppText(
                text = text.value,
                style = AppTheme.typography.titleLarge,
                color = content,
                modifier = Modifier
                    .testTag(ILLNESS_CARD_VALUE_TAG)
                    .clearAndSetSemantics { this.text = AnnotatedString(text.spokenValue) },
            )
            AppIcon(
                AppIcons.Forward,
                contentDescription = null,
                modifier = Modifier.testTag(ILLNESS_CARD_FORWARD_TAG),
                tint = secondary,
            )
        }
    }
}

private fun cardMinHeight(compact: Boolean): Dp = if (compact) CompactIllnessCardMinHeight else IllnessCardMinHeight

/**
 * The space above and below the content: 12dp (8dp at Compact density), so a name and its line fit the 72dp (56dp)
 * minimum and the card only grows past it with larger text (S451).
 */
@Composable
@ReadOnlyComposable
private fun verticalPadding(compact: Boolean): Dp = if (compact) AppTheme.spacing.x2 else AppTheme.spacing.x3

/** Two illness cards, one selected with a value and one with a dash, in every preview variant. */
@Preview
@Composable
private fun AppIllnessCardPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accents = AppTheme.accents
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppIllnessCard(
                identity = AppIdentity(strings.sampleRowTitle, accents.terracotta, AppIdentityShape.Arch),
                text = AppIllnessCardText(line = strings.sampleRowLine, value = PREVIEW_VALUE),
                onClick = {},
                selected = true,
            )
            AppIllnessCard(
                identity = AppIdentity(strings.sampleRowTitleSecond, accents.seaGreen, AppIdentityShape.Pill),
                text = AppIllnessCardText(line = strings.sampleRowLine, value = PREVIEW_DASH),
                onClick = {},
            )
        }
    }
}

private const val PREVIEW_VALUE = "7"
private const val PREVIEW_DASH = "–"
