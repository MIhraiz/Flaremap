package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertSame

/** The design system's own texts in each language (ADR 0012, L10N-02); other tests read the English ones. */
class DesignSystemStringsTest {
    @Test
    fun theSelectorGivesEachLanguageItsOwnObject() {
        assertSame(EnglishDesignSystemStrings, designSystemStrings(AppLanguage.English))
        assertSame(ArabicDesignSystemStrings, designSystemStrings(AppLanguage.Arabic))
    }

    @Test
    fun theSheetHandleAndThePreviewSamplesSpeakArabicWhenTheThemeIsArabic() = runComposeUiTest {
        val (english, arabic) = EnglishDesignSystemStrings to ArabicDesignSystemStrings
        setContent {
            AppPreview(PreviewConfig.Rtl) {
                AppBottomSheet(
                    title = currentDesignSystemStrings().sampleSheetTitle,
                    closeLabel = currentDesignSystemStrings().sampleClose,
                    onDismissRequest = {},
                ) {
                    AppText(currentDesignSystemStrings().sampleCardText)
                }
            }
        }
        waitForIdle()

        onNodeWithContentDescription(arabic.dragHandle).assertExists()
        onNodeWithContentDescription(english.dragHandle).assertDoesNotExist()
        onNodeWithText(arabic.sampleSheetTitle).assertExists()
        onNodeWithText(english.sampleSheetTitle).assertDoesNotExist()
        onNodeWithContentDescription(arabic.sampleClose).assertExists()
        onNodeWithText(arabic.sampleCardText).assertExists()
        onNodeWithText(english.sampleCardText).assertDoesNotExist()
    }

    @Test
    fun aShownSampleChangesLanguageWithTheTheme() = runComposeUiTest {
        var language by mutableStateOf(AppLanguage.English)
        setContent {
            AppTheme(darkTheme = false, language = language) {
                AppText(currentDesignSystemStrings().sampleRowTitle)
            }
        }
        waitForIdle()
        onNodeWithText(EnglishDesignSystemStrings.sampleRowTitle).assertExists()
        onNodeWithText(ArabicDesignSystemStrings.sampleRowTitle).assertDoesNotExist()

        language = AppLanguage.Arabic
        waitForIdle()
        onNodeWithText(ArabicDesignSystemStrings.sampleRowTitle).assertExists()
        onNodeWithText(EnglishDesignSystemStrings.sampleRowTitle).assertDoesNotExist()
    }
}
