package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_banner_line
import flaremap.core.designsystem.generated.resources.preview_close
import flaremap.core.designsystem.generated.resources.preview_sheet_title
import flaremap.core.designsystem.generated.resources.sheet_drag_handle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The sheet stops this far below the window's top edge (`DESIGN_SYSTEM.md` section 6, design review 06-b6). */
private val SheetTopStop = 40.dp

/** The drag handle (`DESIGN_SYSTEM.md` section 6): 36 x 4. */
private val HandleWidth = 36.dp
private val HandleHeight = 4.dp

/** The Close button's size, which the title's first line is centred on (`AppIconButton`). */
private val CloseSize = 48.dp

/** The bars the content keeps clear of: those below and beside. */
private val BelowAndBeside = WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal

/** Square bottom corners: the sheet meets the window's bottom edge. */
private val ZeroCorner = CornerSize(0.dp)

/** The scrim's opacity (`DESIGN_SYSTEM.md` section 3.2). */
private const val LIGHT_SCRIM_ALPHA = 0.35f
private const val DARK_SCRIM_ALPHA = 0.55f

/**
 * A modal bottom sheet: Material 3's `ModalBottomSheet`, customised through its parameters (UI-17; owner, 2026-12-04).
 * `surfaceContainerLow` with `extraLargeIncreased` top corners, a 36 x 4 `outlineVariant` handle in Material's handle
 * slot, the `scrim` at 35% in light and 55% in dark, and the sheet stopping 40dp below the window's top edge
 * (`DESIGN_SYSTEM.md` sections 3, 6 and 11). The title row holds [title] and a Close button named [closeLabel] at every
 * window size and density (n4, UI-09). Close, the scrim, Back and dragging down all hide the sheet, then call
 * [onDismissRequest]; the caller then removes it. [content] sits under the title row.
 *
 * As a Material modal, the sheet is its own layer, so it draws above everything the window draws, the banner and toasts
 * included (owner, 2026-12-04). With reduced motion, Material's sheet jumps into place while its scrim fades (owner,
 * 2026-12-04; proof slice `REVIEW.md` d26).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AppBottomSheet(
    title: String,
    closeLabel: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismissRequest() }
    }
    val colors = AppTheme.colors
    val spacing = AppTheme.spacing
    val scrimAlpha = if (AppTheme.isDarkTheme) DARK_SCRIM_ALPHA else LIGHT_SCRIM_ALPHA
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.padding(top = SheetTopStop).then(modifier),
        sheetState = state,
        shape = AppTheme.shapes.extraLargeIncreased.copy(bottomStart = ZeroCorner, bottomEnd = ZeroCorner),
        containerColor = colors.surfaceContainerLow,
        contentColor = colors.onSurface,
        scrimColor = colors.scrim.copy(alpha = scrimAlpha),
        dragHandle = { SheetHandle() },
        // The top stop keeps the sheet clear of the top edge; the content keeps clear of the bars below and beside.
        contentWindowInsets = { WindowInsets.safeDrawing.only(BelowAndBeside) },
    ) {
        SheetTitleRow(title, closeLabel, close)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = spacing.x4, top = spacing.x2, end = spacing.x4, bottom = spacing.x4),
            content = content,
        )
    }
}

/**
 * The drag handle in Material's handle slot (owner, 2026-12-04, proof slice `REVIEW.md` d25): a 36 x 4 Material
 * `Surface` in `outlineVariant` with full rounding, 12dp under the sheet's top edge and 16dp above the title row, as
 * the frame draws it. Material wraps the slot in its own clickable node with the sheet's dismiss action; the handle
 * keeps the name Material's own handle gives that node ("Drag handle").
 */
@Composable
private fun SheetHandle() {
    val spacing = AppTheme.spacing
    val name = stringResource(Res.string.sheet_drag_handle)
    Surface(
        modifier = Modifier
            .padding(top = spacing.x3, bottom = spacing.x4)
            .semantics { contentDescription = name },
        shape = AppTheme.shapes.full,
        color = AppTheme.colors.outlineVariant,
    ) {
        Box(Modifier.size(width = HandleWidth, height = HandleHeight))
    }
}

/** [title] with its first line centred on Close, which sits 16dp from the end (d21, d22). */
@Composable
private fun SheetTitleRow(title: String, closeLabel: String, onClose: () -> Unit) {
    val spacing = AppTheme.spacing
    val style = AppTheme.typography.titleLarge
    val firstLine = with(LocalDensity.current) { style.lineHeight.toDp() }
    Row(
        Modifier.fillMaxWidth().padding(start = spacing.x4, end = spacing.x4),
        verticalAlignment = Alignment.Top,
    ) {
        AppText(
            text = title,
            style = style,
            modifier = Modifier
                .weight(1f)
                .padding(top = ((CloseSize - firstLine) / 2).coerceAtLeast(0.dp))
                .semantics { heading() },
        )
        Spacer(Modifier.width(spacing.x4))
        AppIconButton(AppIcons.Close, contentDescription = closeLabel, onClick = onClose)
    }
}

/** The crash record's sheet with a line of content. */
@Preview
@Composable
private fun AppBottomSheetPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppBottomSheet(
            title = stringResource(Res.string.preview_sheet_title),
            closeLabel = stringResource(Res.string.preview_close),
            onDismissRequest = {},
        ) {
            AppText(stringResource(Res.string.preview_banner_line))
        }
    }
}
