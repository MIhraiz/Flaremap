package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogControl
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.logging.LoggingModule
import com.raddware.flaremap.core.logging.ThrowableFrames
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import org.koin.core.Koin
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** The real logging graph over a test directory; only the stored setting is a fake. */
@Module
internal class LoggingSwitchTestModule {
    @Single
    fun directories(): AppDirectories = TestDirectories()

    @Single
    fun buildInfo(): BuildInfo = object : BuildInfo {
        override val isDebug: Boolean = true
        override val appVersion: String = "1.0.0"
        override val platform: String = "Test"
    }

    @Single
    fun frames(): ThrowableFrames = object : ThrowableFrames {
        override fun of(throwable: Throwable): List<String> = listOf("Test.frame(Test.kt:1)")
    }
}

@KoinApplication(modules = [LoggingModule::class, CommonModule::class, LoggingSwitchTestModule::class])
internal class LoggingSwitchTestApplication

private enum class SwitchTestEvent : LogEvent { BeforeTheRead, AfterTheRead }

/** Each [observe] gives [reads], in order, then completes, as the store does after a failure. */
private class FakeSettingsStore(private vararg val reads: Outcome<String?>) : SettingsStore {
    val observed = mutableListOf<SettingKey>()

    override fun observe(key: SettingKey): Flow<Outcome<String?>> {
        observed += key
        return flowOf(*reads)
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}

/**
 * The C15 gate: a start with logging switched off, or with a setting that cannot be read, writes nothing. The logger
 * creates the logs directory, synchronously, on the first line it lets through, so a missing directory means no line
 * was written; the opted-in starts show the same check sees a written line.
 */
class LoggingSwitchTest {
    @Test
    fun anOptedOutStartWritesNothing() = runTest {
        assertFalse(startLoggingWith(Outcome.Success(LOGGING_OFF)))
    }

    @Test
    fun aFailedSettingReadWritesNothing() = runTest {
        assertFalse(startLoggingWith(Outcome.Failure(AppError.Storage)))
    }

    @Test
    fun aStoredTextThatIsNeitherOnNorOffIsUnreadableAndWritesNothing() = runTest {
        assertFalse(startLoggingWith(Outcome.Success("yes")))
    }

    @Test
    fun aFailureAfterTheChoiceIsKnownKeepsItOff() = runTest {
        assertFalse(startLoggingWith(Outcome.Success(LOGGING_OFF), Outcome.Failure(AppError.Storage)))
    }

    @Test
    fun aFailureAfterTheChoiceIsKnownKeepsItOn() = runTest {
        val application = koinApplication<LoggingSwitchTestApplication>()
        try {
            val koin: Koin = application.koin
            val reads = FakeSettingsStore(Outcome.Success(LOGGING_ON), Outcome.Failure(AppError.Storage))
            LoggingSwitch(reads, koin.get<LogControl>()).follow()

            koin.get<AppLogger>().info(LogTag.App, SwitchTestEvent.AfterTheRead)

            assertTrue(awaitLogContains(koin.get<AppDirectories>().logs, SwitchTestEvent.AfterTheRead.name))
        } finally {
            application.close()
        }
    }

    @Test
    fun anOptedInStartWritesTheLog() = runTest {
        assertTrue(startLoggingWith(Outcome.Success(LOGGING_ON)))
    }

    @Test
    fun aSettingNeverStoredIsOnByDefault() = runTest {
        assertTrue(startLoggingWith(Outcome.Success(null)))
    }

    @Test
    fun theSwitchReadsTheLoggingSetting() = runTest {
        val settings = FakeSettingsStore(Outcome.Success(LOGGING_OFF))
        val application = koinApplication<LoggingSwitchTestApplication>()
        try {
            LoggingSwitch(settings, application.koin.get<LogControl>()).follow()
        } finally {
            application.close()
        }

        assertEquals(listOf(SettingKey.LoggingEnabled), settings.observed)
    }

    /** Whether Kermit's writer thread puts [text] into the current log file within [FILE_WAIT]. */
    private fun awaitLogContains(logs: String, text: String): Boolean {
        val file = Path(logs, "app.log")
        val start = TimeSource.Monotonic.markNow()
        while (start.elapsedNow() < FILE_WAIT) {
            val content = if (SystemFileSystem.exists(file)) {
                SystemFileSystem.source(file).buffered().use { it.readString() }
            } else {
                ""
            }
            if (text in content) return true
        }
        return false
    }

    /** Logs a line before the setting is read and one after it, with a cause; true if the logs directory exists. */
    private suspend fun startLoggingWith(vararg reads: Outcome<String?>): Boolean {
        val application = koinApplication<LoggingSwitchTestApplication>()
        try {
            val koin: Koin = application.koin
            val logger = koin.get<AppLogger>()
            logger.info(LogTag.App, SwitchTestEvent.BeforeTheRead)

            LoggingSwitch(FakeSettingsStore(*reads), koin.get<LogControl>()).follow()
            logger.error(LogTag.App, SwitchTestEvent.AfterTheRead, IllegalStateException("failed"), id = 1)

            return SystemFileSystem.exists(Path(koin.get<AppDirectories>().logs))
        } finally {
            application.close()
        }
    }
}

private val FILE_WAIT = 10.seconds
