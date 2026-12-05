package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_row_line
import flaremap.core.designsystem.generated.resources.preview_row_title
import flaremap.core.designsystem.generated.resources.preview_row_title_second
import org.jetbrains.compose.resources.stringResource

/** A list row's minimum height at Default density, one line or two (`DESIGN_SYSTEM.md` sections 6 and 6.1). */
private val ListRowMinHeight = 64.dp

/** A list row's minimum height at Compact density with one line, and with two (section 6.1). */
private val CompactOneLineMinHeight = 44.dp
private val CompactTwoLineMinHeight = 52.dp

/** The leading letter circle at Default density (proof slice design, a4). Like an avatar, it does not scale (UI-15). */
private val LetterCircleSize = 40.dp

/** The letter circle at Compact density (`HANDOFF-21.md` section 3.1). */
private val CompactLetterCircleSize = 32.dp

/**
 * The letter circle's fill inside a selected row: `onPrimaryContainer` at this opacity over the `primaryContainer`
 * pill, as the frames draw it in both themes (owner, 2026-12-03; review d11; `DESIGN_SYSTEM.md` section 11).
 */
internal const val SELECTED_CIRCLE_ALPHA = 0.12f

internal const val LETTER_CIRCLE_TAG = "AppListRow.letter"
internal const val FORWARD_TAG = "AppListRow.forward"

/**
 * A row that opens something (`DESIGN_SYSTEM.md` sections 6 and 11; proof slice design, c3): [title] in `titleMedium`
 * with an optional [line] under it in `bodyMedium` `onSurfaceVariant`, then `ic_forward` at the end, which mirrors
 * right to left (UI-05). The whole row is one button that screen readers read as the title, then the line (A11Y-03).
 *
 * [selected] marks the item open beside the list: a `primaryContainer` pill behind the whole row with its content in
 * `onPrimaryContainer`, read as "selected", so the selection is not colour alone (A11Y-04). An unselected row has no
 * selected state at all, so a list on one pane reads no "not selected". The pill, the state layers and the focus ring
 * share the `extraLargeIncreased` corner (32dp), which is a full pill at the 64dp minimum and a rounded rectangle when
 * the row grows (proof slice review d2). The row is at least 64dp high and grows with its text at 200% (UI-15).
 * Rows sit 4dp apart; the list spaces them.
 *
 * It is Material's `ListItem` (UI-17), so the pill fades in and out with Material's colour motion, reduced motion
 * included (owner, 2026-12-05; review d34).
 */
@Composable
public fun AppListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    line: String? = null,
    selected: Boolean = false,
) {
    ListRow(ListRowText(title, line), selected, onClick, modifier, leading = null)
}

/**
 * [AppListRow] led by a letter circle (proof slice design, c4): the title's first letter in `titleMedium`
 * `onSurfaceVariant` on a 40dp `surfaceContainerHigh` circle, or in `onPrimaryContainer` on a light tint of it when
 * [selected]. The letter only decorates, because the title says it, so screen readers skip it. A separate function,
 * not a parameter, because a sixth parameter would fail detekt's `LongParameterList` (BUILD-04).
 */
@Composable
public fun LetterAppListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    line: String? = null,
    selected: Boolean = false,
) {
    ListRow(ListRowText(title, line), selected, onClick, modifier) {
        LetterCircle(letter = title.firstLetter(), selected = selected)
    }
}

/** What a row says. */
private class ListRowText(val title: String, val line: String?)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ListRow(
    text: ListRowText,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)?,
) {
    val colors = AppTheme.colors
    val sizes = rowSizes(hasLine = text.line != null)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLargeIncreased
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    val secondary = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    // Material's list item has no selected state without radio semantics, so the pill is its container colour.
    ListItem(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = sizes.minHeight)
            .semantics {
                role = Role.Button
                if (selected) this.selected = true
            },
        leadingContent = leading?.let { circle ->
            { Box(Modifier.padding(end = sizes.besideGap)) { circle() } }
        },
        trailingContent = {
            Box(Modifier.padding(start = sizes.besideGap)) {
                AppIcon(AppIcons.Forward, contentDescription = null, Modifier.testTag(FORWARD_TAG), tint = secondary)
            }
        },
        supportingContent = text.line?.let { line ->
            { AppText(text = line, style = AppTheme.typography.bodyMedium, color = secondary) }
        },
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(
            shape = shape,
            selectedShape = shape,
            pressedShape = shape,
            focusedShape = shape,
            hoveredShape = shape,
            draggedShape = shape,
        ),
        colors = ListItemDefaults.colors(
            containerColor = if (selected) colors.primaryContainer else Color.Transparent,
            contentColor = content,
            leadingContentColor = content,
            trailingContentColor = secondary,
            supportingContentColor = secondary,
        ),
        contentPadding = sizes.padding,
        interactionSource = interaction,
    ) {
        AppText(text = text.title, style = AppTheme.typography.titleMedium, color = content)
    }
}

