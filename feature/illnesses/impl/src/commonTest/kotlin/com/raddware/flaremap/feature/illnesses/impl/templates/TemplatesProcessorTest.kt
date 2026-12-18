package com.raddware.flaremap.feature.illnesses.impl.templates

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.mvi.StoreLogic
import com.raddware.flaremap.core.testing.FakeTemplateRepository
import com.raddware.flaremap.core.testing.StoreHarness
import com.raddware.flaremap.feature.illnesses.impl.FakeIllnessesNavigation
import com.raddware.flaremap.feature.illnesses.impl.TestLanguageSource
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The screen's Processor, Reducer and policy on a real Store (StoreHarness), reading the template fake through the real
 * source, with the fake navigation (NAV-02).
 */
class TemplatesProcessorTest {
    private val repository = FakeTemplateRepository(
        offered = listOf(template("eczema", "Eczema", "Itch", "Notes"), template("ibs", "IBS", "Pain")),
        arabic = listOf(template("eczema", "الإكزيما", "الحكة"), template("ibs", "القولون", "الألم")),
    )
    private val language = TestLanguageSource()
    private val navigation = FakeIllnessesNavigation()
    private val source = RepositoryTemplatesSource(repository, language)

    private val english = listOf(
        TemplateOption("eczema", "Eczema", listOf("Itch", "Notes")),
        TemplateOption("ibs", "IBS", listOf("Pain")),
    )

    private fun TestScope.harness(templates: TemplatesSource = source) = StoreHarness(
        this,
        TemplatesState(),
        StoreLogic(TemplatesProcessor(templates, navigation), TemplatesReducer, ::templatesPolicy),
        startIntents = listOf<TemplatesIntent>(TemplatesIntent.Load),
    )

