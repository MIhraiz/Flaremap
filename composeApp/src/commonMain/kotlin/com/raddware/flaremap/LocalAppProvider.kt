package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.raddware.flaremap.core.designsystem.AppTheme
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
    appearance: AppearanceSettings,
    content: @Composable () -> Unit,
) {
    val language by languageSource.language.collectAsState()
    FlaremapTheme(appearance, language = language) {
        ProvideAppStrings(language, content)
    }
}

/**
 * What [LocalAppProvider] is for the app, for the start error: the device's language, the System theme and motion and
 * the Automatic display size (S1072). It follows no stored setting, so the error keeps its look while the settings are
 * read after the data opened late, until the app takes its place (S1084).
 */
@Composable
internal fun StartErrorProvider(
    languageSetting: LanguageSetting,
    appearance: AppearanceSettings,
    content: @Composable () -> Unit,
) {
    val deviceTag by languageSetting.deviceTag.collectAsState()
    val language = appLanguageOf(deviceTag)
    val motion = appearance.motion
    val deviceValues = remember(motion) { motion.deviceAsksForReducedMotion() }
    val deviceAsksForReducedMotion by deviceValues.collectAsState(motion.lastDeviceValue)
    AppTheme(
        reducedMotion = MotionMode.System.isReduced(deviceAsksForReducedMotion),
        density = appearance.displaySize.densityOf(DisplaySizeMode.Automatic),
        language = language,
    ) {
        ProvideAppStrings(language, content)
    }
}

/** [content] with [LocalAppStrings] in [language]; inside a theme of the same language. */
@Composable
internal fun ProvideAppStrings(language: AppLanguage, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppStrings provides appStrings(language), content = content)
}
