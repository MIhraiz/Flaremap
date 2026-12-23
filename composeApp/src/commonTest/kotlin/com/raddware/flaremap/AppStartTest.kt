package com.raddware.flaremap

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.CrashRecorder
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeOnboardingProgress
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.deleteEveryone
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import com.raddware.flaremap.feature.today.api.TodayRoute
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Where the app starts, on its own root and graph with stand-in entries (ADR 0014, decisions 1 and 4): the start is
 * read behind the logo, and only its own screen is ever composed. The first three read the real database; the failures
 * and the deletion of everyone, which nothing in the app can do yet, come from the fake.
 */
class AppStartTest {
    private lateinit var koin: Koin
    private val people = FakePersonRepository()
    private val progress = FakeOnboardingProgress(people, FakeSettingsStore())
    private val composed = mutableListOf<NavKey>()
    private val input = DirectNavigationEventInput()
    private var reachedPlatform = 0
    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @BeforeTest
    fun start() {
        koin = startTestApp()
    }

    @AfterTest
    fun stop() {
        stopTestApp()
    }

    @Test
    fun aFirstInstallShowsOnboardingAloneAndNeverToday() = runComposeUiTest {
        show()

        onNodeWithText(ONBOARDING).assertIsDisplayed()
        onAllNodes(isTab).assertCountEquals(0)
        assertEquals(setOf<NavKey>(OnboardingRoute), composed.toSet())
    }

    /** The process ended at the trackers step with another screen saved: onboarding, whose Store reads the step. */
    @Test
    fun anUnfinishedOnboardingIsShownAgainInPlaceOfTheSavedScreens() = runComposeUiTest {
        koin.seedPerson()
        assertEquals(Outcome.Success(Unit), koin.get<OnboardingProgress>().moveTo(OnboardingStep.Trackers))
        koin = restartTestApp()
        navigator().restore(NavigationSnapshot(listOf(listOf(TodayRoute, SettingsRoute))))
        show()

        onNodeWithText(ONBOARDING).assertIsDisplayed()
        assertEquals(setOf<NavKey>(OnboardingRoute), composed.toSet())
    }

    @Test
    fun withAPersonTheSavedScreensComeBackAndOnboardingIsNeverShown() = runComposeUiTest {
        koin.seedPerson()
        koin = restartTestApp()
        val stacks = listOf(listOf(TodayRoute), listOf(IllnessesRoute))
        navigator().restore(NavigationSnapshot(stacks))
        show()

        onNodeWithText(ILLNESSES).assertIsDisplayed()
        assertEquals(stacks, navigator().snapshot().stacks)
        assertTrue(OnboardingRoute !in composed)
    }

    /**
     * S910: the error in place of every screen; it counts as the app's first frame. It is in the device's language,
     * English here, whatever is stored (S1072), and keeps it although the stored one is read meanwhile (S1084).
     */
    @Test
    fun dataThatCannotBeOpenedIsAnErrorAndTryAgainOpensItNow() = runComposeUiTest {
        koin.get<SettingsStore>().put(SettingKey.Language, LANGUAGE_ARABIC)
        koin.get<LanguageSetting>().language.first { it == AppLanguage.Arabic }
        people.create(SAM)
        show(fakeStart(REFUSED))

        val error = hasText(DID_NOT_LOAD)
        onNode(error).assertIsDisplayed()
        // S1006: no desktop shortcut acts behind it.
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.get<ShellStore>().state.value.hiddenFor.isNotEmpty() }
        assertEquals(setOf(ShellHideReason.StartError), koin.get<ShellStore>().state.value.hiddenFor)
        onAllNodes(isTab).assertCountEquals(0)
        assertEquals(emptyList(), composed)

        val before = mainClock.currentTime
        onNode(hasText(EnglishAppStrings.ui.retry) and hasClickAction()).performClick()
        waitUntil(timeoutMillis = WAIT_MILLIS) { composed.isNotEmpty() }