/** A row's density-dependent sizes (`DESIGN_SYSTEM.md` section 6.1). */
private class RowSizes(val minHeight: Dp, val besideGap: Dp, val padding: PaddingValues)

@Composable
private fun rowSizes(hasLine: Boolean): RowSizes {
    val spacing = AppTheme.spacing
    if (AppTheme.density != AppDensity.Compact) {
        // Material puts 12dp beside the circle and the forward icon; 4 more makes the 16 drawn.
        return RowSizes(ListRowMinHeight, spacing.x1, PaddingValues(horizontal = spacing.x4, vertical = spacing.x2))
    }
    // Material's 12dp is the Compact gap. The 6dp above and below only shows once text outgrows the minimum.
    return RowSizes(
        minHeight = if (hasLine) CompactTwoLineMinHeight else CompactOneLineMinHeight,
        besideGap = 0.dp,
        padding = PaddingValues(horizontal = spacing.x3, vertical = spacing.x1Half),
    )
}

/** The leading letter circle (c4), on Material's `Surface` (UI-17). Decoration only: the title already says it. */
@Composable
private fun LetterCircle(letter: String, selected: Boolean) {
    val colors = AppTheme.colors
    val fill = if (selected) {
        colors.onPrimaryContainer.copy(alpha = SELECTED_CIRCLE_ALPHA)
    } else {
        colors.surfaceContainerHigh
    }
    Surface(
        modifier = Modifier
            .testTag(LETTER_CIRCLE_TAG)
            .size(if (AppTheme.density == AppDensity.Compact) CompactLetterCircleSize else LetterCircleSize)
            .clearAndSetSemantics {},
        shape = AppTheme.shapes.full,
        color = fill,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AppText(text = letter, style = AppTheme.typography.titleMedium.copy(textAlign = TextAlign.Center))
        }
    }
}

/** The first character of the title as a capital, whole even outside the Basic Multilingual Plane; empty if none. */
internal fun String.firstLetter(): String {
    val text = trimStart()
    if (text.isEmpty()) return ""
    val end = if (text[0].isHighSurrogate() && text.length > 1) 2 else 1
    return text.substring(0, end).uppercase()
}

/** What a list row preview shows. */
internal enum class ListRowPreviewState { LetterRows, PlainRows }

/** The proof list's rows first (selected, unselected, one line), then the rows without a letter. */
internal class ListRowPreviewProvider : ThemedPreviewParameterProvider<ListRowPreviewState>() {
    override val parameters: Set<ListRowPreviewState> = ListRowPreviewState.entries.toSet()
}

@Preview
@Composable
private fun AppListRowPreview(
    @PreviewParameter(ListRowPreviewProvider::class) parameter: ThemedPreviewParameter<ListRowPreviewState>,
) {
    AppPreview(parameter.config) {
        val title = stringResource(Res.string.preview_row_title)
        val second = stringResource(Res.string.preview_row_title_second)
        val line = stringResource(Res.string.preview_row_line)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1)) {
            when (parameter.value) {
                ListRowPreviewState.LetterRows -> {
                    LetterAppListRow(title, onClick = {}, line = line, selected = true)
                    LetterAppListRow(second, onClick = {}, line = line)
                    LetterAppListRow(second, onClick = {})
                }

                ListRowPreviewState.PlainRows -> {
                    AppListRow(title, onClick = {}, line = line, selected = true)
                    AppListRow(second, onClick = {})
                }
            }
        }
    }
}
