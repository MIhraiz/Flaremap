package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.SettingsStore
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeOnboardingProgress
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.TestAppDispatchers
import com.raddware.flaremap.core.testing.deleteEveryone
import com.raddware.flaremap.feature.illnesses.api.IllnessesRoute
import com.raddware.flaremap.feature.insights.api.InsightsRoute
import com.raddware.flaremap.feature.onboarding.api.OnboardingRoute
import com.raddware.flaremap.feature.settings.api.SettingsRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

/** ADR 0014, decision 4, and ADR 0015, decision 1: which root the app starts on, and what it follows after that. */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, advanceTimeBy, UnconfinedTestDispatcher
class StartFollowerTest {
    private val settings = FakeSettingsStore()
    private val people = FakePersonRepository()
    private val logger = RecordingLogger()
    private val onboardingAlone = listOf(listOf<NavKey>(OnboardingRoute))
    private val todayAlone = listOf(listOf(StartRoute))

    private val storage: Outcome<StartPoint> = Outcome.Failure(AppError.Storage)
    private val app: Outcome.Success<StartPoint> = Outcome.Success(StartPoint.App)
    private val nobody: Outcome.Success<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))
    private val unfinished: Outcome.Success<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(OnboardingStep.Trackers, nobody = false))

    private val damaged = DataState.Refused(StorageCause.Damaged, detail = null)
    private val inUse = DataState.Refused(StorageCause.InUse, detail = null)
    private val opened = DataState.Opened(StartPoint.App)

    private fun TestScope.navigator(vararg stacks: List<NavKey>): AppNavigator =
        AppNavigator(TestAppDispatchers(testScheduler)).also {
            if (stacks.isNotEmpty()) it.restore(NavigationSnapshot(stacks.toList()))
        }

    private val AppNavigator.stacks: List<List<NavKey>> get() = snapshot().stacks

    /** [progress] is followed after the start, which comes from [opening]; the settings are read unless given. */
    private fun TestScope.follower(
        progress: OnboardingProgress,
        navigator: AppNavigator = navigator(),
        opening: DataOpening = FakeDataOpening(),
        startup: StartupSettings = startup(FakeSettingsStore(), FakeDataOpening()),
    ) = StartFollower(opening, startup, progress, navigator, logger)

    private fun TestScope.startup(store: SettingsStore, opening: DataOpening): StartupSettings = StartupSettings(
        opening,
        LanguageSetting(store, opening, FakeDeviceLanguage("en")),
        ThemeSetting(store, opening),
        MotionSetting(store, opening, FakeSystemReducedMotion()),
        DisplaySizeSetting(store, opening, buildInfoOf("Desktop")),
        backgroundScope,
    ).also { it.start() }

    private fun TestScope.follow(follower: StartFollower): Job {
        val job = backgroundScope.launch { follower.follow() }
        runCurrent()
        return job
    }

    private suspend fun createPerson() {
        people.create(PersonDetails("Sam", Accent.Blue, IdentityShape.Square, Relation.Me))
    }

    /** The rows of the start: what is stored, the stacks that came back, and the stacks the app is shown with. */
    @Test
    fun theFirstStartPutsTheNavigatorOnItsRoot() = runTest {
        val settingsOpen = listOf(StartRoute, SettingsRoute)
        val illnesses = listOf(IllnessesRoute)
        val today = listOf(StartRoute)
        val onboarding = listOf(OnboardingRoute)
        val rows = listOf(
            Triple(nobody, listOf(today), onboardingAlone),
            Triple(nobody, listOf(today, illnesses), onboardingAlone),
            Triple(nobody, listOf(onboarding), onboardingAlone),
            Triple(unfinished, listOf(settingsOpen), onboardingAlone),
            Triple(unfinished, listOf(onboarding), onboardingAlone),
            Triple(app, listOf(today), todayAlone),
            Triple(app, listOf(settingsOpen), listOf(settingsOpen)),
            Triple(app, listOf(today, illnesses), listOf(today, illnesses)),
            Triple(app, listOf(onboarding), todayAlone),
        )
        for ((start, restored, shown) in rows) {
            val navigator = navigator(*restored.toTypedArray())
            val opening = FakeDataOpening(DataState.Opened(start.value))
            val follower = follower(ScriptedProgress(MutableStateFlow(start)), navigator, opening)
            follow(follower)

            assertEquals(shown, navigator.stacks, "$start over $restored")
            assertEquals(StartState.Decided, follower.state.value, "$start over $restored")
        }
    }

    /** The gate opens on [StartState.Decided], so a first install never composes Today, nor the other way round. */
    @Test
    fun theStartIsDecidedOnlyOnceTheNavigatorIsOnItsRoot() = runTest {
        for ((start, restored) in listOf(nobody to StartRoute, app to OnboardingRoute)) {
            val navigator = navigator(listOf(restored))
            val opening = FakeDataOpening(DataState.Opened(start.value))
            val follower = follower(ScriptedProgress(MutableStateFlow(start)), navigator, opening)
            val shownWhen = mutableListOf<Pair<StartState, NavKey>>()
            val atOnce = UnconfinedTestDispatcher(testScheduler)
            backgroundScope.launch(atOnce) {
                follower.state.collect { shownWhen += it to navigator.backStack.last() }
            }
            backgroundScope.launch(atOnce) { follower.follow() }
            assertEquals(StartState.Reading, follower.state.value, "the change is queued, not applied")
            runCurrent()

            val root = if (restored == StartRoute) OnboardingRoute else StartRoute
            assertEquals(listOf(StartState.Reading to restored, StartState.Decided to root), shownWhen)
        }
    }

    /** The start that came with the data decides, not a later read of it, which could fail with the data open. */
    @Test
    fun theFirstStartIsTheOneReadWhenTheDataOpened() = runTest {
        val navigator = navigator()
        val opening = FakeDataOpening(DataState.Opened(nobody.value))
        val follower = follower(ScriptedProgress(flowOf(storage)), navigator, opening)
        follow(follower)

        assertEquals(StartState.Decided, follower.state.value)
        assertEquals(onboardingAlone, navigator.stacks)
    }

    /** The app's start makes the first attempt. A second one here would double the wait for a file that is in use. */
    @Test
    fun theFirstAttemptIsWaitedForAndNotMade() = runTest {
        val opening = FakeDataOpening(DataState.NotTried)
        val follower = follower(ScriptedProgress(MutableStateFlow(app)), opening = opening)
        follow(follower)
        advanceTimeBy(SETTING_READ_PAUSE * 3)
        runCurrent()
        assertEquals(StartState.Reading, follower.state.value)

        opening.arrive(inUse)
        runCurrent()

        assertEquals(StartState.Failed(StorageCause.InUse), follower.state.value)
        assertEquals(0, opening.attempts)
    }

    @Test
    fun dataThatCannotBeOpenedIsTheStartErrorAndIsTriedAgainAfterThePause() = runTest {
        val opening = FakeDataOpening(damaged, damaged, opened)
        val progress = ScriptedProgress(MutableStateFlow(app))
        val navigator = navigator(listOf(StartRoute, SettingsRoute))
        val follower = follower(progress, navigator, opening)
        follow(follower)
        assertEquals(StartState.Failed(StorageCause.Damaged), follower.state.value)
        assertEquals(listOf(listOf(StartRoute, SettingsRoute)), navigator.stacks, "never taken for nobody")

        advanceTimeBy(SETTING_READ_PAUSE - 1.milliseconds)
        runCurrent()
        assertEquals(0, opening.attempts, "not before the pause")
        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(1, opening.attempts)
        assertEquals(StartState.Failed(StorageCause.Damaged), follower.state.value, "it was refused again")

        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(StartState.Decided, follower.state.value)
        assertEquals(listOf(listOf(StartRoute, SettingsRoute)), navigator.stacks)
        assertEquals(listOf(warning(StartEvent.DataDamaged)), logger.entries, "two refusals in a row are one run")
    }

    @Test
    fun theCauseShownIsTheLastOneAndEachIsLogged() = runTest {
        val causes = StorageCause.entries.map { DataState.Refused(it, detail = null) }
        val opening = FakeDataOpening(causes.first(), *causes.drop(1).toTypedArray())
        val follower = follower(ScriptedProgress(MutableStateFlow(app)), opening = opening)
        follow(follower)

        for (cause in StorageCause.entries) {
            assertEquals(StartState.Failed(cause), follower.state.value)
            advanceTimeBy(SETTING_READ_PAUSE)
            runCurrent()
        }

        assertEquals(StartEvent.entries.drop(1).map(::warning), logger.entries)
    }

    /** S1084: the app's first frame is in the stored settings after a late open too, so the error stays until then. */
    @Test
    fun afterALateOpenTheErrorStaysUntilTheSettingsAreRead() = runTest {
        val opening = FakeDataOpening(DataState.NotTried, damaged, opened)
        val store = KeyedSettingsStore()
        val progress = ScriptedProgress(MutableStateFlow(app))
        val follower = follower(progress, opening = opening, startup = startup(store, opening))
        follow(follower)
        assertEquals(StartState.Failed(StorageCause.Damaged), follower.state.value)

        backgroundScope.launch { follower.tryAgainNow() }
        runCurrent()
        assertEquals(opened, opening.state.value)
        STARTUP_KEYS.forEach { key ->
            assertEquals(StartState.Failed(StorageCause.Damaged), follower.state.value, "$key not read")
            store.arrive(key, Outcome.Success(null))
            runCurrent()
        }

        assertEquals(StartState.Decided, follower.state.value)
    }

    /** After the start: a store that fails would otherwise log every pause; a read that works ends the run. */
    @Test
    fun aRunOfFailedReadsIsLoggedOnceAndAgainAfterAReadWorked() = runTest {
        val progress = ScriptedProgress(flowOf(storage), flowOf(storage), flowOf(app, storage), flowOf(storage))
        val follower = follower(progress)
        follow(follower)
        repeat(3) {
            advanceTimeBy(SETTING_READ_PAUSE)
            runCurrent()
        }

        assertEquals(4, progress.reads, "every scripted read was made")
        assertEquals(StartState.Decided, follower.state.value)
        assertEquals(List(2) { warning(StartEvent.StartUnreadable) }, logger.entries)
    }

    /** A root that starts again while the data cannot be opened shows the error it had, and tries after the pause. */
    @Test
    fun aRestartDuringARunOfRefusalsLogsNothingNewAndDoesNotTryAtOnce() = runTest {
        val opening = FakeDataOpening(damaged)
        val follower = follower(ScriptedProgress(MutableStateFlow(app)), opening = opening)
        follow(follower).cancel()
        runCurrent()

        follow(follower)

        assertEquals(StartState.Failed(StorageCause.Damaged), follower.state.value)
        assertEquals(0, opening.attempts)
        assertEquals(listOf(warning(StartEvent.DataDamaged)), logger.entries)
    }

    @Test
    fun tryAgainTriesAtOnceAndManyTapsTryTwiceAtMost() = runTest {
        val opening = FakeDataOpening(damaged, damaged, damaged, opened)
        val follower = follower(ScriptedProgress(MutableStateFlow(app)), opening = opening)
        follow(follower)

        repeat(5) { backgroundScope.launch { follower.tryAgainNow() } }
        runCurrent()
        assertEquals(2, opening.attempts, "one for the tap that ended the pause, one for all after it")
        assertEquals(StartState.Failed(StorageCause.Damaged), follower.state.value)

        backgroundScope.launch { follower.tryAgainNow() }
        runCurrent()
        assertEquals(3, opening.attempts)
        assertEquals(StartState.Decided, follower.state.value)
    }

    /** What the start error's busy button waits for: the attempt it asked for, the shown cause included. */
    @Test
    fun tryAgainNowAnswersOnceAnAttemptHasEnded() = runTest {
        val opening = FakeDataOpening(damaged, inUse, opened)
        val follower = follower(ScriptedProgress(MutableStateFlow(app)), opening = opening)
        val answers = mutableListOf<Pair<DataState, StartState>>()
        backgroundScope.launch { answers += follower.tryAgainNow() to follower.state.value }
        runCurrent()
        assertEquals(emptyList(), answers, "nobody follows yet")

        follow(follower)
        assertEquals(listOf<Pair<DataState, StartState>>(inUse to StartState.Failed(StorageCause.InUse)), answers)

        backgroundScope.launch { answers += follower.tryAgainNow() to follower.state.value }
        runCurrent()
        assertEquals(opened, answers.last().first)
        assertEquals(opened, follower.tryAgainNow(), "open data is not tried again")
        assertEquals(2, opening.attempts)
    }

    @Test
    fun aLaterFailureKeepsTheAppAndTheNextReadStillSeesThatNobodyIsLeft() = runTest {
        val progress = ScriptedProgress(flowOf(app, storage), MutableStateFlow(nobody))
        val navigator = navigator(listOf(StartRoute, SettingsRoute))
        val follower = follower(progress, navigator)
        follow(follower)
        assertEquals(StartState.Decided, follower.state.value)
        assertEquals(listOf(listOf(StartRoute, SettingsRoute)), navigator.stacks)
        assertEquals(1, logger.entries.size)

        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(onboardingAlone, navigator.stacks)
        assertEquals(StartState.Decided, follower.state.value)
    }

    /** Over the fakes: everyone deleted, then a run of onboarding, whose finish is not the follower's to act on. */
    @Test
    fun itFollowsOnlyThatNobodyExists() = runTest {
        createPerson()
        val progress = FakeOnboardingProgress(people, settings)
        val navigator = navigator()
        follow(follower(progress, navigator))
        navigator.switchTo(IllnessesRoute)
        navigator.switchTo(InsightsRoute)
        navigator.navigate(SettingsRoute)
        runCurrent()

        progress.moveTo(OnboardingStep.Trackers)
        runCurrent()
        assertEquals(InsightsRoute, navigator.activeDestination.value, "an unfinished step with a person")
        progress.finish()
        runCurrent()

        people.deleteEveryone()
        runCurrent()
        assertEquals(onboardingAlone, navigator.stacks, "nobody")

        progress.moveTo(OnboardingStep.Illnesses)
        createPerson()
        runCurrent()
        assertEquals(onboardingAlone, navigator.stacks, "the first step is finished")
        progress.finish()
        runCurrent()
        assertEquals(null, settings.valueOf(SettingKey.OnboardingStep))
        assertEquals(onboardingAlone, navigator.stacks, "finished, but left only by onboarding itself")
    }

    /** A root that starts again, as after a rotation, starts the following again with the state it had (decision 4). */
    @Test
    fun aRestartAfterTheStartWasDecidedActsOnlyOnNobody() = runTest {
        val settingsOpen = listOf(StartRoute, SettingsRoute)
        val rows = listOf(
            Triple(nobody, settingsOpen, onboardingAlone),
            Triple(nobody, listOf(OnboardingRoute), onboardingAlone),
            Triple(unfinished, settingsOpen, listOf(settingsOpen)),
            Triple(app, listOf(OnboardingRoute), onboardingAlone),
            Triple(app, settingsOpen, listOf(settingsOpen)),
        )
        for ((start, shownBefore, shownAfter) in rows) {
            val first = if (shownBefore.first() == OnboardingRoute) unfinished else app
            val navigator = navigator(shownBefore)
            val progress = ScriptedProgress(MutableStateFlow(first), MutableStateFlow(start))
            val follower = follower(progress, navigator, FakeDataOpening(DataState.Opened(first.value)))
            follow(follower).cancel()
            runCurrent()

            follow(follower)

            assertEquals(2, progress.reads)
            assertEquals(shownAfter, navigator.stacks, "$start with $shownBefore shown")
            assertEquals(StartState.Decided, follower.state.value)
        }
    }
}

private fun warning(event: StartEvent) = RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.App, event)

/** Each [observeStart] gives the next of [collections], and the last one again after that. */
private class ScriptedProgress(private vararg val collections: Flow<Outcome<StartPoint>>) : OnboardingProgress {
    var reads = 0
        private set

    override fun observeStart(): Flow<Outcome<StartPoint>> = collections[minOf(reads++, collections.lastIndex)]

    override suspend fun moveTo(step: OnboardingStep): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun finish(): Outcome<Unit> = Outcome.Success(Unit)
}
