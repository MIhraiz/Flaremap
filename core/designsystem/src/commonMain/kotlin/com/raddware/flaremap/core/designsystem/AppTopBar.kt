package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_back
import flaremap.core.designsystem.generated.resources.preview_title
import org.jetbrains.compose.resources.stringResource

/** The top bar's minimum height at Default density (`DESIGN_SYSTEM.md` section 6.1); it grows with its title. */
private val TopBarMinHeight = 64.dp

/** The top bar's Back button: the label screen readers read for it, and what it does. */
@Immutable
public class AppTopBarBack(public val label: String, public val onClick: () -> Unit)

/**
 * A screen's or pane's top bar (`DESIGN_SYSTEM.md` sections 4.1 and 6.1; proof slice design, c1): an optional [back]
 * button with `ic_back`, which mirrors right to left, then the optional [title] in `headlineSmall`, a heading for
 * screen readers, then the [actions]. Either may be left out: a list has a title and no Back, and a detail whose item
 * has not loaded has Back and no title (proof slice review b4, n5).
 *
 * It is at least 64dp high and grows when the title wraps at 200% font (UI-15, A11Y-05). The title starts 16dp from
 * the bar's start edge; with Back, the 48dp button starts 4dp before that edge and the title 8dp after the button, as
 * drawn. It keeps clear of the status bar and of side system bars, as Material's top bar does, because the scaffold
 * does not inset its top bar slot.
 */
@Composable
public fun AppTopBar(
    title: String?,
    modifier: Modifier = Modifier,
    back: AppTopBarBack? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val spacing = AppTheme.spacing
    CompositionLocalProvider(LocalContentColor provides AppTheme.colors.onSurface) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                .heightIn(min = TopBarMinHeight)
                .padding(
                    start = if (back == null) spacing.x4 else spacing.x4 - spacing.x1,
                    end = spacing.x4,
                    top = spacing.x2,
                    bottom = spacing.x2,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (back != null) {
                AppIconButton(AppIcons.Back, contentDescription = back.label, onClick = back.onClick)
                Spacer(Modifier.width(spacing.x2))
            }
            Box(Modifier.weight(1f)) {
                if (title != null) {
                    AppText(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        style = AppTheme.typography.headlineSmall,
                    )
                }
            }
            actions()
        }
    }
}

/** What a top bar preview shows. */
internal enum class TopBarPreviewState { Title, BackAndTitle, BackOnly }

/** The list's bar first, then the detail's with and without its title. */
internal class TopBarPreviewProvider : ThemedPreviewParameterProvider<TopBarPreviewState>() {
    override val parameters: Set<TopBarPreviewState> = TopBarPreviewState.entries.toSet()
}

@Preview
@Composable
private fun AppTopBarPreview(
    @PreviewParameter(TopBarPreviewProvider::class) parameter: ThemedPreviewParameter<TopBarPreviewState>,
) {
    AppPreview(parameter.config) {
        val back = AppTopBarBack(stringResource(Res.string.preview_back), onClick = {})
        val title = stringResource(Res.string.preview_title)
        when (parameter.value) {
            TopBarPreviewState.Title -> AppTopBar(title = title)
            TopBarPreviewState.BackAndTitle -> AppTopBar(title = title, back = back)
            TopBarPreviewState.BackOnly -> AppTopBar(title = null, back = back)
        }
    }
}
