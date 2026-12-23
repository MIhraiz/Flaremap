package com.raddware.flaremap

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.ThemeMode
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.feature.settings.api.AppearanceRoute
import com.raddware.flaremap.feature.settings.api.LogsRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.settings.impl.settingsEntries
import com.raddware.flaremap.feature.settings.impl.settingsStrings
import com.raddware.flaremap.feature.today.impl.todayEntries
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private const val WIDE_DP = 1000
private const val COMPACT_DP = 400
private const val HEIGHT_DP = 1200

/** The settings the Appearance tests read back. */
private val WATCHED = listOf(
    SettingKey.ThemeMode,
    SettingKey.MotionMode,
    SettingKey.DisplaySize,
    SettingKey.Language,
    SettingKey.LoggingEnabled,
)

/**
 * The Settings screens on the app's own graph and entries (P1 plan, section 7.7, settings row 1; ADR 0010, decision 1):
 * the list beside Appearance on a wide window with its row selected, About and its licences placeholder on a compact
 * one, and what each choice writes to the store, which the app's start-up reads back the same way (the stored texts
 * are the two modules' shared contract; `SettingChoicesTest` is the feature's half).
 */
class SettingsScreensTest {
    private lateinit var koin: Koin
    private val strings = settingsStrings(AppLanguage.English)

    /** The entries' ViewModels, cleared after each test so no Store outlives it. */
    private val viewModels = ViewModelStore()

