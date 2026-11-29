package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.CrashReports
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import org.koin.core.Koin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private enum class StartTestEvent : LogEvent { AfterTheChoice }

/**
 * The started app over test directories and the real Room settings store: the root reads the logging setting at
 * start. The choice is known once `CrashReports.pending()` returns, which waits for it (ADR 0008).
 */
class AppLoggingStartTest {
    @AfterTest
    fun stop() {
        stopKoin()
    }

    @Test
    fun aStartWithTheSettingNeverStoredWritesTheLog() = runComposeUiTest {
        val koin = startApp()

        showAppUntilTheChoiceIsKnown(koin)
        koin.get<AppLogger>().info(LogTag.App, StartTestEvent.AfterTheChoice)

        assertTrue(koin.logsExist())
    }

    @Test
    fun aStartWithLoggingStoredOffWritesNothing() = runComposeUiTest {
        val koin = startApp()
        assertEquals(Outcome.Success(Unit), koin.get<SettingsStore>().put(SettingKey.LoggingEnabled, LOGGING_OFF))

        showAppUntilTheChoiceIsKnown(koin)
        koin.get<AppLogger>().info(LogTag.App, StartTestEvent.AfterTheChoice)

        assertFalse(koin.logsExist())
    }

    private fun startApp(): Koin = startTestApp().also { assertIs<TestDirectories>(it.get<AppDirectories>()) }

    private fun Koin.logsExist(): Boolean = SystemFileSystem.exists(Path(get<AppDirectories>().logs))

    private fun ComposeUiTest.showAppUntilTheChoiceIsKnown(koin: Koin) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        var known = false
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { App() }
            LaunchedEffect(Unit) {
                koin.get<CrashReports>().pending()
                known = true
            }
        }
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { known }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
