package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** The sheet stops this far below the window's top edge (`DESIGN_SYSTEM.md` section 6, design review 06-b6). */
private val SheetTopStop = 40.dp

/** The drag handle (`DESIGN_SYSTEM.md` section 6): 36 x 4. */
private val HandleWidth = 36.dp
private val HandleHeight = 4.dp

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
 * As a Material modal, the sheet is its own layer, so it draws above everything the window draws, the banner included
 * (owner, 2026-12-04); the toasts are drawn above its scrim, in their place (owner, 2026-12-13, S537; 2026-12-17,
 * S656). With reduced motion, Material's sheet jumps into place while its scrim fades (owner,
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
    val state = rememberModalSheetState()
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismissRequest() }
    }
    val spacing = AppTheme.spacing
    ModalSheetContainer(onDismissRequest = onDismissRequest, sheetState = state, modifier = modifier) {
        ModalTitleRow(title, AppModalClose(closeLabel, close), Modifier.padding(start = spacing.x4, end = spacing.x4))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = spacing.x4, top = spacing.x2, end = spacing.x4, bottom = spacing.x4),
            content = content,
        )
    }
}

/** The sheet's state: hidden or fully open, with no half-open stop; [confirmValueChange] can refuse a move. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberModalSheetState(confirmValueChange: (SheetValue) -> Boolean = { true }): SheetState =
    rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        confirmValueChange = confirmValueChange,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

/**
 * The container [AppBottomSheet] and the check-in sheet scene share: Material's `ModalBottomSheet` with the colours,
 * corners, handle, scrim, top stop and insets described on [AppBottomSheet]. The scrim, Back and dragging down hide
 * the sheet, then call [onDismissRequest]. [content] draws everything below the handle. Inside an [AppToastLayer] it
 * draws the window's toasts above its scrim, where they are in the window, even over its buttons (S657). It watches
 * the presses on the sheet, its handle and its content, and provides them as [LocalAppPointerPresses] (S1180).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModalSheetContainer(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val scrimAlpha = if (AppTheme.isDarkTheme) DARK_SCRIM_ALPHA else LIGHT_SCRIM_ALPHA
    // The sheet is a window of its own on some platforms, which the window's root does not see: it watches its own
    // presses (S1180).
    val presses = remember { AppPointerPresses() }
    CompositionLocalProvider(LocalAppPointerPresses provides presses) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = Modifier.padding(top = SheetTopStop).then(modifier),
            sheetState = sheetState,
            shape = AppTheme.shapes.extraLargeIncreased.copy(bottomStart = ZeroCorner, bottomEnd = ZeroCorner),
            containerColor = colors.surfaceContainerLow,
            contentColor = colors.onSurface,
            scrimColor = colors.scrim.copy(alpha = scrimAlpha),
            // The handle is clickable outside the content: a box the size of its slot watches it too.
            dragHandle = { Box(Modifier.appPointerPresses(presses)) { SheetHandle() } },
            // The top stop keeps the sheet clear of the top edge; the content keeps clear of the bars below and beside.
            contentWindowInsets = { WindowInsets.safeDrawing.only(BelowAndBeside) },
        ) {
            // On the content: Material moves the sheet with an offset after the modifier it is given, so a watch
            // there is hit-tested where the sheet rests, not where it is drawn.
            Column(Modifier.fillMaxWidth().appPointerPresses(presses)) { ToastLayerNested { content() } }
            ToastSurfaceCopy()
        }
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
    val name = currentDesignSystemStrings().dragHandle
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

/** The crash record's sheet with a line of content. */
@Preview
@Composable
private fun AppBottomSheetPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        AppBottomSheet(
            title = strings.sampleSheetTitle,
            closeLabel = strings.sampleClose,
            onDismissRequest = {},
        ) {
            AppText(strings.sampleBannerLine)
        }
    }
}
