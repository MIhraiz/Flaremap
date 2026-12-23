package com.raddware.flaremap.feature.onboarding.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.illnesses.Illness
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.data.onboarding.OnboardingStep
import com.raddware.flaremap.core.data.people.Relation
import com.raddware.flaremap.core.data.sleep.Weekday
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

private val english = EnglishOnboardingStrings

/** Longer than the typing pause of a field (DebouncedTextField). */
private const val TYPING_PAUSE = 400L

/** The step frame of onboarding (onboarding drafts; S915, S917, S920, S921, S927, S928). */

class OnboardingScreenTest {
    private val sent = mutableListOf<OnboardingIntent>()

    private fun step(step: OnboardingStep, showsMetrics: Boolean = true, isMoving: Boolean = false) = OnboardingState(
        ScreenPhase.Content(),
        step,
        showsMetrics,
        isMoving,
        answers = OnboardingAnswers(NameAnswer("Sam")),
    )

    @Test
    fun theFirstStepHasItsCountAndTitleAndNextButNoBackOrSkip() = runComposeUiTest {
        setContent { Themed { OnboardingScreen(step(OnboardingStep.Name), onIntent = sent::add) } }

        onNodeWithContentDescription("Step 1 of 6").assertExists()
        onNodeWithText(english.nameTitle).assertExists()
        onNodeWithContentDescription(english.back).assertDoesNotExist()
        onNodeWithText(english.skip).assertDoesNotExist()
        onNodeWithText(english.next).performClick()

        assertEquals(listOf<OnboardingIntent>(OnboardingIntent.Next(OnboardingStep.Name)), sent)
    }

    /** S927: after a skipped metrics step the trackers step is the third of five. */
    @Test
    fun aLaterStepHasBackAndSkipForItself() = runComposeUiTest {
        setContent {
            Themed { OnboardingScreen(step(OnboardingStep.Trackers, showsMetrics = false), onIntent = sent::add) }
        }

        onNodeWithContentDescription("Step 3 of 5").assertExists()
        onNodeWithText(english.trackersTitle).assertExists()
        onNodeWithContentDescription(english.back).performClick()
        onNodeWithText(english.skip).performClick()
        onNodeWithText(english.next).performClick()

        assertEquals(
            listOf(
                OnboardingIntent.Back(OnboardingStep.Trackers),
                OnboardingIntent.Skip(OnboardingStep.Trackers),
                OnboardingIntent.Next(OnboardingStep.Trackers),
            ),
            sent,
        )
    }

    /** S928: the work or school days step has no "Skip"; the last step's main button is "Start", with "Skip". */
    @Test
    fun theWorkDaysStepHasNoSkipAndTheLastStepStarts() = runComposeUiTest {
        var state by mutableStateOf(step(OnboardingStep.WorkDays))
        setContent { Themed { OnboardingScreen(state, onIntent = sent::add) } }
        onNodeWithText(english.workDaysLine).assertExists()
        onNodeWithText(english.skip).assertDoesNotExist()

        state = step(OnboardingStep.Reminder)
        onNodeWithText(english.reminderLine).assertExists()
        onNodeWithText(english.next).assertDoesNotExist()
        onNodeWithText(english.skip).assertExists()
        onNodeWithText(english.start).performClick()

        assertEquals(listOf<OnboardingIntent>(OnboardingIntent.Next(OnboardingStep.Reminder)), sent)
    }

    /** S912, S918: the choice above the name; "Next" is off until a name is typed. */
    @Test
    fun theNameStepAsksWhoItIsForAndNeedsAName() = runComposeUiTest {
        mainClock.autoAdvance = false
        val nobody = step(OnboardingStep.Name).copy(answers = OnboardingAnswers())
        setContent { Themed { OnboardingScreen(nobody, onIntent = sent::add) } }
        mainClock.advanceTimeByFrame()

        onNodeWithText(english.me).assertIsSelected()
        onNodeWithText(english.next).assertIsNotEnabled()
        onNodeWithText(english.someoneICareFor).performClick()
        onNodeWithText(english.nameLabel).performTextInput("Noor")
        mainClock.advanceTimeBy(TYPING_PAUSE)

        assertEquals(
            listOf<OnboardingIntent>(
                OnboardingIntent.RelationChosen(Relation.CaredFor),
                OnboardingIntent.NameChanged("Noor"),
            ),
            sent,
        )
    }

    /** S907, S931: a row per template and "Other", whose name field shows once it is ticked; "Next" needs the name. */
    @Test
    fun theIllnessesStepTicksRowsAndAsksOthersName() = runComposeUiTest {
        val answer = IllnessesAnswer(offered = listOf(ECZEMA, SINUSITIS), ticked = setOf(ECZEMA.key))
        var state by mutableStateOf(
            step(OnboardingStep.Illnesses).copy(answers = OnboardingAnswers(illnesses = answer)),
        )
        setContent { Themed { OnboardingScreen(state, onIntent = sent::add) } }

        onNodeWithText(english.illnessNameLabel).assertDoesNotExist()
        onNodeWithText(SINUSITIS.name).performClick()
        onNodeWithText(english.other).performClick()
        assertEquals(
            listOf<OnboardingIntent>(
                OnboardingIntent.IllnessTicked(SINUSITIS.key, true),
                OnboardingIntent.OtherTicked(true),
            ),
            sent,
        )

        state = state.copy(answers = OnboardingAnswers(illnesses = answer.copy(otherTicked = true)))
        waitForIdle()
        onNodeWithText(english.illnessNameLabel).assertExists()
        onNodeWithText(english.next).assertIsNotEnabled()

        // While the step stores, a tap on a row sends nothing.
        state = state.copy(isMoving = true)
        waitForIdle()
        onNodeWithText(ECZEMA.name).performClick()
        assertEquals(2, sent.size)
    }

