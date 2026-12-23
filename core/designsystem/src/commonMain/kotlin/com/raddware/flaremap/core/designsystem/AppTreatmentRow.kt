package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** A treatment row's minimum height at Default and at Compact density (treatments review: "a 72dp-minimum row"). */
internal val TreatmentRowMinHeight = 72.dp
internal val CompactTreatmentRowMinHeight = 56.dp

/** The disc behind the kind's icon, at Default and at Compact density. */
private val KindDiscSize = 40.dp
private val CompactKindDiscSize = 28.dp

internal const val TREATMENT_DISC_TAG = "AppTreatmentRow.disc"
internal const val TREATMENT_DOT_TAG = "AppTreatmentRow.dot"
internal const val TREATMENT_MARK_TAG = "AppTreatmentRow.mark"
internal const val TREATMENT_FORWARD_TAG = "AppTreatmentRow.forward"

/**
 * What a treatment row says, worded by its caller: the [name]; the schedule [line] ("Cream · 8:00 AM, 8:00 PM"); the
 * [status] ("Active", "Stopped"); [noLinks], the line for a treatment linked to no illness, or `null` where the list
 * does not name illnesses (an illness's own tab); and [spokenLine], the schedule line as a screen reader says it when
 * the drawn form does not read well.
 */
@Immutable
public data class AppTreatmentRowText(
    val name: String,
    val line: String,
    val status: String,
    val noLinks: String? = null,
    val spokenLine: String = line,
)

/**
 * A treatment as a row draws it: its kind's icon, its [text], whether it is [stopped], and the illnesses it is linked
 * to ([links], each with its own accent and identity shape).
 */
@Immutable
public data class AppTreatmentRowContent(
    val kindIcon: AppIconSource,
    val text: AppTreatmentRowText,
    val stopped: Boolean = false,
    val links: List<AppIdentity> = emptyList(),
)

