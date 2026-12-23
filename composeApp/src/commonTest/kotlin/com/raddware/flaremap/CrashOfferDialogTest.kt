package com.raddware.flaremap

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where the crash offer shows, what its answers send and its texts (ADR 0008; follow-ups design F2, Q6, S540). */
@OptIn(ExperimentalTestApi::class) // runComposeUiTest
class CrashOfferDialogTest {
    @Test
    fun theOfferShowsOnlyOverTodaysOwnScreenWithTheShellShown() {
        val offered = CrashOfferState(isOffered = true)
        val today = ShellState(destination = ShellDestination.Today, above = ShellAbove.None)

        assertEquals(true, offered.isShownOver(today))
        assertEquals(false, CrashOfferState().isShownOver(today))
        assertEquals(false, offered.isShownOver(today.copy(destination = ShellDestination.Illnesses)))
        assertEquals(false, offered.isShownOver(today.copy(destination = null)))
        assertEquals(false, offered.isShownOver(today.copy(above = ShellAbove.Screens)))
        assertEquals(false, offered.isShownOver(today.copy(above = ShellAbove.Forms)))
        ShellHideReason.entries.forEach { reason ->
            assertEquals(false, offered.isShownOver(today.copy(hiddenFor = setOf(reason))), "$reason")
        }
    }

    @Test
    fun theDialogsAnswersSendTheirIntents() = runComposeUiTest {
        val sent = mutableListOf<CrashOfferIntent>()
        setContent {
            AppTheme(darkTheme = false, reducedMotion = true) {
                ProvideAppStrings(AppLanguage.English) {
                    CrashOfferDialog(CrashOfferState(isOffered = true), onIntent = { sent += it })
                }
            }
        }
        val strings = EnglishCrashOffer

        onNodeWithText(strings.title).assertExists()
        onNodeWithText(strings.bodyPhone).assertExists()
        onNodeWithText(strings.viewReport).performClick()
        onNodeWithText(strings.dismiss).performClick()
        onNodeWithContentDescription(strings.close).performClick()

        assertEquals(listOf(CrashOfferIntent.ViewReport, CrashOfferIntent.Dismiss, CrashOfferIntent.Close), sent)
    }

    @Test
    fun theDesktopSaysThisDevice() = runComposeUiTest {
        setContent {
            AppTheme(darkTheme = false, reducedMotion = true) {
                ProvideAppStrings(AppLanguage.English) {
                    CrashOfferDialog(CrashOfferState(isDesktop = true, isOffered = true), onIntent = {})
                }
            }
        }

        onNodeWithText(EnglishCrashOffer.bodyDesktop).assertExists()
    }

    @Test
    fun theOfferAndItsToastSpeakArabic() {
        assertEquals(ArabicCrashOffer, ArabicShellStrings.crashOffer)
        assertEquals(EnglishCrashOffer, EnglishShellStrings.crashOffer)
        assertEquals(
            ArabicShellStrings.crashRecordNotDeleted,
            ShellMessage.CrashRecordNotDeleted.resolve(AppLanguage.Arabic),
        )
        assertEquals(
            EnglishShellStrings.crashRecordNotDeleted,
            ShellMessage.CrashRecordNotDeleted.resolve(AppLanguage.English),
        )
    }
}
