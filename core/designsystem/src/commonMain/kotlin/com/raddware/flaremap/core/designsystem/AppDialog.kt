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
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_banner_line
import flaremap.core.designsystem.generated.resources.preview_close
import flaremap.core.designsystem.generated.resources.preview_sheet_title
import org.jetbrains.compose.resources.stringResource

/** The dialog's width at every density (proof slice `REVIEW.md` b7; `DESIGN_SYSTEM.md` section 6.1). */
private val DialogWidth = 480.dp

/**
 * A modal dialog: Material 3's `BasicAlertDialog` holding a Material `Surface`, customised through their parameters
 * (UI-17; owner, 2026-12-04). 480dp wide at both densities (b7), `surfaceContainerLow` with `extraLargeIncreased`
 * corners and no shadow, 16dp padding (`HANDOFF.md` section 2.5). The title row holds [title] and a Close button named
 * [closeLabel] (question 17); Close, Escape, Back and a tap outside call [onDismissRequest], and the caller then
 * removes the dialog. [content] sits 8dp under the title row (d28).
 *
 * As a Material modal, the dialog is its own layer above everything the window draws, the banner and toasts
 * included (owner, 2026-12-04). Its scrim and its motion are the platform dialog's, which Material's dialog does not
 * let common code set; the owner accepted them (2026-12-04, d30).
 */
@Composable
public fun AppDialog(
    title: String,
    closeLabel: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = AppTheme.spacing
    ModalDialogContainer(onDismissRequest = onDismissRequest, modifier = modifier.width(DialogWidth)) {
        Column(Modifier.padding(spacing.x4)) {
            ModalTitleRow(title, closeLabel, onDismissRequest)
            Column(Modifier.fillMaxWidth().padding(top = spacing.x2), content = content)
        }
    }
}

/**
 * The container [AppDialog] and the check-in dialog scene share: Material's `BasicAlertDialog` holding a
 * `surfaceContainerLow` `Surface` with `extraLargeIncreased` corners and no shadow, at the size [modifier] gives it.
 * A tap outside and Back call [onDismissRequest]; the scrim and motion are the platform dialog's (d30).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModalDialogContainer(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = AppTheme.shapes.extraLargeIncreased,
            color = AppTheme.colors.surfaceContainerLow,
            contentColor = AppTheme.colors.onSurface,
            content = content,
        )
    }
}

/** The crash record's dialog with a line of content. */
@Preview
@Composable
private fun AppDialogPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppDialog(
            title = stringResource(Res.string.preview_sheet_title),
            closeLabel = stringResource(Res.string.preview_close),
            onDismissRequest = {},
        ) {
            AppText(stringResource(Res.string.preview_banner_line))
        }
    }
}