        assertTrue(mainClock.currentTime - before < SETTING_READ_PAUSE.inWholeMilliseconds, "not after the pause")
        onNodeWithText(TODAY).assertIsDisplayed()
        onAllNodes(error).assertCountEquals(0)
        assertEquals(setOf<NavKey>(TodayRoute), composed.toSet())
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.get<ShellStore>().state.value.isShown }
    }

    /** S1005, as on Android: no second Back is asked for, because the message for it would not be seen. */
    @Test
    fun backOnTheStartErrorReachesThePlatformAtOnce() = runComposeUiTest {
        show(fakeStart(REFUSED), leavesAppAtRoot = true)

        runOnUiThread { input.backCompleted() }
        waitForIdle()

        assertEquals(1, reachedPlatform)
    }

    /** The same Back once the app is shown is kept for the message, so the one above is the start error's own. */
    @Test
    fun backOnTheStartScreenIsNotGivenToThePlatformAtOnce() = runComposeUiTest {
        people.create(SAM)
        show(fakeStart(), leavesAppAtRoot = true)

        mainClock.autoAdvance = false
        runOnUiThread { input.backCompleted() }
        mainClock.advanceTimeByFrame()

        assertEquals(0, reachedPlatform)
    }

    @Test
    fun onceNobodyIsLeftOnboardingTakesThePlaceOfEveryScreen() = runComposeUiTest {
        people.create(SAM)
        navigator().restore(NavigationSnapshot(listOf(listOf(TodayRoute), listOf(IllnessesRoute))))
        show(fakeStart())
        onNodeWithText(ILLNESSES).assertIsDisplayed()

        people.deleteEveryone()

        waitUntil(timeoutMillis = WAIT_MILLIS) { navigator().backStackFlow.value == listOf<NavKey>(OnboardingRoute) }
        waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(isTab).fetchSemanticsNodes().isEmpty() }
        onNodeWithText(ONBOARDING).assertIsDisplayed()
        onNodeWithText(ILLNESSES).assertDoesNotExist()
    }

    /** The last run's crash record waits behind the start error and is offered once Today shows (ADR 0008). */
    @Test
    fun aCrashRecordWaitsBehindTheStartErrorAndIsOfferedOnceTodayShows() = runComposeUiTest {
        recordCrash()
        people.create(SAM)
        show(fakeStart(REFUSED))
        onNodeWithText(DID_NOT_LOAD).assertIsDisplayed()
        untilOffered()
        onAllNodes(hasText(EnglishCrashOffer.title)).assertCountEquals(0)

        onNode(hasText(EnglishAppStrings.ui.retry) and hasClickAction()).performClick()

        waitUntil(timeoutMillis = WAIT_MILLIS) {
            onAllNodes(hasText(EnglishCrashOffer.title)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText(TODAY).assertExists()
    }

    /** Onboarding hides the shell, and the crash record is never offered over it (ADR 0008). */
    @Test
    fun aCrashRecordIsNeverOfferedOverOnboarding() = runComposeUiTest {
        recordCrash()
        show()
        onNodeWithText(ONBOARDING).assertIsDisplayed()

        untilOffered()

        onAllNodes(hasText(EnglishCrashOffer.title)).assertCountEquals(0)
    }

    private fun recordCrash() {
        assertEquals(Outcome.Success(Unit), koin.get<CrashRecorder>().record(IllegalStateException("last run")))
    }

    /** Waits until the offer's Store has the record, so only where it may show keeps it back. */
    private fun ComposeUiTest.untilOffered() {
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.get<CrashOfferStore>().state.value.isOffered }
        waitForIdle()
    }

    private fun navigator(): AppNavigator = koin.get<AppNavigator>()

    /** A start over the fakes whose data is in [first]; the next attempt opens it. The error's Store follows it too. */
    private fun fakeStart(first: DataState = OPENED) =
        StartFollower(FakeDataOpening(first, OPENED), koin.get(), progress, navigator(), koin.get())
            .also { koin.declare(it) }

    private fun ComposeUiTest.show(
        start: StartFollower = koin.get<StartFollower>(),
        leavesAppAtRoot: Boolean = false,
    ) {
        val systemBack = object : SystemBack {
            override val leavesAppAtRoot = leavesAppAtRoot
        }
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                BackInput()
                NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { reachedPlatform++ }
                AppRoot(entries, start = start, systemBack = systemBack)
            }
        }
        waitUntil(timeoutMillis = WAIT_MILLIS) { koin.isAppShown() }
        waitForIdle()
    }

    @Composable
    private fun BackInput() {
        val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
        DisposableEffect(dispatcher) {
            dispatcher?.addInput(input)
            onDispose { dispatcher?.removeInput(input) }
        }
    }

    private val entries: EntryProviderScope<NavKey>.() -> Unit = {
        entry<TodayRoute> { route ->
            SideEffect { composed += route }
            BasicText(TODAY)
        }
        entry<IllnessesRoute> { route ->
            SideEffect { composed += route }
            BasicText(ILLNESSES)
        }
        entry<SettingsRoute> { route -> SideEffect { composed += route } }
        entry<OnboardingRoute> { route ->
            SideEffect { composed += route }
            BasicText(ONBOARDING)
        }
    }

    private companion object {
        const val TODAY = "Stand-in for Today"
        const val ILLNESSES = "Stand-in for Illnesses"
        const val ONBOARDING = "Stand-in for onboarding"
        const val WAIT_MILLIS = 5_000L
        val OPENED = DataState.Opened(StartPoint.App)
        val REFUSED = DataState.Refused(StorageCause.NotKnown, detail = null)
        val DID_NOT_LOAD = EnglishStartError.words(StorageCause.NotKnown).title
        val SAM = PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me)
    }
}