    /** The newest stored text of each setting the tests read, kept up to date by the composition. */
    private val latest = mutableMapOf<SettingKey, Outcome<String?>>()

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        viewModels.clear()
        stopTestApp()
    }

    @Test
    fun onAWideWindowTheListSitsBesideAppearanceWithItsRowSelected() = runComposeUiTest {
        show(WIDE_DP, SettingsRoute, AppearanceRoute)

        awaitText(strings.theme)
        waitUntil { onAllNodes(isSelected() and hasText(strings.appearance)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(isSelected() and hasText(strings.appearance)).assertCountEquals(1)
        onAllNodes(isSelected() and hasText(strings.about)).assertCountEquals(0)
    }

    @Test
    fun onAWideWindowTheListAloneSelectsNoRow() = runComposeUiTest {
        show(WIDE_DP, SettingsRoute)

        awaitText(strings.appearance)
        onNodeWithText(strings.theme).assertDoesNotExist()
        onAllNodes(isSelected() and hasText(strings.appearance)).assertCountEquals(0)
    }

    /** The detail pane shows the section the selected row names, through opening, another opening and Back. */
    @Test
    fun onAWideWindowTheSelectedRowAndTheDetailMoveTogether() = runComposeUiTest {
        show(WIDE_DP, SettingsRoute)
        awaitText(strings.appearance)

        onNode(row(strings.appearance)).performClick()
        waitUntil { onAllNodes(selectedRow(strings.appearance)).fetchSemanticsNodes().isNotEmpty() }
        awaitText(strings.theme)

        onNode(row(strings.about)).performClick()
        waitUntil { onAllNodes(selectedRow(strings.about)).fetchSemanticsNodes().isNotEmpty() }
        awaitText(strings.aboutLine)
        onAllNodes(selectedRow(strings.appearance)).assertCountEquals(0)
        waitUntil { onAllNodes(hasText(strings.theme)).fetchSemanticsNodes().isEmpty() }

        koin.get<AppNavigator>().goBack()
        waitUntil { onAllNodes(selectedRow(strings.about)).fetchSemanticsNodes().isEmpty() }
        waitUntil { onAllNodes(hasText(strings.aboutLine)).fetchSemanticsNodes().isEmpty() }
        onNode(row(strings.about)).assertIsDisplayed()
        // Back from the section goes to the list, not to the section opened before it.
        onNodeWithText(strings.theme).assertDoesNotExist()
    }

    /** The list's row named [label]; the detail's title says the same but is no button. */
    private fun row(label: String) = hasText(label) and hasClickAction()

    private fun selectedRow(label: String) = isSelected() and hasText(label)

    @Test
    fun theListsRowsOpenTheirScreensAndAboutOpensTheLicencesPlaceholder() = runComposeUiTest {
        show(COMPACT_DP, SettingsRoute)

        awaitText(strings.about)
        onNodeWithText(strings.about).performClick()
        waitUntil { onAllNodes(hasText(strings.licences)).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText(strings.aboutLine).assertIsDisplayed()

        onNodeWithText(strings.licences).performClick()
        waitUntil { onAllNodes(hasText(strings.aboutLine)).fetchSemanticsNodes().isEmpty() }
        // The placeholder has its title and Back, and no licences button.
        onAllNodes(hasText(strings.licences)).assertCountEquals(1)

        onNodeWithContentDescription(strings.back).performClick()
        waitUntil { onAllNodes(hasText(strings.aboutLine)).fetchSemanticsNodes().isNotEmpty() }
    }

    /** The row opens the screen on the app's own graph, and a new app has nothing stored. */
    @Test
    fun whatIsStoredOpensFromItsRowAndCountsTheEmptyStore() = runComposeUiTest {
        show(COMPACT_DP, SettingsRoute)

        awaitText(strings.stored.title)
        onNodeWithText(strings.stored.title).performClick()
        awaitText(strings.stored.checkIns)
        onNodeWithText(strings.stored.checkIns).assertTextEquals(strings.stored.checkIns, "0")

        onNodeWithContentDescription(strings.back).performClick()
        awaitText(strings.about)
    }

    /** The row opens the screen on the app's own graph. The preview is not opened: it waits for the logging choice. */
    @Test
    fun logsAndReportsOpensFromItsRow() = runComposeUiTest {
        show(COMPACT_DP, SettingsRoute)

        awaitText(strings.logs.title)
        onNodeWithText(strings.logs.title).performClick()
        awaitText(strings.logs.footer)
        onNodeWithText(strings.logs.keepLogOn).assertExists()

        onNodeWithContentDescription(strings.back).performClick()
        awaitText(strings.about)
    }

    /** Opened from the crash offer, the preview opens by itself, once: closed, it stays closed. */
    @Test
    fun logsOpenedForTheReportOpenItsPreviewOnce() = runComposeUiTest {
        show(COMPACT_DP, SettingsRoute, LogsRoute(openReport = true))
        awaitText(strings.logs.footer)
        val preview = hasText(strings.logs.empty) or hasText(strings.logs.previewLine)
        waitUntil { onAllNodes(preview).fetchSemanticsNodes().isNotEmpty() }

        val close = (hasText(strings.logs.cancel) or hasText(strings.close)) and hasClickAction()
        onAllNodes(close).onFirst().performClick()
        waitForIdle()
        // A round trip through the same store after the close, so a second opening would have arrived by now.
        assertEquals(LOGGING_OFF, choose(SettingKey.LoggingEnabled, strings.logs.keepLog))
        waitForIdle()

        onAllNodes(preview).assertCountEquals(0)
    }

    /** The switch writes the text the app's start reads back. */
    @Test
    fun theLogSwitchWritesTheTextTheAppReadsBack() = runComposeUiTest {
        show(COMPACT_DP, SettingsRoute, LogsRoute())
        awaitText(strings.logs.footer)

        assertEquals(LOGGING_OFF, choose(SettingKey.LoggingEnabled, strings.logs.keepLog))
        assertEquals(LOGGING_ON, choose(SettingKey.LoggingEnabled, strings.logs.keepLog))
    }

    @Test
    fun appearanceWritesEachChoiceAsTheTextTheAppReadsBack() = runComposeUiTest {
        show(COMPACT_DP, SettingsRoute, AppearanceRoute)
        awaitText(strings.theme)

        assertEquals(ThemeMode.Dark, themeModeOf(choose(SettingKey.ThemeMode, strings.themeDark)))
        assertEquals(ThemeMode.Light, themeModeOf(choose(SettingKey.ThemeMode, strings.themeLight)))
        assertEquals(MotionMode.Reduced, motionModeOf(choose(SettingKey.MotionMode, strings.motionReduced)))
        assertEquals(MotionMode.Full, motionModeOf(choose(SettingKey.MotionMode, strings.motionFull)))
        assertEquals(
            DisplaySizeMode.Compact,
            displaySizeModeOf(choose(SettingKey.DisplaySize, strings.displaySizeCompact)),
        )
        assertEquals(
            DisplaySizeMode.Default,
            displaySizeModeOf(choose(SettingKey.DisplaySize, strings.displaySizeDefault)),
        )
    }

    @Test
    fun theLanguageSheetWritesTheTextTheAppReadsBack() = runComposeUiTest {
        show(COMPACT_DP, SettingsRoute, AppearanceRoute)
        awaitText(strings.theme)

        onNodeWithText(strings.language).performClick()
        waitUntil { onAllNodes(hasText(AppLanguage.Arabic.ownName)).fetchSemanticsNodes().isNotEmpty() }
        val language = written(SettingKey.Language) { onNodeWithText(AppLanguage.Arabic.ownName).performClick() }

        assertEquals(LanguageChoice.Arabic, languageChoiceOf(language))
    }

    private fun ComposeUiTest.awaitText(text: String) {
        waitUntil { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Taps the row named [label] and returns the text the store holds for [key] once it has changed. */
    private fun ComposeUiTest.choose(key: SettingKey, label: String): String? =
        written(key) { onNodeWithText(label).performClick() }

    /** Runs [act] and returns the text [store] holds for [key] after it has changed from what it was. */
    private fun ComposeUiTest.written(key: SettingKey, act: () -> Unit): String? {
        waitUntil { latest[key] != null }
        val before = assertIs<Outcome.Success<String?>>(latest[key]).value
        act()
        waitUntil { (latest[key] as? Outcome.Success<String?>)?.value != before }
        return assertIs<Outcome.Success<String?>>(latest[key]).value
    }

    /** The app's host with the settings entries over [stack], in a window [widthDp] wide. */
    private fun ComposeUiTest.show(widthDp: Int, vararg stack: NavKey) {
        val navigator = koin.get<AppNavigator>()
        navigator.restore(NavigationSnapshot(listOf(stack.toList())))
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = viewModels
        }
        val window = SettingsTestWindow(widthDp, density.density)
        setContent {
            val store = koin.get<SettingsStore>()
            for (key in WATCHED) LaunchedEffect(key) { store.observe(key).collect { latest[key] = it } }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalWindowInfo provides window) {
                AppTheme(darkTheme = false, reducedMotion = true) {
                    AppWindowSizeProvider(currentAppWindowSize()) {
                        AppNavHost(navigator = navigator, goBackFrom = navigator::goBackFrom) {
                            todayEntries()
                            settingsEntries()
                        }
                    }
                }
            }
        }
        waitForIdle()
    }
}

/** A window of [widthDp] by [HEIGHT_DP], in pixels at the test's density. */
private class SettingsTestWindow(widthDp: Int, density: Float) : WindowInfo {
    override val isWindowFocused: Boolean = true
    override val containerSize: IntSize = IntSize((widthDp * density).toInt(), (HEIGHT_DP * density).toInt())
}
