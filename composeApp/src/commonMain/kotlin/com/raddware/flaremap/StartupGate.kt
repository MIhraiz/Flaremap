package com.raddware.flaremap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppLogo
import com.raddware.flaremap.core.designsystem.AppLogoDefaults
import com.raddware.flaremap.core.designsystem.AppPointerPressRoot
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage

/**
 * [content] once [ready], the app's logo before (owner, 2026-12-12: the first frame waits for the stored language,
 * theme and motion, with the logo, never a blank screen). The logo screen is in the system's light or dark and in
 * [language], the device's until the stored one is read, like the platforms' own launch screens. [modifier] is the
 * root's, the same before and after. [onContentCompose] is called after each composition that holds [content], so a
 * platform that holds its own launch screen (Android) releases it only once the frame to draw is the app's.
 */
@Composable
internal fun StartupGate(
    ready: Boolean,
    language: AppLanguage,
    onContentCompose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AppPointerPressRoot(modifier) {
        if (ready) {
            content()
            SideEffect(onContentCompose)
        } else {
            StartupLogo(language)
        }
    }
}

/** The logo at the launch-icon size (owner, 2026-12-12), centred on the surface colour, filling the window. */
@Composable
private fun StartupLogo(language: AppLanguage, modifier: Modifier = Modifier) {
    AppTheme(language = language) {
        Box(modifier.fillMaxSize().background(AppTheme.colors.surface), contentAlignment = Alignment.Center) {
            AppLogo(size = AppLogoDefaults.LaunchSize)
        }
    }
}
