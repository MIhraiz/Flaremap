package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

/** The smallest the mark is drawn (`docs/brand/README.md`, "Clear space and minimum size"). */
internal val AppLogoMinimumSize: Dp = 16.dp

/** The mark's size when the caller gives none. */
private val AppLogoDefaultSize: Dp = 48.dp

/** The clear space around the mark, as a share of its height. */
private const val CLEAR_SPACE_SHARE = 4

/**
 * The app's logo mark, in the light or dark version of [AppTheme] (`docs/brand/README.md`). [size] is the mark's
 * height and width, never below 16dp, whatever size the caller's modifier asks; the clear space of a quarter of it on
 * every side is part of what the logo takes, so nothing placed beside it needs to add any. The full-colour logo is
 * allowed on `surface`, `surfaceContainerLow` and `surfaceContainer` only: its star is under 3:1 on the higher tiers
 * (A11Y-02, `ContrastTest`). The brand rules are kept here: it is never tinted, so the content
 * colour does not touch it, and never mirrored in right to left, because a logo is not a directional icon. Its spoken
 * name is the app's name.
 */
@Composable
public fun AppLogo(modifier: Modifier = Modifier, size: Dp = AppLogoDefaultSize) {
    val side = size.coerceAtLeast(AppLogoMinimumSize)
    val clear = side / CLEAR_SPACE_SHARE
    // `requiredSize`, not `size`: the incoming constraints never shrink the mark below its minimum or its clear space.
    Box(modifier.requiredSize(side + clear * 2).padding(clear)) {
        Image(
            painter = painterResource(AppTheme.images.logoMark),
            contentDescription = currentDesignSystemStrings().appLogo,
            modifier = Modifier.size(side),
        )
    }
}

/** The mark in every preview variant. */
@Preview
@Composable
private fun AppLogoPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppLogo()
    }
}

/** The mark at its smallest size. */
@Preview
@Composable
private fun AppLogoSmallPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppLogo(size = AppLogoMinimumSize)
    }
}
