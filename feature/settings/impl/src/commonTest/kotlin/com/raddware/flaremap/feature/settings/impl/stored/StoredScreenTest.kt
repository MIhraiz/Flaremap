package com.raddware.flaremap.feature.settings.impl.stored

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.data.inventory.DataCounts
import com.raddware.flaremap.core.data.inventory.ExportProgress
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.platform.DataPlace
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.ToastActionIcon
import com.raddware.flaremap.feature.settings.impl.ArabicSettingsStrings
import com.raddware.flaremap.feature.settings.impl.EnglishSettingsStrings
import com.raddware.flaremap.feature.settings.impl.NoticeEntry
import com.raddware.flaremap.feature.settings.impl.RecordingToaster
import com.raddware.flaremap.feature.settings.impl.SettingsToasts
import kotlin.test.Test
import kotlin.test.assertEquals

/** What is stored draws each state of the settings design and sends its intents (UI-06, UI-16); English texts. */
class StoredScreenTest {
    private val strings = EnglishSettingsStrings
    private val stored = strings.stored
    private val content = StoredState(
        place = DataPlace.PhoneOnly,
        canExport = true,
        phase = ScreenPhase.Content(),
        counts = DataCounts(people = 1, illnesses = 2, checkIns = 2_100, meals = 4, sleep = 5, treatments = 6),
    )
    private val intents = mutableListOf<StoredIntent>()

    /** A11Y-03: each row reads as its name, then its own count, "2,100" with a comma. */
    @Test
    fun eachKindHasItsCountAndThereAreNoOtherControls() = runComposeUiTest {
        show(content)

        onNodeWithText(stored.title).assertIsDisplayed()
        val rows = listOf(
            stored.people to "1",
            stored.illnesses to "2",
            stored.checkIns to "2,100",
            stored.meals to "4",
            stored.sleep to "5",
            stored.treatments to "6",
        )
        for ((name, count) in rows) onNodeWithText(name).assertTextEquals(name, count)
        onNodeWithText(stored.exportFormat).performScrollTo().assertIsDisplayed()
        // Back and "Export everything"; no delete button yet (S870).
        onAllNodes(hasClickAction()).assertCountEquals(2)
    }

    /** 16-b7: the line says where the data is on this platform. */
    @Test
    fun theLineFollowsWhereTheDataIs() = runComposeUiTest {
        var state by mutableStateOf(content)
        show { state }
        onNodeWithText(stored.onPhoneOnly).assertExists()

        state = content.copy(place = DataPlace.PhoneAndItsBackups)
        waitForIdle()
        onNodeWithText(stored.onPhoneAndItsBackups).assertExists()

        state = content.copy(place = DataPlace.ComputerAndItsBackups)
        waitForIdle()
        onNodeWithText(stored.onComputerAndItsBackups).assertExists()
        onAllNodesWithText(stored.onPhoneOnly).assertCountEquals(0)
    }

    @Test
    fun theExportAndBackSendTheirIntents() = runComposeUiTest {
        show(content)

        onNodeWithText(stored.export).performScrollTo().assertIsEnabled().performClick()
        onNodeWithContentDescription(strings.back).performClick()

        assertEquals(listOf(StoredIntent.Export, StoredIntent.Back), intents.toList())
    }

    /** While an export runs its button is off; once the reading started its progress shows. */
    @Test
    fun aRunningExportShowsItsProgressAndAButtonThatIsOff() = runComposeUiTest {
        var state by mutableStateOf(content.copy(export = ExportStep.Running()))
        show { state }
        onNodeWithText(stored.export).assertIsNotEnabled()
        onAllNodesWithText("Exporting", substring = true).assertCountEquals(0)

        state = content.copy(export = ExportStep.Running(ExportProgress(done = 804, total = 2_100)))
        waitForIdle()

        onNodeWithText(stored.export).assertIsNotEnabled()
        onNodeWithText("Exporting 804 of 2,100 records").assertExists()
    }

