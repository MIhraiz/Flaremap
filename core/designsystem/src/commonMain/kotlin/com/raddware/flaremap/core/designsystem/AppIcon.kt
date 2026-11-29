package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The size of an icon on its 24 x 24 grid (`DESIGN_SYSTEM.md` section 8.1). */
private val IconSize = 24.dp

/**
 * One single-colour icon of [AppIcons]. [mirrorsInRtl] is the "Mirrors in RTL" column of section 8.6;
 * [AppIcon] mirrors it in code, never through the drawable's own auto-mirror flag.
 */
@Immutable
public class AppIconSource internal constructor(
    internal val resource: DrawableResource,
    public val mirrorsInRtl: Boolean,
)

/**
 * The project's icons, one [AppIconSource] each. Empty until the icon SVGs are delivered
 * (`docs/designs/briefs/2026-11-29-icons.md`); an icon is added only when its drawable exists.
 */
public object AppIcons

/**
 * An icon tinted with [tint], or with the content colour of its surface. An icon that only decorates gets a
 * null [contentDescription]; an icon that is the only content of a control needs one (A11Y-03).
 */
@Composable
public fun AppIcon(
    icon: AppIconSource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    AppIcon(
        painter = painterResource(icon.resource),
        mirrorsInRtl = icon.mirrorsInRtl,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
    )
}

@Composable
internal fun AppIcon(
    painter: Painter,
    mirrorsInRtl: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val mirrored = mirrorsInRtl && LocalLayoutDirection.current == LayoutDirection.Rtl
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier
            .size(IconSize)
            .graphicsLayer { if (mirrored) scaleX = -1f },
        tint = if (tint.isSpecified) tint else LocalContentColor.current,
    )
}