    @Test
    fun theTemplatesComeInTheirOrderWithTheirMetricNames() = runTest {
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TemplatesState(ScreenPhase.Content(), english), harness.state)
    }

    @Test
    fun noTemplatesIsStillContentBecauseBlankIsOffered() = runTest {
        repository.offered = emptyList()
        val harness = harness()
        advanceUntilIdle()

        assertEquals(TemplatesState(ScreenPhase.Content()), harness.state)
    }

    /** The names follow the app language, also while the screen is shown. */
    @Test
    fun theNamesFollowTheAppLanguage() = runTest {
        val harness = harness()
        advanceUntilIdle()

        language.change(AppLanguage.Arabic)
        advanceUntilIdle()

        assertEquals(
            listOf(
                TemplateOption("eczema", "الإكزيما", listOf("الحكة")),
                TemplateOption("ibs", "القولون", listOf("الألم")),
            ),
            harness.state.templates,
        )
    }

    /** Every storage error is the screen's own "did not load", never the generic message (UI-16). */
    @Test
    fun everyErrorOfTheRepositoryIsTheScreensOwnDidNotLoad() = runTest {
        val errors = listOf(
            AppError.NotFound,
            AppError.Invalid,
            AppError.Storage,
            AppError.NotAvailable,
            AppError.Unexpected,
        )
        for (error in errors) {
            repository.failure = error
            val harness = harness()
            advanceUntilIdle()

            assertEquals(TemplatesState(ScreenPhase.Error(TemplatesFailure.DidNotLoad)), harness.state, "$error")
        }
    }

    @Test
    fun aFailedLoadIsAnErrorAndRetryLoadsAgain() = runTest {
        repository.failure = AppError.Unexpected
        val harness = harness()
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(TemplatesFailure.DidNotLoad), harness.state.phase)

        repository.failure = null
        harness.dispatch(TemplatesIntent.Retry)
        advanceUntilIdle()

        assertEquals(TemplatesState(ScreenPhase.Content(), english), harness.state)
    }

    /** A failed refresh keeps the templates and is the notice (MVI-02); "Try again" clears it and loads again. */
    @Test
    fun aFailedRetryKeepsTheTemplatesAndIsTheRefreshNoticeThenRetryClearsIt() = runTest {
        val harness = harness()
        advanceUntilIdle()
        val shown = TemplatesState(ScreenPhase.Content(), english)

        repository.failure = AppError.Unexpected
        harness.dispatch(TemplatesIntent.Retry)
        advanceUntilIdle()
        assertEquals(shown.copy(notice = TemplatesNotice.RefreshFailed), harness.state)

        repository.failure = null
        harness.dispatch(TemplatesIntent.Retry)
        advanceUntilIdle()
        assertEquals(shown, harness.state)
    }

    @Test
    fun aLanguageChangeThatFailsToReadKeepsTheTemplatesAndIsTheNotice() = runTest {
        val harness = harness()
        advanceUntilIdle()

        repository.failure = AppError.Unexpected
        language.change(AppLanguage.Arabic)
        advanceUntilIdle()

        assertEquals(TemplatesState(ScreenPhase.Content(), english, TemplatesNotice.RefreshFailed), harness.state)
    }

    @Test
    fun dismissingTheNoticeClearsIt() = runTest {
        val harness = harness()
        advanceUntilIdle()
        repository.failure = AppError.Unexpected
        harness.dispatch(TemplatesIntent.Retry)
        advanceUntilIdle()

        harness.dispatch(TemplatesIntent.DismissNotice)
        advanceUntilIdle()

        assertEquals(null, harness.state.notice)
    }

    @Test
    fun templatesThatThrowAreTheUnknownFailureAndTheStoreGoesOn() = runTest {
        val throwing = object : TemplatesSource {
            override fun templates(): Flow<Outcome<List<TemplateOption>>> = flow { error("templates") }
        }
        val harness = harness(throwing)
        advanceUntilIdle()

        assertEquals(ScreenPhase.Error(ScreenError.Unexpected), harness.state.phase)
        assertEquals(1, harness.failures.size)
    }

    /** A newer load ends the running one's subscription (MVI-12), so the stream is never collected twice at once. */
    @Test
    fun aRetryEndsTheRunningLoadsSubscriptionAndTakesItsPlace() = runTest {
        var active = 0
        var mostAtOnce = 0
        val counting = object : TemplatesSource {
            override fun templates(): Flow<Outcome<List<TemplateOption>>> = flow {
                active++
                mostAtOnce = maxOf(mostAtOnce, active)
                try {
                    emit(Outcome.Success(english))
                    awaitCancellation()
                } finally {
                    active--
                }
            }
        }
        val harness = harness(counting)
        advanceUntilIdle()

        harness.dispatch(TemplatesIntent.Retry)
        advanceUntilIdle()

        assertEquals(TemplatesState(ScreenPhase.Content(), english), harness.state)
        assertEquals(1, active)
        assertEquals(1, mostAtOnce)
    }

    @Test
    fun pickingATemplateOpensTheEditorWithItOnceForTwoTaps() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TemplatesIntent.Pick("ibs"))
        harness.dispatch(TemplatesIntent.Pick("eczema"))
        advanceUntilIdle()

        assertEquals(listOf(FakeIllnessesNavigation.Call.AddIllnessFromTemplate("ibs")), navigation.calls)
    }

    @Test
    fun blankOpensTheEditorWithNoTemplate() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TemplatesIntent.Blank)
        harness.dispatch(TemplatesIntent.Blank)
        advanceUntilIdle()

        assertEquals(listOf(FakeIllnessesNavigation.Call.AddBlankIllness), navigation.calls)
    }

    /** Blank stays offered under the error (owner, 2026-12-18, S744), so it opens the editor while nothing loaded. */
    @Test
    fun blankOpensTheEditorWhileTheLoadHasFailed() = runTest {
        repository.failure = AppError.Unexpected
        val harness = harness()
        advanceUntilIdle()
        assertEquals(ScreenPhase.Error(TemplatesFailure.DidNotLoad), harness.state.phase)

        harness.dispatch(TemplatesIntent.Blank)
        advanceUntilIdle()

        assertEquals(listOf(FakeIllnessesNavigation.Call.AddBlankIllness), navigation.calls)
        assertEquals(ScreenPhase.Error(TemplatesFailure.DidNotLoad), harness.state.phase)
    }

    @Test
    fun closeLeavesTheScreenOnce() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TemplatesIntent.Close)
        harness.dispatch(TemplatesIntent.Close)
        advanceUntilIdle()

        assertEquals(listOf(FakeIllnessesNavigation.Call.CloseTemplates), navigation.calls)
    }

    /** A choice and Close share one key: in one event only the first acts. */
    @Test
    fun aChoiceAndCloseInOneEventDoOnlyTheFirst() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TemplatesIntent.Pick("ibs"))
        harness.dispatch(TemplatesIntent.Close)
        harness.dispatch(TemplatesIntent.Blank)
        advanceUntilIdle()

        assertEquals(listOf(FakeIllnessesNavigation.Call.AddIllnessFromTemplate("ibs")), navigation.calls)
    }

    /** Each wish joins only the taps of one event: a later tap navigates again. */
    @Test
    fun aLaterTapNavigatesAgain() = runTest {
        val harness = harness()
        advanceUntilIdle()

        harness.dispatch(TemplatesIntent.Pick("ibs"))
        advanceUntilIdle()
        harness.dispatch(TemplatesIntent.Blank)
        advanceUntilIdle()
        harness.dispatch(TemplatesIntent.Close)
        advanceUntilIdle()

        assertEquals(
            listOf(
                FakeIllnessesNavigation.Call.AddIllnessFromTemplate("ibs"),
                FakeIllnessesNavigation.Call.AddBlankIllness,
                FakeIllnessesNavigation.Call.CloseTemplates,
            ),
            navigation.calls,
        )
    }

    private companion object {
        /** A template whose metrics are scales named [metricNames]. */
        fun template(key: String, name: String, vararg metricNames: String) = IllnessTemplate(
            key = key,
            name = name,
            draft = true,
            metrics = metricNames.map {
                MetricDetails(MetricType.Scale, it, required = false, MetricDirection.Lower, unit = null)
            },
        )
    }
}
