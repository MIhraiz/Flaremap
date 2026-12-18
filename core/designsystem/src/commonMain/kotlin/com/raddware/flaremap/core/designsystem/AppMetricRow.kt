package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.raddware.flaremap.core.localization.AppLanguage

/** Test tag on a metric row's reorder handle. */
internal const val METRIC_ROW_HANDLE_TAG = "AppMetricRow.handle"

/** Test tag on a metric row's Required switch. */
internal const val METRIC_ROW_SWITCH_TAG = "AppMetricRow.switch"

/**
 * What a metric row says (illness-profiles design, `HANDOFF.md` section 2, "Metric row"): the [title] in
 * `titleMedium`, the [typeIcon] and the [line] ("Scale 0 to 10 · lower is better") under it in `bodyMedium`, and the
 * spoken name of its Required switch ([requiredLabel], "Itch required in check-in"). [required] is the switch's
 * position.
 */
public class AppMetricRowContent(
    public val title: String,
    public val line: String,
    public val typeIcon: AppIconSource,
    public val requiredLabel: String,
    public val required: Boolean,
)

/**
 * How a metric row moves and what it does. The handle is named [handleLabel] ("Reorder Itch"); [onMoveUp] and
 * [onMoveDown] are `null` where the row cannot move that way (the first and the last row); their spoken actions are
 * the design system's "Move up" and "Move down". [onClick] is a tap on the row; [onRequiredChange] the switch.
 */
public class AppMetricRowActions(
    public val handleLabel: String,
    public val onMoveUp: (() -> Unit)?,
    public val onMoveDown: (() -> Unit)?,
    public val onClick: () -> Unit,
    public val onRequiredChange: (Boolean) -> Unit,
)

/**
 * A metric row of the illness editor (illness-profiles design, `HANDOFF.md` sections 2 and 8; review 04-a5): the
 * reorder handle (`ic_drag_handle`) in a 48dp target (40dp at Compact density), the title and the type line, and the
 * Required switch at the end. A tap on the row is [AppMetricRowActions.onClick]. It is Material's `ListItem`
 * (UI-17), at least 64dp high (52dp at Compact) and growing with its text (UI-15).
 *
 * The handle moves the row three ways (04-a5, A11Y-03): dragged (each half row passed is one move, so the list
 * changes under the finger), with the Up and Down arrow keys while the handle has keyboard focus, and through the
 * spoken actions "Move up" and "Move down". Material has no reorderable list; the row draws the drag itself through
 * the list item's dragged state, which steps the row one surface tier up (`surfaceContainerHigh`) with no shadow, and
 * it follows the finger, which is direct manipulation, so reduced motion keeps it. The rows are drawn in
 * [AppMetricRows], so a row moves past one of another height at that row's half, and the caller keys each row by its
 * metric (`key(id)`), so the row and its drag survive the move.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppMetricRowsScope.AppMetricRow(
    content: AppMetricRowContent,
    actions: AppMetricRowActions,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    val sizes = rowSizes(hasLine = true)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.extraLargeIncreased
    val drag = remember(places) { RowDrag(places) }
    DisposableEffect(drag) { onDispose { drag.leave() } }
    ListItem(
        onClick = actions.onClick,
        modifier = modifier
            .fillMaxWidth()
            // Outside the drag's translation, so it reads where the list placed the row.
            .onPlaced { drag.placed(it.positionInParent().y, it.size.height) }
            .zIndex(if (drag.isDragging) 1f else 0f)
            .graphicsLayer { translationY = drag.offset }
            .focusRing(visible = focused, shape = shape, color = colors.onSurface)
            .heightIn(min = sizes.minHeight),
        enabled = enabled,
        leadingContent = { ReorderHandle(actions, drag, interaction, enabled) },
        trailingContent = {
            Switch(
                checked = content.required,
                onCheckedChange = actions.onRequiredChange,
                modifier = Modifier
                    .testTag(METRIC_ROW_SWITCH_TAG)
                    .semantics { contentDescription = content.requiredLabel },
                enabled = enabled,
            )
        },
        supportingContent = { TypeLine(content) },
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
            containerColor = Color.Transparent,
            contentColor = colors.onSurface,
            leadingContentColor = colors.onSurfaceVariant,
            supportingContentColor = colors.onSurfaceVariant,
            draggedContainerColor = colors.surfaceContainerHigh,
        ),
        elevation = ListItemDefaults.elevation(draggedElevation = 0.dp),
        contentPadding = sizes.padding,
        interactionSource = interaction,
    ) {
        AppText(text = content.title, style = AppTheme.typography.titleMedium)
    }
}

/** The type icon, which only decorates, and the type line. */
@Composable
private fun TypeLine(content: AppMetricRowContent) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(content.typeIcon, contentDescription = null, size = AppIconSize.Small)
        AppText(text = content.line, style = AppTheme.typography.bodyMedium)
    }
}

/**
 * Where the dragged row is: its offset from its place, its height and its place in the list, in pixels. From
 * [places], the rows of its [AppMetricRows], it knows the heights of the rows next to it.
 */
private class RowDrag(private val places: RowPlaces) {
    var offset by mutableFloatStateOf(0f)
    var isDragging by mutableStateOf(false)

    private var rowHeight = 0

    /** This row's place among the [places]. */
    private val slot = RowSlot()

    /** Where the list last placed the row. */
    private var top: Float? = null

    /** Whether a move was asked for and the list has not yet placed the row in its new place. */
    private var moving = false

