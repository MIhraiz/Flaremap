package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_back
import org.jetbrains.compose.resources.stringResource

/**
 * The icon button at Default density (`DESIGN_SYSTEM.md` section 6): 48dp, which is also its touch target (A11Y-01).
 * It holds an icon, which does not scale with text, so the size is fixed (UI-15).
 */
private val IconButtonSize = 48.dp

/** Material's disabled content opacity, as the tonal button uses (`DESIGN_SYSTEM.md` section 11). */
private const val DISABLED_ALPHA = 0.38f

/**
 * A button that shows only [icon] (`DESIGN_SYSTEM.md` sections 6 and 11): a 48dp circle with a 24dp icon in the
 * content colour of the surface it sits on, so the same button reads `onSurface` in a top bar and `onErrorContainer`
 * on an error banner. Screen readers read one button named [contentDescription] (A11Y-03). The state layers are
 * Material's ripple, and keyboard focus draws the focus ring (section 12). The tooltip on
 * desktop comes with the Compact sizes (infrastructure plan, C34 step 36).
 */
@Composable
public fun AppIconButton(
    icon: AppIconSource,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.full
    val content = LocalContentColor.current
    Box(
        modifier = modifier
            .focusRing(visible = focused, shape = shape, color = AppTheme.colors.onSurface)
            .size(IconButtonSize)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            icon = icon,
            contentDescription = null,
            tint = if (enabled) content else content.copy(alpha = DISABLED_ALPHA),
        )
    }
}

/** The icon button, enabled and disabled, in every preview variant. */
@Preview
@Composable
private fun AppIconButtonPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        Row {
            AppIconButton(AppIcons.Back, stringResource(Res.string.preview_back), onClick = {})
            AppIconButton(AppIcons.Back, stringResource(Res.string.preview_back), onClick = {}, enabled = false)
        }
    }
}
