package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.logo_mark_dark
import flaremap.core.designsystem.generated.resources.logo_mark_light
import org.jetbrains.compose.resources.DrawableResource

/**
 * The images that have a light and a dark version, one set per theme (ADR 0007, D13): [AppTheme] provides the set of
 * its [AppTheme.images], so a user who picks Dark on a light system still gets the dark images. A single-colour icon
 * is tinted and stays in [AppIcons]. [AppLogo] draws the logo with the brand's usage rules; a screen that draws a
 * themed image itself reads it from [AppTheme.images].
 */
@Immutable
public class AppImages(public val logoMark: DrawableResource)

internal val LightImages: AppImages = AppImages(logoMark = Res.drawable.logo_mark_light)

internal val DarkImages: AppImages = AppImages(logoMark = Res.drawable.logo_mark_dark)