    /**
     * Adds [delta] to the offset; once it passes half the row next to it, under or above, it asks to move one place.
     * No other move is asked for until the list has placed the row again, so a move is never asked for from the place
     * the row has left.
     */
    fun dragBy(delta: Float, onMoveUp: (() -> Unit)?, onMoveDown: (() -> Unit)?) {
        offset += delta
        val at = top
        if (rowHeight == 0 || at == null || moving) return
        val below = places.heightBelow(at) ?: rowHeight
        val above = places.heightAbove(at) ?: rowHeight
        val move = when {
            offset > below / 2f -> onMoveDown
            offset < -above / 2f -> onMoveUp
            else -> null
        } ?: return
        moving = true
        move()
    }

    /**
     * The list placed the row at [y], [height] high. After a move, the offset loses the distance the row moved, which
     * is the height of the row it passed, so the row stays under the finger, and it may move again.
     */
    fun placed(y: Float, height: Int) {
        val before = top
        top = y
        rowHeight = height
        places.place(slot, y, height)
        if (moving && before != null && y != before) {
            offset -= y - before
            moving = false
        }
    }

    /** The row left the list. */
    fun leave() {
        places.remove(slot)
    }

    fun end() {
        isDragging = false
        offset = 0f
        moving = false
    }
}

/**
 * The handle: focusable, so the arrow keys move the row; draggable; and one control named by the handle label with
 * the two move actions, only those that apply (A11Y-03). Disabled, it is neither.
 */
@Composable
private fun ReorderHandle(
    actions: AppMetricRowActions,
    drag: RowDrag,
    rowInteraction: MutableInteractionSource,
    enabled: Boolean,
) {
    val current by rememberUpdatedState(actions)
    val strings = currentDesignSystemStrings()
    val handleInteraction = remember { MutableInteractionSource() }
    val focused by handleInteraction.collectIsFocusedAsState()
    val start = remember { mutableStateOf<DragInteraction.Start?>(null) }
    Box(
        modifier = Modifier
            .testTag(METRIC_ROW_HANDLE_TAG)
            .size(AppTheme.spacing.minTouchTarget)
            .focusRing(visible = focused, shape = AppTheme.shapes.full, color = AppTheme.colors.onSurface)
            .onPreviewKeyEvent { event ->
                val move = when {
                    !enabled || event.type != KeyEventType.KeyDown -> null
                    event.key == Key.DirectionUp -> current.onMoveUp
                    event.key == Key.DirectionDown -> current.onMoveDown
                    else -> null
                }
                move?.invoke()
                move != null
            }
            .focusable(enabled = enabled, interactionSource = handleInteraction)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = {
                        drag.isDragging = true
                        val interaction = DragInteraction.Start()
                        start.value = interaction
                        rowInteraction.tryEmit(interaction)
                    },
                    onDragEnd = { endDrag(drag, start, rowInteraction) },
                    onDragCancel = { endDrag(drag, start, rowInteraction) },
                    onVerticalDrag = { change, delta ->
                        change.consume()
                        drag.dragBy(delta, current.onMoveUp, current.onMoveDown)
                    },
                )
            }
            // Its own node, not merged into the row, so it keeps its name, its focus and its actions.
            .semantics(mergeDescendants = true) {
                contentDescription = current.handleLabel
                if (enabled) {
                    customActions = listOfNotNull(
                        current.onMoveUp?.let { up -> moveAction(strings.moveUp, up) },
                        current.onMoveDown?.let { down -> moveAction(strings.moveDown, down) },
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(AppIcons.DragHandle, contentDescription = null)
    }
}

/** A spoken move: it moves the row and reports it done. */
private fun moveAction(label: String, move: () -> Unit) = CustomAccessibilityAction(label) { move().let { true } }

/** Ends the list item's dragged state and puts the row back in its place. */
private fun endDrag(
    drag: RowDrag,
    start: MutableState<DragInteraction.Start?>,
    rowInteraction: MutableInteractionSource,
) {
    start.value?.let { rowInteraction.tryEmit(DragInteraction.Stop(it)) }
    start.value = null
    drag.end()
}

/** What the metric row preview shows. */
internal enum class MetricRowPreviewState { Rows, Disabled }

internal class MetricRowPreviewProvider : ThemedPreviewParameterProvider<MetricRowPreviewState>() {
    override fun parameters(language: AppLanguage): Set<MetricRowPreviewState> = MetricRowPreviewState.entries.toSet()
}

@Preview
@Composable
private fun AppMetricRowPreview(
    @PreviewParameter(MetricRowPreviewProvider::class) parameter: ThemedPreviewParameter<MetricRowPreviewState>,
) {
    AppPreview(parameter.config) {
        val strings = currentDesignSystemStrings()
        val enabled = parameter.value == MetricRowPreviewState.Rows
        val actions = AppMetricRowActions(
            handleLabel = strings.sampleRowTitle,
            onMoveUp = null,
            onMoveDown = {},
            onClick = {},
            onRequiredChange = {},
        )
        val line = strings.sampleRowLine
        AppMetricRows {
            AppMetricRow(
                AppMetricRowContent(strings.sampleRowTitle, line, AppIcons.Scale, strings.sampleSwitch, true),
                actions,
                enabled = enabled,
            )
            AppMetricRow(
                AppMetricRowContent(strings.sampleRowTitleSecond, line, AppIcons.YesNo, strings.sampleSwitch, false),
                actions,
                enabled = enabled,
            )
        }
    }
}
