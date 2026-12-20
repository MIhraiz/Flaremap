package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.SettingKey
import com.raddware.flaremap.core.data.onboarding.OnboardingProgress
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.people.PersonDetails
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.logging.LogTag
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.navigation.NavigationSnapshot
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

/** ADR 0014, decision 4: which root the app starts on, and what it follows after that. */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, advanceTimeBy, UnconfinedTestDispatcher
class StartFollowerTest {
    private val settings = FakeSettingsStore()
    private val people = FakePersonRepository()
    private val logger = RecordingLogger()
    private val onboardingAlone = listOf(listOf<NavKey>(OnboardingRoute))
    private val todayAlone = listOf(listOf(StartRoute))

    private val storage: Outcome<StartPoint> = Outcome.Failure(AppError.Storage)
    private val app: Outcome<StartPoint> = Outcome.Success(StartPoint.App)
    private val nobody: Outcome<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))
    private val unfinished: Outcome<StartPoint> =
        Outcome.Success(StartPoint.Onboarding(OnboardingStep.Trackers, nobody = false))

    private fun TestScope.navigator(vararg stacks: List<NavKey>): AppNavigator =
        AppNavigator(TestAppDispatchers(testScheduler)).also {
            if (stacks.isNotEmpty()) it.restore(NavigationSnapshot(stacks.toList()))
        }

    private val AppNavigator.stacks: List<List<NavKey>> get() = snapshot().stacks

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
            val follower = StartFollower(ScriptedProgress(MutableStateFlow(start)), navigator, logger)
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
            val follower = StartFollower(ScriptedProgress(MutableStateFlow(start)), navigator, logger)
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

    @Test
    fun aFailedFirstReadIsTheStartErrorAndIsReadAgainAfterThePause() = runTest {
        val progress = ScriptedProgress(flowOf(storage), flowOf(storage), MutableStateFlow(app))
        val navigator = navigator(listOf(StartRoute, SettingsRoute))
        val follower = StartFollower(progress, navigator, logger)
        follow(follower)
        assertEquals(StartState.Failed, follower.state.value)
        assertEquals(listOf(listOf(StartRoute, SettingsRoute)), navigator.stacks, "never taken for nobody")

        advanceTimeBy(SETTING_READ_PAUSE - 1.milliseconds)
        runCurrent()
        assertEquals(1, progress.reads, "not before the pause")
        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(2, progress.reads)
        assertEquals(StartState.Failed, follower.state.value, "it failed again")

        advanceTimeBy(SETTING_READ_PAUSE)
        runCurrent()
        assertEquals(StartState.Decided, follower.state.value)
        assertEquals(listOf(listOf(StartRoute, SettingsRoute)), navigator.stacks)
        assertEquals(listOf(UNREADABLE), logger.entries, "two failures in a row are one run")
    }

    /** A store that never opens would otherwise log every pause; a read that works ends the run. */
    @Test
    fun aRunOfFailedReadsIsLoggedOnceAndAgainAfterAReadWorked() = runTest {
        val progress = ScriptedProgress(flowOf(storage), flowOf(storage), flowOf(app, storage), flowOf(storage))
        val follower = StartFollower(progress, navigator(), logger)
        follow(follower)
        repeat(3) {
            advanceTimeBy(SETTING_READ_PAUSE)
            runCurrent()
        }

        assertEquals(4, progress.reads, "every scripted read was made")
        assertEquals(listOf(UNREADABLE, UNREADABLE), logger.entries)
    }

    /** The same for a follower that starts again with the root while the reads still fail. */
    @Test
    fun aRestartDuringARunOfFailuresLogsNothingNew() = runTest {
        val follower = StartFollower(ScriptedProgress(flowOf(storage)), navigator(), logger)
        follow(follower).cancel()
        runCurrent()

        follow(follower)

        assertEquals(listOf(UNREADABLE), logger.entries)
    }

    @Test
    fun tryAgainReadsAtOnceAndManyTapsReadTwiceAtMost() = runTest {
        val progress = ScriptedProgress(flowOf(storage), flowOf(storage), flowOf(storage), MutableStateFlow(app))
        val follower = StartFollower(progress, navigator(), logger)
        follow(follower)

        repeat(5) { follower.tryAgain() }
        runCurrent()
        assertEquals(3, progress.reads, "one for the tap that ended the pause, one for all after it")
        assertEquals(StartState.Failed, follower.state.value)

        follower.tryAgain()
        runCurrent()
        assertEquals(4, progress.reads)
        assertEquals(StartState.Decided, follower.state.value)
    }

    @Test
    fun aLaterFailureKeepsTheAppAndTheNextReadStillSeesThatNobodyIsLeft() = runTest {
        val progress = ScriptedProgress(flowOf(app, storage), MutableStateFlow(nobody))
        val navigator = navigator(listOf(StartRoute, SettingsRoute))
        val follower = StartFollower(progress, navigator, logger)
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
        follow(StartFollower(progress, navigator, logger))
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
            val follower = StartFollower(progress, navigator, logger)
            follow(follower).cancel()
            runCurrent()

            follow(follower)

            assertEquals(2, progress.reads)
            assertEquals(shownAfter, navigator.stacks, "$start with $shownBefore shown")
            assertEquals(StartState.Decided, follower.state.value)
        }
    }
}

private val UNREADABLE = RecordingLogger.Entry(RecordingLogger.Level.Warn, LogTag.App, StartEvent.StartUnreadable)

/** Each [observeStart] gives the next of [collections], and the last one again after that. */
private class ScriptedProgress(private vararg val collections: Flow<Outcome<StartPoint>>) : OnboardingProgress {
    var reads = 0
        private set

    override fun observeStart(): Flow<Outcome<StartPoint>> = collections[minOf(reads++, collections.lastIndex)]

    override suspend fun moveTo(step: OnboardingStep): Outcome<Unit> = Outcome.Success(Unit)

    override suspend fun finish(): Outcome<Unit> = Outcome.Success(Unit)
}
