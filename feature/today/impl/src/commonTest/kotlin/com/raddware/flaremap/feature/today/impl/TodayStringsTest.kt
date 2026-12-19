package com.raddware.flaremap.feature.today.impl

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.localization.isolate
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.today.impl.today.TodayFailure
import com.raddware.flaremap.feature.today.impl.today.TodayPerson
import com.raddware.flaremap.feature.today.impl.today.TodayScreen
import com.raddware.flaremap.feature.today.impl.today.TodayState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Today's texts in each language (ADR 0012, L10N-02). */
class TodayStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishTodayStrings, todayStrings(AppLanguage.English))
        assertSame(ArabicTodayStrings, todayStrings(AppLanguage.Arabic))
    }

    /** The name is the user's, so it is isolated from the app's words around it (L10N-04). */
    @Test
    fun theAvatarsLabelNamesThePersonIsolated() {
        assertEquals("Switch person, ${isolate("نور")}", EnglishTodayStrings.switchPerson("نور"))
        assertEquals("تبديل الشخص، ${isolate("Sam")}", ArabicTodayStrings.switchPerson("Sam"))
    }

    @Test
    fun theBarSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        show(TodayState(ScreenPhase.Content(), TodayPerson("Sam", Accent.Blue, IdentityShape.Square)))

        onNodeWithText(ArabicTodayStrings.title).assertExists()
        onNodeWithContentDescription(ArabicTodayStrings.switchPerson("Sam")).assertExists()
        onNodeWithContentDescription(ArabicTodayStrings.settings).assertExists()
    }

    @Test
    fun theErrorSpeaksArabicWhenTheThemeIsArabic() = runComposeUiTest {
        show(TodayState(ScreenPhase.Error(TodayFailure.DidNotLoad)))

        onNodeWithText(ArabicTodayStrings.didNotLoad).assertExists()
        onNodeWithText(ArabicTodayStrings.tryAgain).assertExists()
    }

    private fun ComposeUiTest.show(state: TodayState) {
        setContent {
            AppTheme(darkTheme = false, language = AppLanguage.Arabic) { TodayScreen(state, onIntent = {}) }
        }
        waitForIdle()
    }
}