    @Test
    fun aFailedExportLeavesANoteWhoseTryAgainExports() = runComposeUiTest {
        show(content.copy(export = ExportStep.Failed))

        onNodeWithText(stored.export).assertIsEnabled()
        onNodeWithText(stored.exportFailed).assertExists()
        onNodeWithText(strings.tryAgain).performScrollTo().performClick()

        assertEquals(listOf<StoredIntent>(StoredIntent.Export), intents.toList())
    }

    /** S886, ARCH-02: where files cannot be saved a note takes the button's place. */
    @Test
    fun whereFilesCannotBeSavedANoteReplacesTheButton() = runComposeUiTest {
        show(content.copy(canExport = false))

        onNodeWithText(stored.exportNotAvailable).assertExists()
        onAllNodesWithText(stored.export).assertCountEquals(0)
        onAllNodesWithText(stored.exportFormat).assertCountEquals(0)
    }

    @Test
    fun itsOwnFailureIsWordedAndTryAgainLoads() = runComposeUiTest {
        show(content.copy(phase = ScreenPhase.Error(StoredFailure.DidNotLoad)))

        onNodeWithText(stored.didNotLoad).assertIsDisplayed()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<StoredIntent>(StoredIntent.Retry), intents.toList())
    }

    @Test
    fun anUnknownFailureKeepsTheDefaultSlot() = runComposeUiTest {
        show(content.copy(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        onAllNodesWithText(stored.didNotLoad).assertCountEquals(0)
    }

    /** MVI-10: each notice is sent once and dismissed by its number; its "Try again" loads the counts. */
    @Test
    fun aNoticeIsSentOnceAndItsTryAgainLoads() = runComposeUiTest {
        val toaster = RecordingToaster()
        val toasts = SettingsToasts<StoredIntent>(toaster)
        var notices by mutableStateOf(listOf(NoticeEntry<StoredNotice>(7, StoredNotice.RefreshFailed)))
        setContent { SendStoredNotices(notices, toasts, onIntent = { intents += it }) }
        waitForIdle()
        notices = notices.toList() + NoticeEntry(8, StoredNotice.RefreshFailed)
        waitForIdle()

        assertEquals(List(2) { StoredMessage.DidNotUpdate }, toaster.shown.map { (it as Toast.Error).message })
        assertEquals(listOf(7, 8), intents.map { (it as StoredIntent.DismissNotice).id })

        val action = checkNotNull(toaster.action())
        assertEquals(ToastActionIcon.Retry, action.icon)
        action.onAction()
        assertEquals(StoredIntent.Retry, intents.last())
    }

    /** The count's word follows the total, in both languages, with Western digits in Arabic too (L10N-04). */
    @Test
    fun theProgressIsWordedForEveryCount() {
        val arabic = ArabicSettingsStrings.stored

        assertEquals("Exporting 1 of 1 record", stored.exporting(1, 1))
        assertEquals("Exporting 1 of 2 records", stored.exporting(1, 2))
        val words = listOf(0, 1, 2, 3, 11, 100).map { arabic.exporting(0, it).substringAfterLast(' ') }
        assertEquals(listOf("سجل", "سجل", "سجلين", "سجلات", "سجلًا", "سجل"), words)
        assertEquals(true, arabic.exporting(804, 2_100).contains("2,100"))
    }

    @Test
    fun theToastsAreWordedInTheAppsLanguage() {
        assertEquals("Export saved", StoredMessage.ExportSaved.resolve(AppLanguage.English))
        assertEquals("The counts did not update", StoredMessage.DidNotUpdate.resolve(AppLanguage.English))
        assertEquals(ArabicSettingsStrings.stored.exportSaved, StoredMessage.ExportSaved.resolve(AppLanguage.Arabic))
    }

    private fun ComposeUiTest.show(state: StoredState) = show { state }

    private fun ComposeUiTest.show(state: () -> StoredState) {
        setContent {
            AppTheme(darkTheme = false) { StoredScreen(state(), onIntent = { intents += it }) }
        }
        waitForIdle()
    }
}