    @Test
    fun theMetricsStepHasASwitchPerMetricUnderEachIllness() = runComposeUiTest {
        val illness =
            Illness("e", "p", "Eczema", Accent.Olive, IdentityShape.Square, "eczema", 0, null, Instant.DISTANT_PAST)
        val itch = Metric("itch", "e", MetricType.Scale, "Itch", true, MetricDirection.Lower, null, 0, null, null)
        val metrics = MetricsAnswer(listOf(MetricGroup(illness, listOf(itch))))
        setContent {
            Themed {
                OnboardingScreen(
                    step(OnboardingStep.Metrics).copy(answers = OnboardingAnswers(metrics = metrics)),
                    sent::add,
                )
            }
        }

        onNodeWithText("Eczema").assertExists()
        onNodeWithText(english.required).assertExists()
        // A11Y-03: the switch is read as "Required" while on.
        onNodeWithText("Itch").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, english.required),
        )
        onNodeWithText("Itch").performClick()

        assertEquals(listOf<OnboardingIntent>(OnboardingIntent.RequiredChanged("itch", false)), sent)
    }

    /** S914: a row per tracker by its name in the app's language, here Arabic; a tap sends its tick. */
    @Test
    fun theTrackersStepHasARowPerTracker() = runComposeUiTest {
        val answer = TrackersAnswer(TrackerKey.entries, ticked = setOf(TrackerKey.Stress))
        setContent {
            Themed(AppLanguage.Arabic) {
                OnboardingScreen(
                    step(OnboardingStep.Trackers).copy(answers = OnboardingAnswers(trackers = answer)),
                    sent::add,
                )
            }
        }
        val names = dataStrings(AppLanguage.Arabic).trackers

        TrackerKey.entries.forEach { onNodeWithText(names.tracker(it)).assertExists() }
        onNodeWithText(names.tracker(TrackerKey.Water)).performClick()
        onNodeWithText(names.tracker(TrackerKey.Stress)).performClick()

        assertEquals(
            listOf<OnboardingIntent>(
                OnboardingIntent.TrackerTicked(TrackerKey.Water, true),
                OnboardingIntent.TrackerTicked(TrackerKey.Stress, false),
            ),
            sent,
        )
    }

    /** The days in the region's order, with no "Skip" (S928). */
    @Test
    fun theWorkDaysStepListsTheDaysInTheRegionsOrderWithoutSkip() = runComposeUiTest {
        val answer = WorkDaysAnswer(weekFrom(7))
        setContent {
            Themed {
                OnboardingScreen(
                    step(OnboardingStep.WorkDays).copy(answers = OnboardingAnswers(workDays = answer)),
                    sent::add,
                )
            }
        }

        val tops = weekFrom(7).map { onNodeWithText(english.weekday(it)).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        onNodeWithText(english.skip).assertDoesNotExist()
        onNodeWithText(english.weekday(Weekday.Monday)).performClick()

        assertEquals(listOf<OnboardingIntent>(OnboardingIntent.DayTicked(Weekday.Monday, true)), sent)
    }

    /** The reminder step shows the time in Material's boxes and sends the time typed (S1019). */
    @Test
    fun theReminderStepSendsTheTimeTyped() = runComposeUiTest {
        setContent {
            Themed {
                OnboardingScreen(
                    step(OnboardingStep.Reminder).copy(answers = OnboardingAnswers(reminder = ReminderAnswer(21 * 60))),
                    sent::add,
                )
            }
        }

        // The second field is the minute's, at either clock.
        onAllNodes(hasSetTextAction())[1].performTextReplacement("45")
        waitForIdle()

        assertEquals(listOf<OnboardingIntent>(OnboardingIntent.ReminderTimeChanged(21 * 60 + 45)), sent)
    }

    @Test
    fun whileAStepStoresItsButtonsDoNothing() = runComposeUiTest {
        setContent {
            Themed { OnboardingScreen(step(OnboardingStep.Illnesses, isMoving = true), onIntent = sent::add) }
        }

        onNodeWithText(english.skip).assertIsNotEnabled().performClick()
        onNodeWithText(english.next).assertIsNotEnabled().performClick()

        assertEquals(emptyList(), sent)
    }

    @Test
    fun itsOwnFailureOffersTryAgain() = runComposeUiTest {
        val failed = OnboardingState(phase = ScreenPhase.Error(OnboardingFailure.DidNotLoad))
        setContent { Themed { OnboardingScreen(failed, onIntent = sent::add) } }

        onNodeWithText(english.didNotLoad).assertExists()
        onNode(hasText(english.tryAgain) and hasClickAction()).assertIsEnabled().performClick()

        assertEquals(listOf<OnboardingIntent>(OnboardingIntent.Retry), sent)
    }

    @Test
    fun inArabicTheStepSpeaksArabic() = runComposeUiTest {
        setContent {
            Themed(AppLanguage.Arabic) { OnboardingScreen(step(OnboardingStep.Illnesses), onIntent = sent::add) }
        }

        onNodeWithContentDescription(ArabicOnboardingStrings.spokenCount(2, 6)).assertExists()
        onNodeWithText(ArabicOnboardingStrings.illnessesTitle).assertExists()
        onNodeWithText(ArabicOnboardingStrings.next).assertExists()
        onNodeWithContentDescription(ArabicOnboardingStrings.back).assertExists()
    }
}

@Composable
@NonRestartableComposable
private fun Themed(language: AppLanguage = AppLanguage.English, content: @Composable () -> Unit) {
    AppTheme(darkTheme = false, language = language, content = content)
}
