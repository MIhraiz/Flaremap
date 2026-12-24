package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Density

/**
 * The content of an entry marked [AppModalRole.form]: a title row, a body that scrolls and a footer that does not
 * (`DESIGN_SYSTEM.md` section 10; check-in `REVIEW.md` "Sheet"). The scene draws only the container around it: the
 * sheet, the dialog or the supporting pane. Make it the entry's root, so it gets the container's size.
 *
 * The title row holds [title] as a heading and the Close button [close]. The feature decides what Close does, for
 * example asking before it drops a changed form. The scrim, a sheet drag, Escape and Back go to the entry's back: it
 * asks the form's [AppBackInterceptor] while that is enabled, and otherwise pops the form (ADR 0004). [body]
 * sits 8dp under the title row and scrolls once the container is full; [footer] stays under it, at the container's
 * bottom when the container is taller than the form (the pane). The footer is 16dp under the end of the body: 4dp of
 * that scrolls with the body, as room for the focus ring of its last control (S1280 says where that is not enough), so
 * while more of the body is below, it is cut 12dp above the footer. The sides and the bottom keep 16dp; the container
 * gives the space above the title row. The scene holds no form state, so the form keeps its own in saveable state: the
 * entry is re-hosted, as a sheet, a dialog or a pane, when the window changes size class.
 */
@Composable
public fun AppModalForm(
    title: String,
    close: AppModalClose,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    body: @Composable ColumnScope.() -> Unit,
) {
    val spacing = AppTheme.spacing
    val inPane = LocalInSupportingPane.current
    // The body clips where it scrolls, so it keeps room under its last control for the focus ring, which reaches 4dp
    // out of it. The footer's space above gives that room up, so the two are still 16dp apart.
    val ringRoom = spacing.x1
    Column(
        modifier = modifier
            // Material's sheet names its own layer; the pane is named by the form's title (A11Y-03, S105).
            .then(if (inPane) Modifier.semantics { paneTitle = title } else Modifier)
            .fillMaxWidth()
            .padding(start = spacing.x4, end = spacing.x4, bottom = spacing.x4),
        verticalArrangement = FooterAtBottom,
    ) {
        ModalTitleRow(title, close)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = spacing.x2, bottom = ringRoom),
            content = body,
        )
        Box(Modifier.fillMaxWidth().padding(top = spacing.x4 - ringRoom)) { footer() }
    }
}

/**
 * The Close button of an [AppModalForm], an [AppModalMenu] or an [AppDialog]: its spoken [label], what it does,
 * [onClick], and whether it can be used now, [enabled]. In a dialog Escape, Back and a tap outside are off with it. In
 * a form or a menu only the button is: those go to the entry's back (S1192). One value, so the parameter lists stay
 * within detekt's limit (BUILD-04), as [AppTextFieldOptions] does for the text field.
 */
@Immutable
public data class AppModalClose(val label: String, val enabled: Boolean, val onClick: () -> Unit) {
    /** A Close that can always be used, as almost every one is. */
    public constructor(label: String, onClick: () -> Unit) : this(label, enabled = true, onClick)
}

/**
 * Stacks the children from the top and puts the last one, the footer, at the bottom. When the form is only as tall as
 * its content, that is the same as stacking them all.
 */
private object FooterAtBottom : Arrangement.Vertical {
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        var y = 0
        sizes.forEachIndexed { index, size ->
            outPositions[index] = y
            y += size
        }
        if (sizes.isNotEmpty()) outPositions[sizes.lastIndex] = totalSize - sizes.last()
    }
}

/** A form with a paragraph and a Save button. */
@Preview
@Composable
private fun AppModalFormPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        AppModalForm(
            title = strings.sampleSheetTitle,
            close = AppModalClose(strings.sampleClose, onClick = {}),
            footer = { AppButton(strings.sampleAction, onClick = {}) },
        ) {
            AppText(strings.sampleCardText)
        }
    }
}
