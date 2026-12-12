package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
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
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app's first frame is in the stored language and theme, not in System first (owner, 2026-12-12). */
@OptIn(ExperimentalTestApi::class)
class AppStartupTest {
    @AfterTest
    fun stop() {
        stopKoin()
    }

    @Test
    fun theFirstScreenStartsInTheStoredLanguageAndTheme() = runComposeUiTest {
        // The choices are stored before the app starts, as on a cold start after the user chose them.
        startKoin<TestFlaremapKoinApplication>()
        val koin = KoinPlatform.getKoin()
        val store = koin.get<SettingsStore>()
        assertEquals(Outcome.Success(Unit), store.put(SettingKey.Language, LANGUAGE_ARABIC))
        assertEquals(Outcome.Success(Unit), store.put(SettingKey.ThemeMode, THEME_DARK))
        startFollowingSettings(koin)
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        val frames = mutableListOf<Pair<AppLanguage, Boolean>>()
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppRoot(
                    entries = {
                        entry<DemoListRoute> {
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

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
