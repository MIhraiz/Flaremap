package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.BuildInfo
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.CrashRecorder
import com.raddware.flaremap.core.toast.Toast
import com.raddware.flaremap.core.toast.Toaster
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.illnesses.impl.illnessesStrings
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The shell on the whole root: the pill and the quick-log button on a compact window (plan S3). */
@OptIn(ExperimentalTestApi::class)
class AppShellTest {
    private lateinit var koin: Koin

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        stopTestApp()
    }

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun withApp(
        widthDp: Int = COMPACT_WIDTH,
        language: AppLanguage = AppLanguage.English,
        entries: EntryProviderScope<NavKey>.() -> Unit = appEntries,
        displaySize: String = DISPLAY_SIZE_DEFAULT,
        block: suspend ComposeUiTest.() -> Unit,
    ) = runComposeUiTest {
        koin.seedPerson()
        koin.get<SettingsStore>().put(SettingKey.Language, storedTextOf(language))
        // The sizes these tests expect are the Default density's, whatever the platform's Automatic gives.
        koin.get<SettingsStore>().put(SettingKey.DisplaySize, displaySize)
        koin = restartTestApp()
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            val window = object : WindowInfo {
                override val isWindowFocused: Boolean = true
                override val containerSize: IntSize = IntSize((widthDp * density.density).toInt(), HEIGHT_PX)
            }
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides owner,
                LocalWindowInfo provides window,
            ) {
                AppRoot(entries)
            }
        }
        // The first frame waits for the start-up read of the settings and of the start.
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }
        block()
    }

    private fun ComposeUiTest.untilRail(quickLog: String = EnglishShellStrings.quickLog) {
        waitUntil(timeoutMillis = WAIT_MILLIS) {
            onAllNodes(hasContentDescription(quickLog)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun ComposeUiTest.untilNoRail() {
        waitUntil(timeoutMillis = WAIT_MILLIS) {
            onAllNodes(hasContentDescription(EnglishShellStrings.quickLog)).fetchSemanticsNodes().isEmpty()
        }
    }

    /**
     * Waits for the navigator only. The shell follows it in later turns of the main dispatcher, which
     * [ComposeUiTest.waitForIdle] does not wait for, so a test that reads the pill or the rail waits for that too.
     */
    private fun ComposeUiTest.untilDestination(root: NavKey) {
        val navigator = koin.get<AppNavigator>()
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.activeDestination.value == root }
    }

    private fun ComposeUiTest.untilPill() {
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(isTab).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.untilNoPill() {
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(isTab).fetchSemanticsNodes().isEmpty() }
    }

    /** Waits until the shell has seen what is [above] the root, for a test of what does not change then. */
    private fun ComposeUiTest.untilShellSees(above: ShellAbove) {
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.get<ShellStore>().state.value.above == above }
        waitForIdle()
    }

    /** The last run's crash record, with the log on, is offered over Today at the start (ADR 0008, F2). */
    @Test
    fun aKeptCrashRecordIsOfferedOverToday() {
        assertEquals(Outcome.Success(Unit), koin.get<CrashRecorder>().record(IllegalStateException("last run")))
        withApp {
            waitUntil(timeoutMillis = WAIT_MILLIS) {
                onAllNodes(hasText(EnglishCrashOffer.title)).fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    /** The offer is for Today's own screen: a check-in open over Today hides it, and it is back once that closes. */
    @Test
    fun aKeptCrashRecordIsNotOfferedOverACheckIn() {
        assertEquals(Outcome.Success(Unit), koin.get<CrashRecorder>().record(IllegalStateException("last run")))
        withApp {
            val navigator = koin.get<AppNavigator>()
            val offer = hasText(EnglishCrashOffer.title)
            waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(offer).fetchSemanticsNodes().isNotEmpty() }

            navigator.openCheckIn()
            untilShellSees(ShellAbove.Forms)
            assertIs<CheckInRoute>(navigator.backStackFlow.value.last())
            onAllNodes(offer).assertCountEquals(0)

            navigator.goBackFrom { it is CheckInRoute }
            waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(offer).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    /** The app starts on Today, which is a destination's root, so the pill is there without a switch (ADR 0014). */
    @Test
    fun theStartScreenShowsThePillWithTodaySelected() = withApp {
        untilPill()

        onNode(isTab and hasText(EnglishShellStrings.navToday)).assertIsSelected()
        onNodeWithContentDescription(EnglishShellStrings.quickLog).assertIsDisplayed()
    }

    /** Owner, 2026-12-07/10: a screen that is no destination's root, such as Settings, is full screen with no pill. */
    @Test
    fun aScreenThatIsNoDestinationShowsNoPill() = withApp {
        untilPill()
        koin.get<AppNavigator>().navigate(SettingsRoute)
        untilNoPill()

        onAllNodes(isTab).assertCountEquals(0)
        onAllNodes(hasContentDescription(EnglishShellStrings.quickLog)).assertCountEquals(0)
    }

    @Test
    fun aDestinationRootShowsThePillWithItsTabSelectedAndTheQuickLogButton() = withApp {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        onNode(isTab and hasText(EnglishShellStrings.navToday)).assertIsSelected()
        onNodeWithContentDescription(EnglishShellStrings.navIllnesses).assertIsDisplayed()
        onNodeWithContentDescription(EnglishShellStrings.quickLog).assertIsDisplayed()
    }

    @Test
    fun pickingATabSwitchesTheDestination() = withApp {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        onNodeWithContentDescription(EnglishShellStrings.navIllnesses).performClick()

        untilDestination(IllnessesRoute)
        val illnessesTab = isTab and hasText(EnglishShellStrings.navIllnesses)
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(illnessesTab).fetchSemanticsNodes().isNotEmpty() }
        onNode(illnessesTab).assertIsSelected()
    }

    @Test
    fun theQuickLogOpensTheCheckInWithNoPill() = withApp {
        val navigator = koin.get<AppNavigator>()
        navigator.switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        onNodeWithContentDescription(EnglishShellStrings.quickLog).performClick()

        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.lastOrNull() is CheckInRoute }
        untilNoPill()
        assertIs<CheckInRoute>(navigator.backStackFlow.value.last())
        onAllNodes(isTab).assertCountEquals(0)
    }

    /** `DESIGN_SYSTEM.md` 9.3: the floating rail at Medium and Expanded, with the quick-log button on top (S4). */
    @Test
    fun aMediumAndAnExpandedWindowShowTheFloatingRail() {
        for (width in listOf(MEDIUM_WIDTH, EXPANDED_WIDTH)) {
            withApp(widthDp = width) {
                koin.get<AppNavigator>().switchTo(TodayRoute)
                untilDestination(TodayRoute)
                untilRail()

                // Today's own title says "Today" too.
                onNode(isTab and hasText(EnglishShellStrings.navToday)).assertIsDisplayed()
                onNodeWithText(EnglishShellStrings.navIllnesses).assertIsDisplayed()
                onNodeWithContentDescription(EnglishShellStrings.quickLog).assertIsDisplayed()
                onAllNodes(hasText(EnglishShellStrings.quickLogShort), useUnmergedTree = true).assertCountEquals(0)
            }
        }
    }

    /** From 1200dp the docked rail, with the extended quick-log button named "Log" and spoken "Quick log" (S4). */
    @Test
    fun aLargeWindowShowsTheDockedRailWithTheExtendedQuickLog() = withApp(widthDp = LARGE_WIDTH) {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilRail()

        onNodeWithText(EnglishShellStrings.navIllnesses).assertIsDisplayed()
        onNodeWithText(EnglishShellStrings.quickLogShort, useUnmergedTree = true).assertIsDisplayed()
        onNodeWithContentDescription(EnglishShellStrings.quickLog).assertIsDisplayed()
    }

    @Test
    fun pickingARailItemSwitchesTheDestinationAndTheQuickLogOpensCheckIn() = withApp(widthDp = MEDIUM_WIDTH) {
        val navigator = koin.get<AppNavigator>()
        navigator.switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilRail()

        onNodeWithText(EnglishShellStrings.navIllnesses).performClick()
        untilDestination(IllnessesRoute)
        untilRail()
        onNodeWithContentDescription(EnglishShellStrings.quickLog).performClick()

        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.lastOrNull() is CheckInRoute }
    }

    /** The rail is on the leading edge: the left in Latin scripts, the right in Arabic (DS 9.3, UI-05). */
    @Test
    fun theRailIsOnTheLeadingEdge() {
        val sides = AppLanguage.entries.associateWith { language ->
            var onLeft: Boolean? = null
            withApp(widthDp = MEDIUM_WIDTH, language = language) {
                koin.get<AppNavigator>().switchTo(TodayRoute)
                untilDestination(TodayRoute)
                val quickLog = shellStrings(language).quickLog
                untilRail(quickLog)
                val bounds = onNodeWithContentDescription(quickLog).getUnclippedBoundsInRoot()
                val root = onRoot().getUnclippedBoundsInRoot()
                onLeft = (bounds.left + bounds.right) < (root.left + root.right)
            }
            onLeft
        }

        assertEquals(mapOf(AppLanguage.English to true, AppLanguage.Arabic to false), sides)
    }

    /** A change of the stored language changes the text and the side of a shown rail, with no restart (ADR 0012). */
    @Test
    fun aLanguageChangeAppliesToTheShownScreenAtOnce() = withApp(widthDp = MEDIUM_WIDTH) {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilRail()
        assertTrue(railOnLeft(EnglishShellStrings.quickLog), "English: the rail is on the left")

        koin.get<SettingsStore>().put(SettingKey.Language, LANGUAGE_ARABIC)
        untilRail(ArabicShellStrings.quickLog)

        onNodeWithContentDescription(EnglishShellStrings.quickLog).assertDoesNotExist()
        assertFalse(railOnLeft(ArabicShellStrings.quickLog), "Arabic: the rail is on the right")
    }

    private fun ComposeUiTest.railOnLeft(quickLog: String): Boolean {
        val bounds = onNodeWithContentDescription(quickLog).getUnclippedBoundsInRoot()
        val root = onRoot().getUnclippedBoundsInRoot()
        return (bounds.left + bounds.right) < (root.left + root.right)
    }

    /** "Keep it while main shows" (owner, 2026-12-10): the rail stays under the check-in dialog and beside its pane. */
    @Test
    fun aFormKeepsTheRailAtMediumAndExpanded() {
        for (width in listOf(MEDIUM_WIDTH, EXPANDED_WIDTH)) {
            withApp(widthDp = width) {
                val navigator = koin.get<AppNavigator>()
                navigator.switchTo(TodayRoute)
                untilDestination(TodayRoute)
                untilRail()
                onNodeWithContentDescription(EnglishShellStrings.quickLog).performClick()
                waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.lastOrNull() is CheckInRoute }
                untilShellSees(ShellAbove.Forms)

                onNodeWithText(EnglishShellStrings.navIllnesses).assertIsDisplayed()
                onNodeWithContentDescription(EnglishShellStrings.quickLog).assertIsDisplayed()
            }
        }
    }

    /** A screen that replaces the root hides the rail, as it hides the pill. */
    @Test
    fun aFullScreenPushShowsNoRail() = withApp(widthDp = MEDIUM_WIDTH) {
        val navigator = koin.get<AppNavigator>()
        navigator.switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilRail()

        navigator.navigate(IllnessesRoute)
        untilNoRail()
    }

    /** At Medium a detail replaces its list, so the rail hides; at Expanded it is beside the list, so it stays. */
    @Test
    fun aDetailHidesTheRailAtMediumAndKeepsItAtExpanded() {
        val shown = listOf(MEDIUM_WIDTH, EXPANDED_WIDTH).associateWith { width ->
            var railShown = false
            withApp(widthDp = width) {
                val navigator = koin.get<AppNavigator>()
                navigator.switchTo(IllnessesRoute)
                untilDestination(IllnessesRoute)
                untilRail()
                navigator.navigate(IllnessDetailRoute("a"))
                waitUntil(timeoutMillis = WAIT_MILLIS) {
                    navigator.backStackFlow.value.lastOrNull() is IllnessDetailRoute
                }
                untilShellSees(ShellAbove.Details)
                if (width == MEDIUM_WIDTH) untilNoRail()
                railShown =
                    onAllNodes(hasContentDescription(EnglishShellStrings.quickLog)).fetchSemanticsNodes().isNotEmpty()
            }
            railShown
        }

        assertEquals(mapOf(MEDIUM_WIDTH to false, EXPANDED_WIDTH to true), shown)
    }

    /** What each screen reads as the space under the pill, on a root, a pushed screen and a medium window. */
    private val probeEntries: EntryProviderScope<NavKey>.() -> Unit = {
        entry<TodayRoute> { InsetProbe("today") }
        entry<CheckInRoute> { InsetProbe("checkin") }
        entry<SettingsRoute> { InsetProbe("settings") }
    }

    @Composable
    private fun InsetProbe(name: String) {
        BasicText(
            "$name inset ${AppTheme.shellBottomInset.value} start ${AppTheme.shellStartInset.value}",
            Modifier.testTag(name),
        )
    }

    private fun ComposeUiTest.inset(name: String): String {
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodesWithTag(name).fetchSemanticsNodes().isNotEmpty() }
        return onNodeWithTag(name).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
    }

    /** Today is the start screen, so its space is there without a switch. */
    @Test
    fun aRootAtCompactGivesItsScreenThePillsSpace() = withApp(entries = probeEntries) {
        waitUntil(timeoutMillis = WAIT_MILLIS) { inset("today") == "today inset 76.0 start 0.0" }

        assertEquals("today inset 76.0 start 0.0", inset("today"))
    }

    @Test
    fun aPushedScreenGetsNoSpaceForAPillThatIsNotThere() = withApp(entries = probeEntries) {
        val navigator = koin.get<AppNavigator>()
        navigator.switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()
        onNodeWithContentDescription(EnglishShellStrings.quickLog).performClick()
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.lastOrNull() is CheckInRoute }

        waitUntil(timeoutMillis = WAIT_MILLIS) { inset("checkin") == "checkin inset 0.0 start 0.0" }
        assertEquals("checkin inset 0.0 start 0.0", inset("checkin"))
    }

    /** The density each Display size gives in the app's window, read as the touch target the theme provides. */
    private val densityProbe: EntryProviderScope<NavKey>.() -> Unit = {
        entry<TodayRoute> { BasicText("target ${AppTheme.spacing.minTouchTarget}", Modifier.testTag("density")) }
    }

    private fun densityOf(displaySize: String): String {
        var text = ""
        withApp(displaySize = displaySize, entries = densityProbe) {
            waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodesWithTag("density").fetchSemanticsNodes().isNotEmpty() }
            text = onNodeWithTag("density").fetchSemanticsNode().config[SemanticsProperties.Text]
                .joinToString { it.text }
        }
        return text
    }

    /** S555: Automatic is Compact on the desktop and Default elsewhere; the two chosen sizes differ from each other. */
    @Test
    fun automaticDisplaySizeFollowsThePlatformAndTheChosenSizesDiffer() {
        val compact = densityOf(DISPLAY_SIZE_COMPACT)
        val default = densityOf(DISPLAY_SIZE_DEFAULT)
        val onDesktop = koin.get<BuildInfo>().platform == DESKTOP_PLATFORM

        assertNotEquals(compact, default)
        assertEquals(if (onDesktop) compact else default, densityOf(DISPLAY_SIZE_AUTOMATIC))
    }

    @Test
    fun aScreenThatIsNoDestinationGetsNoSpace() = withApp(entries = probeEntries) {
        koin.get<AppNavigator>().navigate(SettingsRoute)
        waitUntil(timeoutMillis = WAIT_MILLIS) { inset("settings") == "settings inset 0.0 start 0.0" }

        assertEquals("settings inset 0.0 start 0.0", inset("settings"))
    }

    /** S120: content starts 16dp past the floating rail (112dp) and at the docked rail's edge (220dp). */
    @Test
    fun aRailGivesItsScreenTheStartSpaceAndNoBottomSpace() {
        val seen = listOf(MEDIUM_WIDTH, EXPANDED_WIDTH, LARGE_WIDTH).associateWith { width ->
            var text = ""
            withApp(widthDp = width, entries = probeEntries) {
                koin.get<AppNavigator>().switchTo(TodayRoute)
                untilDestination(TodayRoute)
                waitUntil(timeoutMillis = WAIT_MILLIS) { inset("today") != "today inset 0.0 start 0.0" }
                text = inset("today")
            }
            text
        }

        assertEquals(
            mapOf(
                MEDIUM_WIDTH to "today inset 0.0 start 112.0",
                EXPANDED_WIDTH to "today inset 0.0 start 112.0",
                LARGE_WIDTH to "today inset 0.0 start 220.0",
            ),
            seen,
        )
    }

    /** How far the Illnesses title starts from the leading edge, with the rail shown. */
    private fun illnessesTitleStart(width: Int, language: AppLanguage): Float {
        var start = 0f
        withApp(widthDp = width, language = language) {
            koin.get<AppNavigator>().switchTo(IllnessesRoute)
            untilDestination(IllnessesRoute)
            untilRail(shellStrings(language).quickLog)
            val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
            val title = onNode(hasText(illnessesStrings(language).title) and isHeading).getUnclippedBoundsInRoot()
            val root = onRoot().getUnclippedBoundsInRoot()
            start = if (language == AppLanguage.Arabic) (root.right - title.right).value else title.left.value
        }
        return start
    }

    /** S120: the Illnesses list starts beside the rail, alone at Medium and beside its detail pane from Expanded. */
    @Test
    fun theIllnessesListIsClearOfTheRail() {
        for (language in AppLanguage.entries) {
            val medium = illnessesTitleStart(MEDIUM_WIDTH, language)
            val expanded = illnessesTitleStart(EXPANDED_WIDTH, language)
            val large = illnessesTitleStart(LARGE_WIDTH, language)

            assertTrue(medium >= FLOATING_INSET, "Medium, $language: starts at $medium")
            assertTrue(expanded >= FLOATING_INSET, "Expanded, $language: starts at $expanded")
            assertTrue(large >= DOCKED_INSET, "Large, $language: starts at $large")
        }
    }

    /** 17-b10: beside a rail the toast sits in the content area, clear of the rail (112dp floating, 220dp docked). */
    @Test
    fun aToastBesideARailIsClearOfTheRail() {
        val lefts = listOf(MEDIUM_WIDTH, LARGE_WIDTH).associateWith { width ->
            var left = 0f
            withApp(widthDp = width) {
                koin.get<AppNavigator>().switchTo(TodayRoute)
                untilDestination(TodayRoute)
                untilRail()
                koin.get<Toaster>().show(Toast.Info(ShellMessage.PressBackAgainToExit))
                waitUntil(timeoutMillis = WAIT_MILLIS) {
                    onAllNodes(hasText(EnglishShellStrings.exitHint)).fetchSemanticsNodes().isNotEmpty()
                }
                left = onNodeWithText(EnglishShellStrings.exitHint).getUnclippedBoundsInRoot().left.value
            }
            left
        }

        assertTrue(lefts.getValue(MEDIUM_WIDTH) >= FLOATING_INSET, "Clear of the floating rail: $lefts")
        assertTrue(lefts.getValue(LARGE_WIDTH) >= DOCKED_INSET, "Clear of the docked rail: $lefts")
    }

    /** The shell places the window's toast host (ADR 0011), above the pill. */
    @Test
    fun aToastShowsInTheWindow() = withApp {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()

        koin.get<Toaster>().show(Toast.Info(ShellMessage.PressBackAgainToExit))

        waitUntil(timeoutMillis = WAIT_MILLIS) {
            onAllNodes(hasText(EnglishShellStrings.exitHint)).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, onAllNodes(hasText(EnglishShellStrings.exitHint)).fetchSemanticsNodes().size)
        onNodeWithText(EnglishShellStrings.exitHint).assertIsDisplayed()
    }

    /**
     * ADR 0011, layer amendment as accepted (S656): over the check-in sheet the toast is drawn by the sheet, in a popup
     * above its scrim, and only that copy is in the semantics tree.
     */
    @Test
    fun overTheCheckInSheetTheToastIsDrawnAboveIt() = withApp {
        val navigator = koin.get<AppNavigator>()
        navigator.switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()
        onNodeWithContentDescription(EnglishShellStrings.quickLog).performClick()
        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator.backStackFlow.value.lastOrNull() is CheckInRoute }

        koin.get<Toaster>().show(Toast.Info(ShellMessage.PressBackAgainToExit))

        val overTheSheet = hasText(EnglishShellStrings.exitHint) and hasAnyAncestor(isPopup())
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(overTheSheet).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(1, onAllNodes(hasText(EnglishShellStrings.exitHint)).fetchSemanticsNodes().size)
    }

    /** A toast on screen follows a change of the stored language, as the screen does (ADR 0011 amendment, ADR 0012). */
    @Test
    fun aShownToastChangesLanguageWithTheApp() = withApp {
        koin.get<AppNavigator>().switchTo(TodayRoute)
        untilDestination(TodayRoute)
        untilPill()
        koin.get<Toaster>().show(Toast.Info(ShellMessage.PressBackAgainToExit))
        waitUntil(timeoutMillis = WAIT_MILLIS) {
            onAllNodes(hasText(EnglishShellStrings.exitHint)).fetchSemanticsNodes().isNotEmpty()
        }

        koin.get<SettingsStore>().put(SettingKey.Language, LANGUAGE_ARABIC)

        waitUntil(timeoutMillis = WAIT_MILLIS) {
            onAllNodes(hasText(ArabicShellStrings.exitHint)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText(EnglishShellStrings.exitHint).assertDoesNotExist()
    }

    private companion object {
        const val COMPACT_WIDTH = 400
        const val MEDIUM_WIDTH = 700
        const val EXPANDED_WIDTH = 1000
        const val LARGE_WIDTH = 1300
        const val FLOATING_INSET = 112f
        const val DOCKED_INSET = 220f
        const val HEIGHT_PX = 1600
        const val WAIT_MILLIS = 5_000L
    }
}