/**
 * One treatment in a list (treatments design, `HANDOFF.md` section 2; follow-ups design, F8): a `surfaceContainer` row
 * with `extraLarge` corners, at least 72dp high (56dp at Compact density) and growing with its text (UI-15). It holds
 * the kind's icon in a 40dp (28dp) `surface` disc (in the open row, `onPrimaryContainer` at 12%); the name in
 * `titleMedium`; the schedule line in `bodyMedium`
 * `onSurfaceVariant`; a dot with the status beside it, `primary` while active and `onSurfaceVariant` once stopped, so
 * the word and not the colour says which (A11Y-04); the linked illnesses, each its identity shape in its accent with
 * its name, wrapping onto more lines, or the "not linked" line; and `ic_forward`, which mirrors right to left (UI-05).
 *
 * The whole row is one button, read as the name, the line, the status, then the illnesses (A11Y-03); the icon, the dot
 * and the marks only decorate. [selected] marks the treatment whose editor is open beside the list, as the illness
 * card does: the row turns `primaryContainer` with its content in `onPrimaryContainer` and is read as "selected". It
 * is Material's `ListItem` (UI-17); keyboard focus draws the focus ring.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppTreatmentRow(
    content: AppTreatmentRowContent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val colors = AppTheme.colors
    val spacing = AppTheme.spacing
    val compact = AppTheme.density == AppDensity.Compact
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLarge
    val main = if (selected) colors.onPrimaryContainer else colors.onSurface
    val secondary = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    // Material puts 12dp beside the disc and the forward icon; 4 more makes the 16 drawn at Default density.
    val besideGap = if (compact) 0.dp else spacing.x1
    ListItem(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = if (compact) CompactTreatmentRowMinHeight else TreatmentRowMinHeight)
            .semantics {
                role = Role.Button
                if (selected) this.selected = true
            },
        leadingContent = {
            Box(Modifier.padding(end = besideGap)) { KindDisc(content.kindIcon, selected) }
        },
        trailingContent = {
            AppIcon(
                AppIcons.Forward,
                contentDescription = null,
                modifier = Modifier.padding(start = besideGap).testTag(TREATMENT_FORWARD_TAG),
                tint = secondary,
            )
        },
        supportingContent = { RowDetails(content, secondary, selected) },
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
            containerColor = if (selected) colors.primaryContainer else colors.surfaceContainer,
            contentColor = main,
            leadingContentColor = secondary,
            trailingContentColor = secondary,
            supportingContentColor = secondary,
        ),
        contentPadding = PaddingValues(
            horizontal = spacing.cardPadding,
            vertical = if (compact) spacing.x2 else spacing.x3,
        ),
        interactionSource = interaction,
    ) {
        AppText(text = content.text.name, style = AppTheme.typography.titleMedium, color = main)
    }
}

/** The kind's icon in its disc; decoration, as the schedule line names the kind. */
@Composable
private fun KindDisc(icon: AppIconSource, selected: Boolean) {
    val colors = AppTheme.colors
    val compact = AppTheme.density == AppDensity.Compact
    // In the open row, as the settings row's disc in a selected row.
    val tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    val fill = if (selected) colors.onPrimaryContainer.copy(alpha = SELECTED_MARK_ALPHA) else colors.surface
    Box(
        Modifier
            .testTag(TREATMENT_DISC_TAG)
            .size(if (compact) CompactKindDiscSize else KindDiscSize)
            .background(fill, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(icon, contentDescription = null, tint = tint)
    }
}

/** Under the name: the schedule line, the status and the illnesses. */
@Composable
private fun RowDetails(content: AppTreatmentRowContent, color: Color, selected: Boolean) {
    val text = content.text
    Column {
        AppText(
            text = text.line,
            style = AppTheme.typography.bodyMedium,
            color = color,
            modifier = Modifier.clearAndSetSemantics { this.text = AnnotatedString(text.spokenLine) },
        )
        Status(text.status, stopped = content.stopped, color = color, selected = selected)
        if (content.links.isNotEmpty()) {
            Links(content.links, color)
        } else {
            text.noLinks?.let { AppText(text = it, style = AppTheme.typography.bodySmall, color = color) }
        }
    }
}

@Composable
private fun Status(status: String, stopped: Boolean, color: Color, selected: Boolean) {
    val colors = AppTheme.colors
    val dot = when {
        selected -> colors.onPrimaryContainer
        stopped -> colors.onSurfaceVariant
        else -> colors.primary
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1Half),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.testTag(TREATMENT_DOT_TAG).size(StatusDotSize).background(dot, CircleShape))
        AppText(text = status, style = AppTheme.typography.bodySmall, color = color)
    }
}

/** Each linked illness as its mark and name; the marks only decorate. */
@Composable
private fun Links(links: List<AppIdentity>, color: Color) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
        links.forEach { illness ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IdentityMark(illness.accent.color, illness.shape, Modifier.testTag(TREATMENT_MARK_TAG))
                AppText(text = illness.name, style = AppTheme.typography.bodySmall, color = color)
            }
        }
    }
}

/** An active treatment with two illnesses, an open as-needed one, and a stopped one with none, in every variant. */
@Preview
@Composable
private fun AppTreatmentRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accents = AppTheme.accents
        val links = listOf(
            AppIdentity(strings.sampleRowTitle, accents.terracotta, AppIdentityShape.Arch),
            AppIdentity(strings.sampleRowTitleSecond, accents.seaGreen, AppIdentityShape.Pill),
        )
        val active = AppTreatmentRowText(
            name = strings.sampleTreatmentName,
            line = strings.sampleTreatmentLine,
            status = strings.sampleActive,
        )
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            AppTreatmentRow(AppTreatmentRowContent(AppIcons.Cream, active, links = links), onClick = {})
            AppTreatmentRow(
                AppTreatmentRowContent(
                    AppIcons.Medication,
                    active.copy(line = strings.sampleAsNeededLine, spokenLine = strings.sampleAsNeededLine),
                    links = links.take(1),
                ),
                onClick = {},
                selected = true,
            )
            AppTreatmentRow(
                AppTreatmentRowContent(
                    AppIcons.Supplement,
                    active.copy(status = strings.sampleStopped, noLinks = strings.sampleNotLinked),
                    stopped = true,
                ),
                onClick = {},
            )
        }
    }
}
