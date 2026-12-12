package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource

/**
 * The app's texts in the language shown, provided by [LocalAppProvider] (ADR 0012, section 1.5): what the app's own
 * code reads. English until a provider gives one, the same default as the theme's language.
 */
internal val LocalAppStrings: ProvidableCompositionLocal<AppStrings> = staticCompositionLocalOf { EnglishAppStrings }

/**
 * The root of each window (ADR 0012, section 1.4): reads the language from [languageSource] and provides, together,
 * the theme in that language (with its direction and fonts) and [LocalAppStrings]. A change of the language
 * recomposes everything below in the new one, with no restart.
 */
@Composable
internal fun LocalAppProvider(
    languageSource: LanguageSource,
    themeSetting: ThemeSetting,
    motionSetting: MotionSetting,
    content: @Composable () -> Unit,
) {
    val language by languageSource.language.collectAsState()
    FlaremapTheme(themeSetting, motionSetting, language = language) {
        ProvideAppStrings(language, content)
    }
}

/** [content] with [LocalAppStrings] in [language]; inside a theme of the same language. */
@Composable
internal fun ProvideAppStrings(language: AppLanguage, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppStrings provides appStrings(language), content = content)
}
