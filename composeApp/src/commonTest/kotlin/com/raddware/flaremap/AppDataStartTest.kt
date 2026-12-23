package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.opening.DataGate
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.FailureDetail
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.ProblemReports
import com.raddware.flaremap.core.logging.REPORT_ADDRESS
import com.raddware.flaremap.core.platform.FileExport
import com.raddware.flaremap.core.platform.MailDraft
import com.raddware.flaremap.core.platform.ReportMail
import com.raddware.flaremap.core.platform.UnlockGate
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeFileExport
import com.raddware.flaremap.core.testing.FakeReportMail
import com.raddware.flaremap.core.testing.FakeUnlockGate
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/**
 * The app starts through `DataOpening` (ADR 0015, decision 1), on the real graph and real files: nothing asks for the
 * app's database before the data is open, whether it opens, is refused or opens late.
 */
@OptIn(ExperimentalTestApi::class)
class AppDataStartTest {
    private val directories = TestDirectories()

    /** Each frame of an app's screen: its language and whether it is dark. */
    private val frames = mutableListOf<Pair<AppLanguage, Boolean>>()

    @AfterTest
    fun stop() {
        stopTestApp()
    }

    /** The root is shown long before the data is opened, so whoever does not wait is found, however fast the open. */
    @Test
    fun aHealthyStartReadsNothingBeforeTheDataIsOpen() = runComposeUiTest {
        leaveChoicesAndAPerson(directories)
        val koin = startTestGraph(directories)
        show()
        pauses()
        onNodeWithContentDescription(EnglishAppStrings.designSystem.appLogo).assertIsDisplayed()
        assertEquals(0, koin.get<DataGate>().refusedOpens.value)

        startFollowingSettings(koin)
        waitUntil(timeoutMillis = WAIT_MILLIS) { frames.isNotEmpty() }

        assertEquals(setOf(AppLanguage.Arabic to true), frames.toSet())
        assertEquals(0, koin.get<DataGate>().refusedOpens.value)
    }

    @Test
    fun aRefusedStartReadsNothingHoweverLongItLasts() = runComposeUiTest {
        damage(directories)
        val koin = startTestGraph(directories)
        startFollowingSettings(koin)
        show()
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }

        pauses()

