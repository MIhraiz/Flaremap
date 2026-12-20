package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.feature.today.api.TodayRoute
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The app's first frame is in the stored language and theme, not in System first (owner, 2026-12-12). */
@OptIn(ExperimentalTestApi::class)
class AppStartupTest {
    @AfterTest
    fun stop() {
        stopTestApp()
    }

    @Test
    fun theFirstScreenStartsInTheStoredLanguageAndTheme() = runComposeUiTest {
        // The choices are stored before the app starts, as on a cold start after the user chose them.
        startKoin<TestFlaremapKoinApplication>()
        val koin = KoinPlatform.getKoin()
        val store = koin.get<SettingsStore>()
        assertEquals(Outcome.Success(Unit), store.put(SettingKey.Language, LANGUAGE_ARABIC))
        assertEquals(Outcome.Success(Unit), store.put(SettingKey.ThemeMode, THEME_DARK))
        koin.seedPerson()
        startFollowingSettings(koin)
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val frames = mutableListOf<Pair<AppLanguage, Boolean>>()
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppRoot(
                    entries = {
                        entry<TodayRoute> {
                            val language = LocalAppLanguage.current
                            val dark = AppTheme.isDarkTheme
                            SideEffect { frames += language to dark }
                        }
                    },
                )
            }
        }

        waitUntil(timeoutMillis = WAIT_MILLIS) { frames.isNotEmpty() }

        assertEquals(AppLanguage.Arabic to true, frames.first(), "The first screen's first frame: Arabic and dark")
    }

    /**
     * Until the settings are read the root shows the logo and no screen. The read is not started here, as when the
     * store has not answered, so the hold does not depend on how fast the real store is; then the read starts and the
     * first screen shows.
     */
    @Test
    fun theRootShowsTheLogoAndNoScreenUntilTheSettingsAreRead() = runComposeUiTest {
        startKoin<TestFlaremapKoinApplication>()
        val koin = KoinPlatform.getKoin()
        koin.seedPerson()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        var screens = 0
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppRoot(entries = { entry<TodayRoute> { SideEffect { screens++ } } })
            }
        }
        waitForIdle()

        onNodeWithContentDescription(EnglishAppStrings.designSystem.appLogo).assertIsDisplayed()
        assertEquals(0, screens, "No screen before the read")
        val startup = koin.get<StartupSettings>()
        assertFalse(startup.isContentComposed.value, "The Android hold keeps its launch screen while the logo shows")

        startFollowingSettings(koin)
        waitUntil(timeoutMillis = WAIT_MILLIS) { screens > 0 }
        onNodeWithContentDescription(EnglishAppStrings.designSystem.appLogo).assertDoesNotExist()
        waitForIdle()
        assertTrue(startup.isContentComposed.value, "and releases it once the screens have composed")
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
