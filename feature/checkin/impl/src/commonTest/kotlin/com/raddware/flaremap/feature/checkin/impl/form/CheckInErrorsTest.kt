package com.raddware.flaremap.feature.checkin.impl.form

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.feature.checkin.impl.EnglishCheckInStrings
import kotlin.test.Test
import kotlin.test.assertEquals

/** The check-in's own failure in its own words, with an action (UI-16). */
class CheckInErrorsTest {
    @Test
    fun aCheckInThatDidNotLoadSaysSoAndLoadsAgain() = runComposeUiTest {
        val intents = mutableListOf<CheckInIntent>()
        setContent { AppTheme { checkInErrorSlot(intents::add)(CheckInFailure.DidNotLoad) {} } }

        onNodeWithText(EnglishCheckInStrings.didNotLoad).assertExists()
        onNodeWithText(EnglishCheckInStrings.tryAgain).performClick()

        assertEquals(listOf<CheckInIntent>(CheckInIntent.Load), intents)
    }

    @Test
    fun aDeletedPersonsCheckInSaysSoAndCloses() = runComposeUiTest {
        val intents = mutableListOf<CheckInIntent>()
        setContent { AppTheme { checkInErrorSlot(intents::add)(CheckInFailure.PersonGone) {} } }

        onNodeWithText(EnglishCheckInStrings.personRemoved).assertExists()
        onNodeWithText(EnglishCheckInStrings.close).performClick()

        assertEquals(listOf<CheckInIntent>(CheckInIntent.Back()), intents)
    }
}