        onNodeWithText(EnglishStartError.words(StorageCause.Damaged).title).assertIsDisplayed()
        assertEquals(StorageCause.Damaged, assertIs<DataState.Refused>(koin.get<DataOpening>().state.value).cause)
        assertEquals(StartState.Failed(StorageCause.Damaged), koin.get<StartFollower>().state.value)
        assertEquals(emptyList(), frames)
        assertEquals(0, koin.get<DataGate>().refusedOpens.value)
    }

    /** S1084: also after a late open the app's first frame is in the stored language and theme, and none is not. */
    @Test
    fun dataThatOpensLateShowsTheAppInTheStoredSettingsFromItsFirstFrame() = runComposeUiTest {
        val healthy = TestDirectories()
        leaveChoicesAndAPerson(healthy)
        damage(directories)
        val koin = startTestGraph(directories)
        startFollowingSettings(koin)
        show()
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }

        copyData(from = healthy, to = directories)
        // A damaged file has no "Try again": the app's own attempt opens it.
        pauses()
        waitUntil(timeoutMillis = WAIT_MILLIS) { frames.isNotEmpty() }
        waitForIdle()

        assertEquals(setOf(AppLanguage.Arabic to true), frames.toSet())
        assertEquals(0, koin.get<DataGate>().refusedOpens.value)
    }

    /** ADR 0008: what is shown is what is sent, from the file's real failure. */
    @Test
    fun theReportIsShownMaskedAndSentAsShown() = runComposeUiTest {
        damage(directories)
        val koin = startTestGraph(directories)
        val mail = FakeReportMail()
        koin.declare<ReportMail>(mail)
        startFollowingSettings(koin)
        show()
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }

        press(EnglishProblemEmail.title)
        val shown = assertNotNull(koin.get<StartErrorStore>().state.value.report).email
        onNodeWithText(shown.body).assertExists()
        press(EnglishProblemEmail.openEmail)

        assertEquals(MailDraft(REPORT_ADDRESS, shown.subject, shown.body, attachment = null), mail.drafts.single())
        assertEquals("Flaremap problem: the app could not open its data", shown.subject)
        assertContains(shown.body, "Cause: damaged data file\nError: androidx.sqlite.SQLiteException\n")
        assertContains(shown.body, "Message: Error code: <number>")
        onNodeWithText(EnglishProblemEmail.openEmail).assertDoesNotExist()
    }

    /** SEC-01: a path can hold the user's name, so the app's own report builder takes it out of the error. */
    @Test
    fun aPathInTheErrorDoesNotReachTheReport() {
        val detail = FailureDetail("SomeException", "unable to open /home/sara/.local/share/flaremap/flaremap.db")
        val refused = FakeDataOpening(DataState.Refused(StorageCause.NotKnown, detail))
        val reports = StartErrorReports(refused, startTestGraph(directories).get<ProblemReports>(), FakeReportMail())

        val body = assertNotNull(reports.ofNow()).body
        assertContains(body, "Cause: not classified\nError: SomeException\nMessage: unable to open <path>\n")
        assertFalse("sara" in body)
    }

    /**
     * "Save a copy" and then "Start fresh" on the real graph and files, through the screen (ADR 0015, decisions 4 and
     * 5): the copy is asked for, everything is deleted, and the app opens on onboarding over new data.
     */
    @Test
    fun aCopyIsSavedAndStartFreshOpensOnboarding() = runComposeUiTest {
        damage(directories)
        val koin = startTestGraph(directories)
        // The platform's own would open a prompt and a dialog.
        koin.declare<UnlockGate>(FakeUnlockGate())
        val files = FakeFileExport()
        koin.declare<FileExport>(files)
        startFollowingSettings(koin)
        show()
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }
        val store = koin.get<StartErrorStore>()
        assertEquals(StorageCause.Damaged, store.state.value.cause)

        press(EnglishStartError.saveCopy)
        waitUntil(timeoutMillis = WAIT_MILLIS) { store.state.value.isCopySaved }
        waitForIdle()
        onNodeWithText(EnglishStartError.copySavedLine(files.requests.single().name)).assertIsDisplayed()

        press(EnglishStartError.startFreshLabel)
        onNodeWithText(EnglishStartFresh.copyWasSaved).assertExists()
        onNodeWithText(EnglishStartFresh.understood).performClick()
        press(EnglishStartFresh.deleteEverything)
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodesWithText(ONBOARDING).fetchSemanticsNodes().isNotEmpty() }

        waitUntil(timeoutMillis = WAIT_MILLIS) { store.state.value.cause == null }
        assertEquals(emptyList(), frames)
        assertEquals(0, koin.get<DataGate>().refusedOpens.value)
    }

    /**
     * S1193, on real files: one that cannot be removed keeps the delete pending, through each attempt the app makes and
     * after the question was closed, until it can be. By then "Save a copy" is not offered and the question has no
     * "Cancel".
     */
    @Test
    fun aDeleteThatCannotFinishIsRememberedUntilItCan() = runComposeUiTest {
        damage(directories)
        val koin = startTestGraph(directories)
        koin.declare<UnlockGate>(FakeUnlockGate())
        startFollowingSettings(koin)
        show()
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }
        val store = koin.get<StartErrorStore>()
        assertEquals(StorageCause.Damaged, store.state.value.cause)
        // A folder with something in it cannot be deleted on any platform.
        val held = Path(directories.data, "$DATABASE-journal")
        SystemFileSystem.createDirectories(Path(held, "in-the-way"))

        press(EnglishStartError.startFreshLabel)
        onNodeWithText(EnglishStartFresh.understood).performClick()
        press(EnglishStartFresh.deleteEverything)
        waitUntil(timeoutMillis = WAIT_MILLIS) { store.state.value.question?.isUnfinished == true }
        waitUntil(timeoutMillis = WAIT_MILLIS) { store.state.value.work == null }
        press(EnglishStartFresh.close)
        pauses()

        assertEquals(StartErrorState(StorageCause.ResetPending), store.state.value)
        onNodeWithText(EnglishStartFresh.unfinishedTitle).assertIsDisplayed()
        onNodeWithText(EnglishStartError.saveCopy).assertDoesNotExist()
        press(EnglishStartError.startFreshLabel)
        for (text in listOf(EnglishStartFresh.title, EnglishStartFresh.cancel)) {
            onNodeWithText(text).assertDoesNotExist()
        }

        for (path in listOf(Path(held, "in-the-way"), held)) SystemFileSystem.delete(path)
        onNode(hasText(EnglishAppStrings.ui.retry) and hasAnyAncestor(isDialog())).performClick()
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodesWithText(ONBOARDING).fetchSemanticsNodes().isNotEmpty() }
        assertFalse(SystemFileSystem.exists(Path(directories.data, "reset-pending")))
        assertEquals(0, koin.get<DataGate>().refusedOpens.value)
    }

    /** What an earlier run of the app left: Arabic, dark, and a person. */
    private suspend fun leaveChoicesAndAPerson(directories: AppDirectories) {
        val koin = startTestApp(directories)
        val settings = koin.get<SettingsStore>()
        assertEquals(Outcome.Success(Unit), settings.put(SettingKey.Language, LANGUAGE_ARABIC))
        assertEquals(Outcome.Success(Unit), settings.put(SettingKey.ThemeMode, THEME_DARK))
        koin.seedPerson()
        stopTestApp()
    }

    private fun ComposeUiTest.press(label: String) {
        onNode(hasText(label) and hasClickAction()).performClick()
        waitForIdle()
    }

    /** Lets several of the pauses pass after which the app reads or tries again. */
    private fun ComposeUiTest.pauses() = repeat(PAUSES) {
        mainClock.advanceTimeBy(SETTING_READ_PAUSE.inWholeMilliseconds + 1)
        waitForIdle()
    }

    private fun ComposeUiTest.show() {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppRoot(
                    entries = {
                        entry<TodayRoute> {
                            val frame = LocalAppLanguage.current to AppTheme.isDarkTheme
                            SideEffect { frames += frame }
                        }
                        entry<OnboardingRoute> { BasicText(ONBOARDING) }
                    },
                )
            }
        }
    }

    private fun damage(directories: AppDirectories) =
        write(directories, DATABASE, ByteArray(NOT_A_DATABASE) { it.toByte() })

    private fun write(directories: AppDirectories, name: String, bytes: ByteArray) {
        SystemFileSystem.createDirectories(Path(directories.data))
        SystemFileSystem.sink(Path(directories.data, name)).buffered().use { it.write(bytes) }
    }

    /** The database and, while a connection has not written it back, the `-wal` with what is newest. */
    private fun copyData(from: AppDirectories, to: AppDirectories) {
        for (name in listOf(DATABASE, "$DATABASE-wal")) {
            val file = Path(from.data, name)
            if (!SystemFileSystem.exists(file)) continue
            write(to, name, SystemFileSystem.source(file).buffered().use { it.readByteArray() })
        }
    }

    private companion object {
        const val DATABASE = "flaremap.db"
        const val NOT_A_DATABASE = 8_192
        const val ONBOARDING = "Stand-in for onboarding"
        const val PAUSES = 4
        const val WAIT_MILLIS = 5_000L
    }
}
