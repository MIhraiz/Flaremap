package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/** The dialog's width at every density (proof slice `REVIEW.md` b7; `DESIGN_SYSTEM.md` section 6.1). */
private val DialogWidth = 480.dp

/**
 * A modal dialog: Material 3's `BasicAlertDialog` holding a Material `Surface`, customised through their parameters
 * (UI-17; owner, 2026-12-04). 480dp wide at both densities (b7), `surfaceContainerLow` with `extraLargeIncreased`
 * corners and no shadow, 16dp padding (`HANDOFF.md` section 2.5). The title row holds [title] and a Close button named
 * [closeLabel] (question 17); Close, Escape, Back and a tap outside call [onDismissRequest], and the caller then
 * removes the dialog. [content] sits 8dp under the title row (d28).
 *
 * As a Material modal, the dialog is its own layer above everything the window draws, the banner included (owner,
 * 2026-12-04); the toasts are drawn above its scrim, in their place (owner, 2026-12-13, S537; 2026-12-17, S656).
 * Its scrim and its motion are the platform dialog's, which Material's dialog does not let common code set; the owner
 * accepted them (2026-12-04, d30).
 */
@Composable
public fun AppDialog(
    title: String,
    closeLabel: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppDialog(title, AppModalClose(closeLabel, onDismissRequest), modifier, content)
}

/**
 * The same dialog for a caller that cannot always be left: while [close] is not enabled its button is off, and Escape,
 * Back and a tap outside do nothing either, so the content must show why it stays.
 */
@Composable
public fun AppDialog(
    title: String,
    close: AppModalClose,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = AppTheme.spacing
    ModalDialogContainer(
        onDismissRequest = { if (close.enabled) close.onClick() },
        modifier = modifier.width(DialogWidth),
    ) {
        Column(Modifier.padding(spacing.x4)) {
            ModalTitleRow(title, close)
            Column(Modifier.fillMaxWidth().padding(top = spacing.x2), content = content)
        }
    }
}

/**
 * The container [AppDialog] and the check-in dialog scene share: Material's `BasicAlertDialog` holding a
 * `surfaceContainerLow` `Surface` with `extraLargeIncreased` corners and no shadow, at the size [modifier] gives it.
 * A tap outside and Back call [onDismissRequest]; the scrim and motion are the platform dialog's (d30). Inside an
 * [AppToastLayer] it draws the window's toasts above its scrim, where they are in the window ([ToastSurfaceCopy]).
 * It watches the presses in it and provides them as [LocalAppPointerPresses] (S1180).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModalDialogContainer(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // The dialog is a window of its own, which the window's root does not see: it watches its own presses (S1180).
    val presses = remember { AppPointerPresses() }
    CompositionLocalProvider(LocalAppPointerPresses provides presses) {
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier.appPointerPresses(presses),
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = AppTheme.shapes.extraLargeIncreased,
                color = AppTheme.colors.surfaceContainerLow,
                contentColor = AppTheme.colors.onSurface,
            ) {
                ToastLayerNested(content)
            }
            ToastSurfaceCopy()
        }
    }
}

/** The crash record's dialog with a line of content. */
@Preview
@Composable
private fun AppDialogPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        AppDialog(
            title = strings.sampleSheetTitle,
            closeLabel = strings.sampleClose,
            onDismissRequest = {},
        ) {
            AppText(strings.sampleBannerLine)
        }
    }
}
