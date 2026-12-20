package com.raddware.flaremap.feature.illnesses.impl.templates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.designsystem.AppDensity
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.impl.ArabicIllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.EnglishIllnessesStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The templates screen's phases, rows, wishes and texts (UI-06, UI-16, A11Y-03; design `HANDOFF.md` section 2). */
class TemplatesScreenTest {
    private val strings = EnglishIllnessesStrings
    private val eczema = TemplateOption("eczema", "Eczema", listOf("Itch", "Affected areas", "Notes"))
    private val ibs = TemplateOption("ibs", "IBS", listOf("Abdominal pain", "Bloating"))
    private val content = TemplatesState(phase = ScreenPhase.Content(), templates = listOf(eczema, ibs))

    @Test
    fun eachTemplateRowIsReadAsItsNameThenItsMetricNames() = runComposeUiTest {
        show(content)

        row("Eczema").assert(readAs("Eczema", "Itch, Affected areas, Notes"))
        row("IBS").assert(readAs("IBS", "Abdominal pain, Bloating"))
    }

    @Test
    fun blankIsTheLastRowAndHasNoLine() = runComposeUiTest {
        show(content)

        row(strings.blank).assert(readAs(strings.blank))
        val last = row("IBS").fetchSemanticsNode().boundsInRoot
        val blank = row(strings.blank).fetchSemanticsNode().boundsInRoot
        assertTrue(last.bottom <= blank.top, "Blank is under the templates")
    }

    @Test
    fun withNoTemplatesBlankIsStillOffered() = runComposeUiTest {
        show(TemplatesState(phase = ScreenPhase.Content()))

        row(strings.blank).assertExists()
    }

    @Test
    fun tappingARowPicksItsTemplateAndBlankIsBlank() = runComposeUiTest {
        val intents = show(content)

        row("IBS").performClick()
        row("Eczema").performClick()
        row(strings.blank).performClick()

        assertEquals(
            listOf(TemplatesIntent.Pick("ibs"), TemplatesIntent.Pick("eczema"), TemplatesIntent.Blank),
            intents,
        )
    }

    @Test
    fun theTopBarIsTitledAddIllnessAndCloseLeaves() = runComposeUiTest {
        val intents = show(content)

        onNodeWithText(strings.addIllness).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithContentDescription(strings.close).performClick()

        assertEquals(listOf<TemplatesIntent>(TemplatesIntent.Close), intents)
    }

