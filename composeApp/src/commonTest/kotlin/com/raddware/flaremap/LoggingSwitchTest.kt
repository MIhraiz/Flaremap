package com.raddware.flaremap

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.common.CommonModule
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogControl
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.logging.LoggingModule
import com.raddware.flaremap.core.logging.ThrowableFrames
import com.raddware.flaremap.core.testing.FakeDataOpening
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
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
        override val buildNumber: String = "1"
        override val systemVersion: String = "Test 1"
    }

    @Single
    fun frames(): ThrowableFrames = object : ThrowableFrames {
        override fun of(throwable: Throwable): List<String> = listOf("Test.frame(Test.kt:1)")
    }
}

@KoinApplication(modules = [LoggingModule::class, CommonModule::class, LoggingSwitchTestModule::class])
internal class LoggingSwitchTestApplication

private enum class SwitchTestEvent : LogEvent { BeforeTheRead, AfterTheRead }

/**
 * Each [observe] gives the next of [collections], in order, then completes, as the store does after a failure; the
 * last one is given again to every later [observe].
 */
private class FakeSettingsStore(private val collections: List<List<Outcome<String?>>>) : SettingsStore {
    constructor(vararg reads: Outcome<String?>) : this(listOf(reads.toList()))

    val observed = mutableListOf<SettingKey>()

    override fun observe(key: SettingKey): Flow<Outcome<String?>> {
        val reads = collections[minOf(observed.size, collections.lastIndex)]
        observed += key
        return flowOf(*reads.toTypedArray())
    }

    override suspend fun put(key: SettingKey, value: String?): Outcome<Unit> = Outcome.Success(Unit)
}

/**
 * The C15 gate: a start with logging switched off, or with a setting that cannot be read, writes nothing. The logger
 * creates the logs directory, synchronously, on the first line it lets through, so a missing directory means no line
 * was written; the opted-in starts show the same check sees a written line.
 */
class LoggingSwitchTest {
    private val opening = FakeDataOpening()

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
            val following = launch { LoggingSwitch(reads, opening, koin.get<LogControl>()).follow() }
            runCurrent()
            following.cancel()

            koin.get<AppLogger>().info(LogTag.App, SwitchTestEvent.AfterTheRead)

            assertTrue(awaitLogContains(koin.get<AppDirectories>().logs, SwitchTestEvent.AfterTheRead.name))
        } finally {
            application.close()
        }
    }

    /** S797: a failed read no longer stops the switch: the setting is read again after the pause, and then applies. */
    @Test
    fun aFailedReadIsReadAgainAfterThePauseAndThenApplies() = runTest {
        val application = koinApplication<LoggingSwitchTestApplication>()
        try {
            val koin: Koin = application.koin
            val reads = FakeSettingsStore(
                listOf(listOf(Outcome.Failure(AppError.Storage)), listOf(Outcome.Success(LOGGING_ON))),
            )
            val following = launch { LoggingSwitch(reads, opening, koin.get<LogControl>()).follow() }
            runCurrent()
            advanceTimeBy(SETTING_READ_PAUSE - 1.milliseconds)
            runCurrent()
            assertEquals(1, reads.observed.size, "not before the pause")

            advanceTimeBy(1.milliseconds)
            runCurrent()
            koin.get<AppLogger>().info(LogTag.App, SwitchTestEvent.AfterTheRead)
            following.cancel()

            assertEquals(2, reads.observed.size)
            assertTrue(awaitLogContains(koin.get<AppDirectories>().logs, SwitchTestEvent.AfterTheRead.name))
        } finally {
            application.close()
        }
    }

    /** ADR 0015: data that cannot be opened leaves the choice unknown, so lines are dropped, until it opens. */
    @Test
    fun withDataThatCannotBeOpenedTheSettingIsNotReadAndLinesAreDropped() = runTest {
        val application = koinApplication<LoggingSwitchTestApplication>()
        try {
            val koin: Koin = application.koin
            val late = FakeDataOpening(DataState.NotTried)
            val reads = FakeSettingsStore(Outcome.Success(LOGGING_ON))
            koin.get<AppLogger>().info(LogTag.App, SwitchTestEvent.BeforeTheRead)
            val following = launch { LoggingSwitch(reads, late, koin.get<LogControl>()).follow() }

            late.arrive(DataState.Refused(StorageCause.Damaged, detail = null))
            advanceTimeBy(SETTING_READ_PAUSE * 2)
            runCurrent()
            assertEquals(emptyList(), reads.observed)

            late.arrive(DataState.Opened(StartPoint.App))
            runCurrent()
            following.cancel()
            koin.get<AppLogger>().info(LogTag.App, SwitchTestEvent.AfterTheRead)

            val logs = koin.get<AppDirectories>().logs
            assertTrue(awaitLogContains(logs, SwitchTestEvent.AfterTheRead.name))
            assertFalse(awaitLogContains(logs, SwitchTestEvent.BeforeTheRead.name, wait = Duration.ZERO))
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
            val following = launch { LoggingSwitch(settings, opening, application.koin.get<LogControl>()).follow() }
            runCurrent()
            following.cancel()
        } finally {
            application.close()
        }

        assertEquals(listOf(SettingKey.LoggingEnabled), settings.observed)
    }

    /** Whether Kermit's writer thread puts [text] into the current log file within [wait]. */
    private fun awaitLogContains(logs: String, text: String, wait: Duration = FILE_WAIT): Boolean {
        val file = Path(logs, "app.log")
        val start = TimeSource.Monotonic.markNow()
        do {
            val content = if (SystemFileSystem.exists(file)) {
                SystemFileSystem.source(file).buffered().use { it.readString() }
            } else {
                ""
            }
            if (text in content) return true
        } while (start.elapsedNow() < wait)
        return false
    }

    /** Logs a line before the setting is read and one after it, with a cause; true if the logs directory exists. */
    private fun TestScope.startLoggingWith(vararg reads: Outcome<String?>): Boolean {
        val application = koinApplication<LoggingSwitchTestApplication>()
        try {
            val koin: Koin = application.koin
            val logger = koin.get<AppLogger>()
            logger.info(LogTag.App, SwitchTestEvent.BeforeTheRead)

            val switch = LoggingSwitch(FakeSettingsStore(*reads), opening, koin.get<LogControl>())
            val following = launch { switch.follow() }
            runCurrent()
            following.cancel()
            logger.error(LogTag.App, SwitchTestEvent.AfterTheRead, IllegalStateException("failed"), id = 1)

            return SystemFileSystem.exists(Path(koin.get<AppDirectories>().logs))
        } finally {
            application.close()
        }
    }
}

private val FILE_WAIT = 10.seconds
