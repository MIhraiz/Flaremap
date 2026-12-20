package com.raddware.flaremap.feature.illnesses.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.designsystem.AppDensity
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.impl.ArabicIllnessesStrings
import com.raddware.flaremap.feature.illnesses.impl.EnglishIllnessesStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The list's phases, cards, wishes and texts (UI-06, UI-16, A11Y-03; owner, 2026-12-12). */
class IllnessesScreenTest {
    private val strings = EnglishIllnessesStrings
    private val eczema = IllnessRow("1", "Eczema", Accent.Olive, IdentityShape.Arch, TodayValue.Level(3))
    private val migraine = IllnessRow("2", "Migraine", Accent.Violet, IdentityShape.Pill, TodayValue.Band(7))
    private val acne = IllnessRow("3", "Acne", Accent.Rose, IdentityShape.Square, TodayValue.NoValue)
    private val ibs = IllnessRow("4", "IBS", Accent.Blue, IdentityShape.Square, TodayValue.NoEntry)
    private val asthma = IllnessRow("5", "Asthma", Accent.Mustard, IdentityShape.Arch, TodayValue.NoEntry)
    private val content = IllnessesState(
        phase = ScreenPhase.Content(),
        active = listOf(eczema, migraine, acne, ibs),
        archived = listOf(asthma),
    )

    @Test
    fun eachCardIsReadAsItsNameItsLineAndTodaysValue() = runComposeUiTest {
        show(content)

        card("Eczema").assert(readAs("Eczema", strings.today, "3"))
        card("Migraine").assert(readAs("Migraine", strings.today, strings.bandSpoken(7, 8)))
        card("Acne").assert(readAs("Acne", strings.today, strings.noValueSpoken))
        card("IBS").assert(readAs("IBS", strings.noEntryYet, strings.noValueSpoken))
    }

    /** The card draws these; it gives screen readers the spoken forms instead, so they are checked as text here. */
    @Test
    fun aBandIsWrittenAsItsBandAndNoValueAsADash() {
        assertEquals("7–8", strings.band(7, 8))
        assertEquals("–", strings.noValue)
    }

    @Test
    fun theArchivedIllnessesSitUnderTheirHeading() = runComposeUiTest {
        show(content)

        onNodeWithText(strings.archived)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        val heading = onNodeWithText(strings.archived).fetchSemanticsNode().boundsInRoot
        val archived = card("Asthma").fetchSemanticsNode().boundsInRoot
        val lastActive = card("IBS").fetchSemanticsNode().boundsInRoot
        assertTrue(lastActive.bottom <= heading.top, "the heading is under the active illnesses")
        assertTrue(heading.bottom <= archived.top, "the archived illness is under the heading")
    }

    @Test
    fun withNoArchivedIllnessThereIsNoHeading() = runComposeUiTest {
        show(content.copy(archived = emptyList()))

        onNodeWithText(strings.archived).assertDoesNotExist()
    }

    @Test
    fun tappingACardOpensItsIllnessAndAddIllnessAdds() = runComposeUiTest {
        val intents = show(content)

        card("Migraine").performClick()
        card("Asthma").performClick()
        onNodeWithText(strings.addIllness).performClick()

        assertEquals(listOf(IllnessesIntent.Open("2"), IllnessesIntent.Open("5"), IllnessesIntent.Add), intents)
    }

