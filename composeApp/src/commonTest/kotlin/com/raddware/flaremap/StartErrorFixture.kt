package com.raddware.flaremap

import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.onboarding.StartPoint
import com.raddware.flaremap.core.data.opening.DataOpening
import com.raddware.flaremap.core.data.opening.DataState
import com.raddware.flaremap.core.data.opening.StorageCause
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.LanguageSource
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.ProblemReport
import com.raddware.flaremap.core.logging.ProblemReports
import com.raddware.flaremap.core.logging.ReportFailure
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.Reducer
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeDataFileCopy
import com.raddware.flaremap.core.testing.FakeDataOpening
import com.raddware.flaremap.core.testing.FakeDataReset
import com.raddware.flaremap.core.testing.FakeFileExport
import com.raddware.flaremap.core.testing.FakeOnboardingProgress
import com.raddware.flaremap.core.testing.FakePersonRepository
import com.raddware.flaremap.core.testing.FakeReportMail
import com.raddware.flaremap.core.testing.FakeSettingsStore
import com.raddware.flaremap.core.testing.FakeUnlockGate
import com.raddware.flaremap.core.testing.RecordingLogger
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.core.testing.TestAppDispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

internal typealias StartErrorHarness =
    StoreHarness<StartErrorState, StartErrorIntent, StartErrorPartial, Nothing>

internal typealias StartErrorTestProcessor =
    Processor<StartErrorIntent, StartErrorState, StartErrorPartial, Nothing>

/** [ProblemReports] that puts what it is given into the email, unmasked; the real one is tested in `core:logging`. */
internal class PlainReports : ProblemReports {
    override fun ofFailure(problem: String, cause: String, failure: ReportFailure) =
        ProblemReport("to", problem, listOf(cause, failure.type, failure.message, failure.frames).joinToString(), null)

    override fun ofLog(log: String, crash: CrashReport?): ProblemReport = error("not the start error's report")
}

/** What the start error's Store is tested with: a real [StartFollower] and [StartFreshConfirmation] over fakes. */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
internal open class StartErrorFixture {
    protected val copies = FakeDataFileCopy()
    protected val reset = FakeDataReset()
    protected val files = FakeFileExport()
    protected val unlock = FakeUnlockGate()
    protected val mail = FakeReportMail()
    protected val shownLanguage = MutableStateFlow(AppLanguage.English)
    protected val languages = object : LanguageSource {
        override val language = shownLanguage
    }

    protected val notKnown = DataState.Refused(StorageCause.NotKnown, detail = null)
    protected val damaged = DataState.Refused(StorageCause.Damaged, detail = null)
    protected val inUse = DataState.Refused(StorageCause.InUse, detail = null)
    protected val pending = DataState.Refused(StorageCause.ResetPending, detail = null)
    protected val opened = DataState.Opened(StartPoint.App)
    protected val nobody = DataState.Opened(StartPoint.Onboarding(OnboardingStep.Name, nobody = true))
    protected val copySaved = StartErrorNotice.CopySaved(copies.fileName)

    protected lateinit var navigator: AppNavigator
    protected lateinit var start: StartFollower
    private lateinit var data: DataOpening
    protected lateinit var confirmation: StartFreshConfirmation

    /** Every State the Store had after its first one, oldest first. */
    protected val states = mutableListOf<StartErrorState>()

    protected val recordingReducer = Reducer<StartErrorState, StartErrorPartial> { state, partial ->
        StartErrorReducer.reduce(state, partial).also { if (it != state) states += it }
    }

    /** The settings are read at once, from data of their own, so only the follower makes attempts on [opening]. */
    protected fun TestScope.follower(opening: DataOpening): StartFollower {
        data = opening
        val settings = FakeSettingsStore()
        val open = FakeDataOpening()
        val startup = StartupSettings(
            open,
            LanguageSetting(settings, open, FakeDeviceLanguage("en")),
            ThemeSetting(settings, open),
            MotionSetting(settings, open, FakeSystemReducedMotion()),
            DisplaySizeSetting(settings, open, buildInfoOf("Desktop")),
            backgroundScope,
        ).also { it.start() }
        navigator = AppNavigator(TestAppDispatchers(testScheduler))
        val progress = FakeOnboardingProgress(FakePersonRepository(), settings)
        return StartFollower(opening, startup, progress, navigator, RecordingLogger())
            .also { confirmation = StartFreshConfirmation(it) }
    }

    /** The error is shown for [opening]'s first state, and follows it. */
    protected fun TestScope.harness(
        opening: DataOpening,
        failFast: Boolean = true,
        policy: (StartErrorIntent) -> IntentPolicy = ::startErrorPolicy,
        late: (StartErrorTestProcessor) -> StartErrorTestProcessor = { it },
    ): StartErrorHarness {
        val follower = follower(opening)
        start = follower
        backgroundScope.launch { follower.follow() }
        val harness = StartErrorHarness(
            this,
            startErrorState(follower.state.value, canSave = true),
            StoreLogic(
                late(processor(follower)),
                recordingReducer,
                policy,
            ),
            failFast,
            startIntents = listOf(StartErrorIntent.ObserveStart),
        )
        runCurrent()
        return harness
    }

    protected fun processor(follower: StartFollower) = StartErrorProcessor(
        follower,
        StartErrorCopy(copies, files),
        reset,
        confirmation,
        StartErrorUnlock(unlock, languages),
        StartErrorReports(data, PlainReports(), mail),
    )

    /** Dispatches as [StartErrorStore] does. */
    protected fun StartErrorHarness.give(intent: StartErrorIntent) = dispatch(confirmation.heard(intent, shown = state))

    protected fun TestScope.send(harness: StartErrorHarness, vararg intents: StartErrorIntent) = intents.forEach {
        harness.give(it)
        runCurrent()
    }

    protected fun TestScope.askToDelete(harness: StartErrorHarness) = send(
        harness,
        StartErrorIntent.OpenQuestion,
        StartErrorIntent.SetUnderstood(true),
        StartErrorIntent.DeleteEverything(),
    )
}
