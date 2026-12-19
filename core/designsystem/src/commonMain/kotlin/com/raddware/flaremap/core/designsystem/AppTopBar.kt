package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.raddware.flaremap.core.localization.AppLanguage

/** The top bar's minimum height at Default density (`DESIGN_SYSTEM.md` section 6.1); it grows with its title. */
private val TopBarMinHeight = 64.dp

/** The top bar's minimum height at Compact density (section 6.1). */
private val CompactTopBarMinHeight = 48.dp

/** At Compact, Back's 40dp target starts 2dp after Material's 4dp, so its 36dp circle starts 8dp in. */
private val CompactBackStart = 2.dp

/** The top bar's Back button: the label screen readers read for it, and what it does. */
@Immutable
public class AppTopBarBack(public val label: String, public val onClick: () -> Unit)

/**
 * A screen's or pane's top bar (`DESIGN_SYSTEM.md` sections 4.1 and 6.1; proof slice design, c1): an optional [back]
 * button with `ic_back`, which mirrors right to left, then the optional [title] in `headlineSmall`, a heading for
 * screen readers, then the [actions]. Either may be left out: a list has a title and no Back, and a detail whose item
 * has not loaded has Back and no title (proof slice review b4, n5).
 *
 * Built on Material's `TopAppBar` (UI-17). It is at least 64dp high and grows to its title's height when the title
 * wraps at 200% font, with no space above or below it then (UI-15, A11Y-05; owner, 2026-12-05, proof slice `REVIEW.md`
 * d33). The title starts 16dp from the bar's start edge; with Back, the 48dp button starts 4dp before that edge and the
 * title 8dp after the button, as drawn; the last action ends 16dp from the end edge, and Material keeps 4dp between
 * the title and the actions. The bar draws no fill of its own, its title and icons are `onSurface`, and screen readers
 * read it as one group; a tap on it outside its buttons stays on it (d36). It keeps clear of the status bar and of
 * side system bars, through Material's insets, because the scaffold does not inset its top bar slot.
 *
 * At Compact density (section 6.1; proof slice `HANDOFF-21.md` section 3.2) the bar is at least 48dp high with the
 * title at 20 / 24; Back's 36dp circle starts 8dp in and the title 6dp after it, and the last action ends 12dp from
 * the end edge. Without Back the title starts 16dp in, Material's smallest title inset.
 *
 * [start] is the button a destination's bar shows where Back would be, such as the active person's avatar on Today; it
 * stands where Back does and so does the title after it, at both densities. A bar with [back] shows Back and leaves
 * [start] out.
 */
@Composable
public fun AppTopBar(
    title: String?,
    modifier: Modifier = Modifier,
    back: AppTopBarBack? = null,
    start: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val spacing = AppTheme.spacing
    val compact = AppTheme.density == AppDensity.Compact
    TopAppBar(
        title = {
            if (title != null) {
                AppText(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = AppTheme.typography.headlineSmall,
                )
            }
        },
        modifier = modifier,
        navigationIcon = {
            // Material starts the slot 4dp in and the title 4dp after it: this puts Back at 12 and the title at 68.
            val place = if (compact) {
                // Material's 4dp before the title gives the 6dp after the circle's end.
                Modifier.padding(start = CompactBackStart)
            } else {
                Modifier.padding(start = spacing.x2, end = spacing.x1)
            }
            if (back != null) {
                AppIconButton(
                    AppIcons.Back,
                    contentDescription = back.label,
                    onClick = back.onClick,
                    modifier = place,
                )
            } else if (start != null) {
                Box(place) { start() }
            }
        },
        actions = actions,
        expandedHeight = if (compact) CompactTopBarMinHeight else TopBarMinHeight,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            // Material draws actions in onSurfaceVariant.
            actionIconContentColor = AppTheme.colors.onSurface,
        ),
        // Material ends the actions 4dp in: 12 more ends them at 16, 8 more at 12.
        contentPadding = PaddingValues(end = if (compact) spacing.x2 else spacing.x3),
    )
}

/** What a top bar preview shows. */
internal enum class TopBarPreviewState { Title, BackAndTitle, BackOnly, AvatarAndTitle }

/** The list's bar first, then the detail's with and without its title, then Today's with its avatar. */
internal class TopBarPreviewProvider : ThemedPreviewParameterProvider<TopBarPreviewState>() {
    override fun parameters(language: AppLanguage): Set<TopBarPreviewState> = TopBarPreviewState.entries.toSet()
}

@Preview
@Composable
private fun AppTopBarPreview(
    @PreviewParameter(TopBarPreviewProvider::class) parameter: ThemedPreviewParameter<TopBarPreviewState>,
) {
    AppPreview(parameter.config) {
        val strings = currentDesignSystemStrings()
        val back = AppTopBarBack(strings.sampleBack, onClick = {})
        val title = strings.sampleTitle
        when (parameter.value) {
            TopBarPreviewState.Title -> AppTopBar(title = title)

            TopBarPreviewState.BackAndTitle -> AppTopBar(title = title, back = back)

            TopBarPreviewState.BackOnly -> AppTopBar(title = null, back = back)

            TopBarPreviewState.AvatarAndTitle -> AppTopBar(
                title = title,
                start = {
                    val identity = AppIdentity(strings.sampleValue, AppTheme.accents.blue, AppIdentityShape.Square)
                    AppAvatarButton(identity, contentDescription = strings.samplePeople, onClick = {})
                },
            )
        }
    }
}
