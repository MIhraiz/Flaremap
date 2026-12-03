package com.raddware.flaremap.core.logging

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.common.CommonModule
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.plugin.module.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/** Stands in for the platform classes of `:composeApp`; nothing is written here. */
@Module
internal class LoggingTestModule {
    @Single
    fun directories(): AppDirectories = object : AppDirectories {
        override val data: String = "build"
        override val logs: String = "build"
    }

    @Single
    fun buildInfo(): BuildInfo = TestBuildInfo

    @Single
    fun frames(): ThrowableFrames = FakeFrames
}

@KoinApplication(modules = [LoggingModule::class, CommonModule::class, LoggingTestModule::class])
internal class LoggingTestApplication

class LoggingModuleTest {
    @Test
    fun theLoggerAndItsControlShareOneGate() {
        val koin = koinApplication<LoggingTestApplication>().koin
        try {
            val logger = koin.get<AppLogger>()
            val control = koin.get<LogControl>()

            assertIs<GatedLogger>(logger)
            assertSame(koin.get<LogGate>(), control)
            assertSame(logger, koin.get<AppLogger>())
        } finally {
            koin.close()
        }
    }

    /** The banner needs a report whether or not logging is on (ADR 0010, decision 3). */
    @Test
    fun theReportBuilderBuildsTheSameReportWhateverTheLoggingSetting() {
        val koin = koinApplication<LoggingTestApplication>().koin
        try {
            val builder = koin.get<CrashReportBuilder>()
            val control = koin.get<LogControl>()
            val crash = IllegalStateException("row 7")
            val expected = TestReportBuilder.reportOf(crash)
            // Unknown, unreadable, off, then on.
            val settings =
                listOf({}, control::settingUnreadable, { control.setEnabled(false) }, { control.setEnabled(true) })

            assertIs<MaskedCrashReportBuilder>(builder)
            settings.forEach { decide ->
                decide()
                val report = builder.reportOf(crash)
                // The graph's clock is the system's; everything else is the fixed build's.
                assertEquals(expected.copy(time = report.time), report)
            }
        } finally {
            koin.close()
        }
    }

    @Test
    fun theCrashRecorderAndReportsAreOneStoreAndTheArchiveResolves() {
        val koin = koinApplication<LoggingTestApplication>().koin
        try {
            val recorder = koin.get<CrashRecorder>()

            assertIs<MarkerCrashStore>(recorder)
            assertSame(recorder, koin.get<CrashReports>())
            assertIs<FileLogArchive>(koin.get<LogArchive>())
        } finally {
            koin.close()
        }
    }
}
