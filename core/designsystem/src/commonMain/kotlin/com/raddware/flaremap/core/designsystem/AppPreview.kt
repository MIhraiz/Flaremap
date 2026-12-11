package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Density
import com.raddware.flaremap.core.localization.AppLanguage

/**
 * The variants every preview is drawn in (UI-07, ADR 0007). [Compact] is the desktop's Compact density in the light
 * theme (`DESIGN_SYSTEM.md` section 6.1).
 */
public enum class PreviewConfig { Light, Dark, FontScale200, Rtl, Compact }

/** One preview: a state of the screen or component and the variant it is drawn in. */
public data class ThemedPreviewParameter<T>(val value: T, val config: PreviewConfig)

/**
 * The base of every screen's preview provider. A subclass declares only [parameters], its states with the
 * primary state first. [values] pairs the primary state with every [PreviewConfig] and each other state with
 * [PreviewConfig.Light] and [PreviewConfig.Dark], so n states give 5 + 2 (n - 1) previews and none can be left
 * out. Equal states collapse into one, because [parameters] is a set.
 */
public abstract class ThemedPreviewParameterProvider<T> : PreviewParameterProvider<ThemedPreviewParameter<T>> {
    public abstract val parameters: Set<T>

    final override val values: Sequence<ThemedPreviewParameter<T>>
        get() = parameters.asSequence().flatMapIndexed { index, value ->
            val configs = if (index == 0) PreviewConfig.entries else listOf(PreviewConfig.Light, PreviewConfig.Dark)
            configs.map { ThemedPreviewParameter(value, it) }
        }
}

/** Every [PreviewConfig], for a component with one state. */
public class PreviewConfigProvider : PreviewParameterProvider<PreviewConfig> {
    override val values: Sequence<PreviewConfig> = PreviewConfig.entries.asSequence()
}

/**
 * Draws [content] in [config]: the app theme, light or dark, on a `surface` background, at twice the font scale
 * for [PreviewConfig.FontScale200], in Arabic for [PreviewConfig.Rtl] (right to left with the Arabic fonts, ADR
 * 0012) and at Compact density for [PreviewConfig.Compact]. The samples stay resources in the default language until
 * the design system's texts move (localization plan, L5).
 */
@Composable
public fun AppPreview(config: PreviewConfig, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val previewDensity = when (config) {
        PreviewConfig.FontScale200 -> Density(density.density, fontScale = FONT_SCALE_200)
        else -> density
    }
    val language = if (config == PreviewConfig.Rtl) AppLanguage.Arabic else AppLanguage.English
    CompositionLocalProvider(LocalDensity provides previewDensity) {
        val appDensity = if (config == PreviewConfig.Compact) AppDensity.Compact else AppDensity.Default
        AppTheme(darkTheme = config == PreviewConfig.Dark, density = appDensity, language = language) {
            Surface(
                modifier = modifier,
                color = AppTheme.colors.surface,
                contentColor = AppTheme.colors.onSurface,
                content = content,
            )
        }
    }
}

private const val FONT_SCALE_200 = 2f
