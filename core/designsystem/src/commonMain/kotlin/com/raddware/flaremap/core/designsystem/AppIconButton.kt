package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_back
import org.jetbrains.compose.resources.stringResource

/**
 * The icon button at Default density (`DESIGN_SYSTEM.md` section 6): 48dp, which is also its touch target (A11Y-01).
 * It holds an icon, which does not scale with text, so the size is fixed (UI-15).
 */
private val IconButtonSize = 48.dp

/** The icon button at Compact density (section 6.1); Material pads it to the 40dp target (A11Y-01). */
private val CompactIconButtonSize = 36.dp

/**
 * A button that shows only [icon] (`DESIGN_SYSTEM.md` sections 6 and 11): a 48dp circle with a 24dp icon in the
 * content colour of the surface it sits on, so the same button reads `onSurface` in a top bar and `onErrorContainer`
 * on an error banner, at 38% when disabled. Screen readers read one button named [contentDescription] (A11Y-03). It is
 * Material's `IconButton` (UI-17) at 48dp instead of Material's 40, so its state layers fill the whole touch target;
 * keyboard focus draws the focus ring (section 12).
 *
 * At Compact density (section 6.1) it is a 36dp circle with a 20dp icon, centred in a 40dp target, and
 * [contentDescription] is also its tooltip ([AppTooltip]); [modifier] then applies to the target.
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
    val button: @Composable (Modifier, Dp) -> Unit = { buttonModifier, size ->
        IconButton(
            onClick = onClick,
            modifier = buttonModifier
                .focusRing(visible = focused, shape = AppTheme.shapes.full, color = AppTheme.colors.onSurface)
                // Material's own target and size come after this one and give way to it.
                .size(size)
                .semantics { this.contentDescription = contentDescription },
            enabled = enabled,
            interactionSource = interaction,
            shape = AppTheme.shapes.full,
        ) {
            AppIcon(icon = icon, contentDescription = null)
        }
    }
    if (AppTheme.density == AppDensity.Compact) {
        // The target is outside the tooltip, so the tooltip sits 4dp from the circle, not from the target.
        Box(modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
            AppTooltip(text = contentDescription) { button(Modifier, CompactIconButtonSize) }
        }
    } else {
        button(modifier, IconButtonSize)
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