    /** The open illness is selected only beside a detail; here the list is on its own (ADR 0010, decision 1). */
    @Test
    fun theOpenIllnessIsNotSelectedWhenTheListIsAlone() = runComposeUiTest {
        show(content.copy(openIllnessId = "1"))

        card("Eczema").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    @Test
    fun theEmptyListOffersAddIllness() = runComposeUiTest {
        val intents = show(IllnessesState(phase = ScreenPhase.Empty))

        onNodeWithText(strings.empty).assertExists()
        onNodeWithText(strings.addIllness).performClick()

        assertEquals(listOf<IllnessesIntent>(IllnessesIntent.Add), intents)
    }

    @Test
    fun itsOwnFailureSaysTheIllnessesDidNotLoadAndTryAgainRetries() = runComposeUiTest {
        val intents = show(IllnessesState(phase = ScreenPhase.Error(IllnessesFailure.DidNotLoad)))

        onNodeWithText(strings.didNotLoad).assertExists()
        onNodeWithText(strings.tryAgain).performClick()

        assertEquals(listOf<IllnessesIntent>(IllnessesIntent.Retry), intents)
    }

    @Test
    fun aRefreshShowsTheUpdatingPillAboveTheCards() = runComposeUiTest {
        show(content.copy(phase = ScreenPhase.Content(isRefreshing = true)))

        onNodeWithText(strings.updating).assertExists()
        card("Eczema").assertExists()
    }

    /** The updating pill pushes the cards down by its height and a block gap, 8dp, at both densities. */
    @Test
    fun theUpdatingPillSitsABlockGapAboveTheCardsAtBothDensities() {
        val gaps = atEachDensity {
            showAt(it, content.copy(phase = ScreenPhase.Content(isRefreshing = true)))
            card("Eczema").getBoundsInRoot().top.value - onNodeWithText(strings.updating).getBoundsInRoot().bottom.value
        }

        assertEquals(mapOf(AppDensity.Default to BLOCK_GAP, AppDensity.Compact to BLOCK_GAP), gaps)
    }

    /** The placeholder's picture is 96dp and the text a section gap, 16dp, under it, centred as a pair. */
    @Test
    fun thePlaceholderKeepsASectionGapUnderThePictureAtBothDensities() {
        val gaps = atEachDensity {
            setContent { AppTheme(darkTheme = false, density = it) { IllnessesPlaceholder() } }
            val text = onNodeWithText(strings.pickAnIllness).getBoundsInRoot()
            val window = onRoot().getBoundsInRoot()
            // The pair is centred: text.top = (H - (96 + gap + textHeight)) / 2 + 96 + gap.
            val windowHeight = (window.bottom - window.top).value
            val textHeight = (text.bottom - text.top).value
            2 * text.top.value - windowHeight - PICTURE + textHeight
        }

        assertEquals(mapOf(AppDensity.Default to SECTION_GAP, AppDensity.Compact to SECTION_GAP), gaps)
    }

    private fun atEachDensity(measure: ComposeUiTest.(AppDensity) -> Float): Map<AppDensity, Float> =
        AppDensity.entries.associateWith { density ->
            var measured = 0f
            runComposeUiTest { measured = measure(density) }
            measured
        }

    private fun ComposeUiTest.showAt(density: AppDensity, state: IllnessesState) {
        setContent { AppTheme(darkTheme = false, density = density) { IllnessesScreen(state, onIntent = {}) } }
    }

    @Test
    fun theListSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishIllnessesStrings to ArabicIllnessesStrings
        show(content, AppLanguage.Arabic)

        assertShown(arabic.title, instead = english.title)
        assertShown(arabic.addIllness, instead = english.addIllness)
        assertShown(arabic.archived, instead = english.archived)
        card("Eczema").assert(readAs("Eczema", arabic.today, "3"))
        card("IBS").assert(readAs("IBS", arabic.noEntryYet, arabic.noValueSpoken))
    }

    @Test
    fun aNewDayOpensTheDialogAndItsButtonClosesIt() = runComposeUiTest {
        val intents = show(content.copy(dayChanged = true))

        onNodeWithText(strings.dayChangedTitle).assertExists()
        onNodeWithText(strings.dayChangedBody).assertExists()
        onNodeWithText(strings.dayChangedOk).performClick()

        assertEquals(listOf<IllnessesIntent>(IllnessesIntent.CloseDayChanged), intents)
    }

    @Test
    fun withoutANewDayThereIsNoDialog() = runComposeUiTest {
        show(content)

        onNodeWithText(strings.dayChangedTitle).assertDoesNotExist()
    }

    @Test
    fun thePlaceholderAsksToPickAnIllness() = runComposeUiTest {
        setContent { AppTheme(darkTheme = false) { IllnessesPlaceholder() } }

        onNodeWithText(strings.pickAnIllness).assertExists()
    }

    private fun ComposeUiTest.show(
        state: IllnessesState,
        language: AppLanguage = AppLanguage.English,
    ): List<IllnessesIntent> {
        val intents = mutableListOf<IllnessesIntent>()
        setContent { Themed(language) { IllnessesScreen(state, onIntent = { intents += it }) } }
        return intents
    }

    /** The card named [name]: the one button whose text has it. */
    private fun ComposeUiTest.card(name: String) =
        onNode(hasText(name).and(SemanticsMatcher.keyIsDefined(SemanticsProperties.Role)))

    private fun ComposeUiTest.assertShown(text: String, instead: String) {
        onNodeWithText(text).assertExists()
        onNodeWithText(instead).assertDoesNotExist()
    }

    private fun readAs(vararg texts: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.Text, texts.map { AnnotatedString(it) })

    private companion object {
        const val BLOCK_GAP = 8f
        const val SECTION_GAP = 16f
        const val PICTURE = 96f
    }
}

@Composable
@NonRestartableComposable
private fun Themed(language: AppLanguage, content: @Composable () -> Unit) {
    AppTheme(darkTheme = false, language = language, content = content)
}