    @Test
    fun itsOwnFailureSaysTheTemplatesDidNotLoadAndTryAgainRetries() = runComposeUiTest {
        val intents = show(TemplatesState(phase = ScreenPhase.Error(TemplatesFailure.DidNotLoad)))

        onNodeWithText(strings.templatesDidNotLoad).assertExists()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<TemplatesIntent>(TemplatesIntent.Retry), intents)
    }

    /** Blank stays offered under the failure (owner, 2026-12-18, S744), below "Try again". */
    @Test
    fun blankIsStillOfferedUnderTheFailureAndOpensTheEditor() = runComposeUiTest {
        val intents = show(TemplatesState(phase = ScreenPhase.Error(TemplatesFailure.DidNotLoad)))

        val retry = onNodeWithText(strings.tryAgain).fetchSemanticsNode().boundsInRoot
        val blank = row(strings.blank).fetchSemanticsNode().boundsInRoot
        assertTrue(retry.bottom <= blank.top, "Blank is under Try again")
        row(strings.blank).performClick()

        assertEquals(listOf<TemplatesIntent>(TemplatesIntent.Blank), intents)
    }

    /** The unknown failure also means the templates did not load, so Blank is offered under it too (S750). */
    @Test
    fun blankIsOfferedUnderTheUnknownFailureToo() = runComposeUiTest {
        val intents = show(TemplatesState(phase = ScreenPhase.Error(ScreenError.Unexpected)))

        row(strings.blank).performClick()

        assertEquals(listOf<TemplatesIntent>(TemplatesIntent.Blank), intents)
    }

    /** The error and Blank are one block in the middle of the space, not under the top bar or at the bottom. */
    @Test
    fun theFailureAndBlankSitTogetherInTheMiddle() = runComposeUiTest {
        assertSitsInTheMiddle(TemplatesFailure.DidNotLoad)
    }

    @Test
    fun theUnknownFailureAndBlankSitTogetherInTheMiddle() = runComposeUiTest {
        assertSitsInTheMiddle(ScreenError.Unexpected)
    }

    private fun ComposeUiTest.assertSitsInTheMiddle(error: ScreenError) {
        show(TemplatesState(phase = ScreenPhase.Error(error)))

        val root = onRoot().fetchSemanticsNode().boundsInRoot
        val retry = onNodeWithText(strings.tryAgain).fetchSemanticsNode().boundsInRoot
        val blank = row(strings.blank).fetchSemanticsNode().boundsInRoot
        assertTrue(retry.top > root.height * QUARTER, "the error is not under the top bar")
        assertTrue(blank.bottom < root.height * (1 - QUARTER), "Blank is not at the bottom")
        assertTrue(blank.top - retry.bottom < blank.height, "Blank is directly under Try again")
    }

    @Test
    fun theCloseButtonIsThereInEveryPhase() = runComposeUiTest {
        for (phase in listOf(ScreenPhase.Loading, ScreenPhase.Error(TemplatesFailure.DidNotLoad))) {
            val intents = show(TemplatesState(phase = phase))

            onNodeWithContentDescription(strings.close).performClick()

            assertEquals(listOf<TemplatesIntent>(TemplatesIntent.Close), intents, "$phase")
        }
    }

    @Test
    fun aRefreshShowsTheUpdatingPillAboveTheRows() = runComposeUiTest {
        show(content.copy(phase = ScreenPhase.Content(isRefreshing = true)))

        onNodeWithText(strings.updating).assertExists()
        row("Eczema").assertExists()
    }

    /** Rows a row gap apart, 4dp, and the pill a block gap above them, 8dp, at both densities (`REVIEW.md` d42). */
    @Test
    fun theRowsAndTheUpdatingPillKeepTheirGapsAtBothDensities() {
        val gaps = AppDensity.entries.associateWith { density ->
            var measured = listOf<Float>()
            runComposeUiTest {
                val state = content.copy(phase = ScreenPhase.Content(isRefreshing = true))
                setContent { AppTheme(darkTheme = false, density = density) { TemplatesScreen(state, onIntent = {}) } }
                val pill = onNodeWithText(strings.updating).getBoundsInRoot()
                val first = row("Eczema").getBoundsInRoot()
                val second = row("IBS").getBoundsInRoot()
                measured = listOf((first.top - pill.bottom).value, (second.top - first.bottom).value)
            }
            measured
        }

        val expected = listOf(BLOCK_GAP, ROW_GAP)
        assertEquals(mapOf(AppDensity.Default to expected, AppDensity.Compact to expected), gaps)
    }

    @Test
    fun theScreenSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishIllnessesStrings to ArabicIllnessesStrings
        show(content, AppLanguage.Arabic)

        onNodeWithText(arabic.addIllness).assertExists()
        onNodeWithText(english.addIllness).assertDoesNotExist()
        onNodeWithText(arabic.blank).assertExists()
        onNodeWithText(english.blank).assertDoesNotExist()
        onNode(hasContentDescription(arabic.close)).assertExists()
        row("Eczema").assert(readAs("Eczema", arabic.metricNames(eczema.metricNames)))
    }

    private fun ComposeUiTest.show(
        state: TemplatesState,
        language: AppLanguage = AppLanguage.English,
    ): List<TemplatesIntent> {
        val intents = mutableListOf<TemplatesIntent>()
        setContent { Themed(language) { TemplatesScreen(state, onIntent = { intents += it }) } }
        return intents
    }

    /** The row named [name]: the one button whose text has it. */
    private fun ComposeUiTest.row(name: String) =
        onNode(hasText(name).and(SemanticsMatcher.keyIsDefined(SemanticsProperties.Role)))

    private fun readAs(vararg texts: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.Text, texts.map { AnnotatedString(it) })
}

@Composable
@NonRestartableComposable
private fun Themed(language: AppLanguage, content: @Composable () -> Unit) {
    AppTheme(darkTheme = false, language = language, content = content)
}

private const val QUARTER = 0.25f
private const val BLOCK_GAP = 8f
private const val ROW_GAP = 4f
