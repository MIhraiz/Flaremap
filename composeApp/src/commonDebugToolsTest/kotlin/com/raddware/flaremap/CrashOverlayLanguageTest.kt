package com.raddware.flaremap

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test

private const val REPEATS = 3

/** Every text of the crash overlay in Arabic when the theme is Arabic (ADR 0012); the other tests read English. */
class CrashOverlayLanguageTest {
    private val arabic = ArabicShellStrings.crash
    private val english = EnglishShellStrings.crash

    @Test
    fun theBannerForOneCrashIsArabic() = runComposeUiTest {
        showOverlay(CrashBannerState(records = listOf(sampleRecord()), isShown = true), language = AppLanguage.Arabic)

        assertArabic(arabic.bannerTitle, english.bannerTitle, substring = true)
        assertArabic(arabic.details, english.details)
        onNodeWithContentDescription(arabic.dismiss).assertExists()
        onNodeWithContentDescription(english.dismiss).assertDoesNotExist()
    }

    @Test
    fun theBannerForSeveralCrashesCountsThemInArabic() = runComposeUiTest {
        val records = listOf(sampleRecord(), olderSampleRecord(), olderSampleRecord())
        showOverlay(CrashBannerState(records = records, isShown = true), language = AppLanguage.Arabic)

        assertArabic(arabic.crashCount(records.size), english.crashCount(records.size), substring = true)
    }

    @Test
    fun theRecordOfOneCrashIsArabic() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = listOf(sampleRecord()), isRecordOpen = true),
            AppWindowSize.Expanded,
            language = AppLanguage.Arabic,
        )

        assertArabic(arabic.recordTitle, english.recordTitle)
        assertArabic(arabic.copy, english.copy)
        onNodeWithContentDescription(arabic.close).assertExists()
        onNodeWithContentDescription(arabic.trace).assertExists()
        onNodeWithContentDescription(english.trace).assertDoesNotExist()
    }

    @Test
    fun theRecordOfSeveralCrashesIsArabic() = runComposeUiTest {
        showOverlay(
            CrashBannerState(records = listOf(sampleRecord(count = REPEATS), olderSampleRecord()), isRecordOpen = true),
            AppWindowSize.Expanded,
            language = AppLanguage.Arabic,
        )

        assertArabic(arabic.recordTitleSeveral, english.recordTitleSeveral)
        assertArabic(arabic.repeated(REPEATS), english.repeated(REPEATS))
    }

    private fun ComposeUiTest.assertArabic(shown: String, notShown: String, substring: Boolean = false) {
        onNodeWithText(shown, substring = substring).assertExists()
        onNodeWithText(notShown, substring = substring).assertDoesNotExist()
    }
}
