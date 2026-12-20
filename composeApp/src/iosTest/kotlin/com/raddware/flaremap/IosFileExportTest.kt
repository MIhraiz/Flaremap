package com.raddware.flaremap

import com.raddware.flaremap.core.common.ApplicationScope
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.testing.FakeUnlockGate
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import platform.Foundation.NSTemporaryDirectory
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** The temporary folder an export waits in; the "save to" screen is the system's (see `UNVERIFIED.md`). */
@OptIn(ExperimentalCoroutinesApi::class)
class IosFileExportTest {
    @Test
    fun anExportLeftBehindIsRemovedBeforeTheNextOne() {
        val files = SystemFileSystem
        val folder = Path(NSTemporaryDirectory(), "export-test-${Random.nextLong().toULong()}")
        val waiting = WaitingExport(folder, files)
        waiting.prepare()
        files.sink(Path(folder, "old.zip")).buffered().use { it.write(byteArrayOf(1)) }

        waiting.prepare()
        assertEquals(emptyList(), files.list(folder).toList())

        files.delete(folder)
        waiting.clear()
    }

    @Test
    fun anExportLeftByAnAppThatWasEndedIsRemovedAtTheNextStart() = runTest {
        val files = SystemFileSystem
        val folder = Path(NSTemporaryDirectory(), "export")
        WaitingExport(folder, files).prepare()
        files.sink(Path(folder, "old.zip")).buffered().use { it.write(byteArrayOf(1)) }
        val dispatchers = TestAppDispatchers(testScheduler)

        val logger = RecordingLogger()
        val languages = object : LanguageSource {
            override val language = MutableStateFlow(AppLanguage.English)
        }
        val saves = ExportSaves(
            ApplicationScope(backgroundScope) {},
            dispatchers,
            FakeUnlockGate(),
            languages,
            RecordingToaster(),
            logger,
        )
        IosFileExport(saves, ExportWriter(dispatchers, logger))
        runCurrent()

        assertEquals(emptyList(), files.list(folder).toList())
    }
}
