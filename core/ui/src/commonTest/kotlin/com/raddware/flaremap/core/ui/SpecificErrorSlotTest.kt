package com.raddware.flaremap.core.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import flaremap.core.ui.generated.resources.Res
import flaremap.core.ui.generated.resources.screen_error_offline
import flaremap.core.ui.generated.resources.screen_error_unexpected
import flaremap.core.ui.generated.resources.screen_retry
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A feature's own failure kinds, as a feature declares them (ADR 0010, decision 2). */
private sealed interface ListFailure : ScreenError.Specific {
    data object DidNotLoad : ListFailure

    data object Removed : ListFailure
}

/** Another feature's failure, which the list's slot has no wording for. */
private data object OtherFeatureFailure : ScreenError.Specific

class SpecificErrorSlotTest {
    private val shown = mutableListOf<ListFailure>()
    private var ownActions = 0
    private var retries = 0

    /** The list's slot: its `when` over its own type has no `else`, so a new kind does not compile unworded. */
    private val slots = ScreenStateSlots(
        error = specificErrorSlot<ListFailure> { failure ->
            shown += failure
            val action = ErrorStateAction("Own action", onClick = { ownActions++ })
            when (failure) {
                ListFailure.DidNotLoad -> ErrorState(message = "Items did not load", action = action)

                ListFailure.Removed ->
                    ErrorState(message = "This item was removed", action = action, icon = AppIcons.Info)
            }
        },
    )

    @Test
    fun theFeaturesOwnFailureGoesToItsComposableWithItsOwnWords() = runComposeUiTest {
        val unexpected = getString(Res.string.screen_error_unexpected)
        show(ListFailure.Removed)

        onNodeWithText("This item was removed").assertExists()
        onNodeWithText(unexpected).assertDoesNotExist()
        onNodeWithText("Own action").performClick()

        assertTrue(shown.isNotEmpty() && shown.all { it == ListFailure.Removed }, "Shown: $shown")
        assertEquals(1, ownActions)
        assertEquals(0, retries)
    }

    @Test
    fun beingOfflineGoesToTheDefaultSlotWithItsRetry() = runComposeUiTest {
        val offline = getString(Res.string.screen_error_offline)
        val retry = getString(Res.string.screen_retry)
        show(ScreenError.Offline)

        onNodeWithText(offline).assertExists()
        onNodeWithText(retry).performClick()

        assertEquals(emptyList(), shown)
        assertEquals(1, retries)
    }

    @Test
    fun anUnexpectedFailureGoesToTheDefaultSlotWithTheGenericMessage() = runComposeUiTest {
        val unexpected = getString(Res.string.screen_error_unexpected)
        val retry = getString(Res.string.screen_retry)
        show(ScreenError.Unexpected)

        onNodeWithText(unexpected).assertExists()
        onNodeWithText(retry).performClick()

        assertEquals(emptyList(), shown)
        assertEquals(1, retries)
    }

    @Test
    fun anotherFeaturesFailureFallsBackToTheGenericMessage() = runComposeUiTest {
        val unexpected = getString(Res.string.screen_error_unexpected)
        show(OtherFeatureFailure)

        onNodeWithText(unexpected).assertExists()
        onNodeWithText("Own action").assertDoesNotExist()

        assertEquals(emptyList(), shown)
    }

    private fun ComposeUiTest.show(error: ScreenError) {
        setContent { Themed { ScreenStateLayout(ScreenPhase.Error(error), onRetry = { retries++ }, slots = slots) {} } }
    }
}
