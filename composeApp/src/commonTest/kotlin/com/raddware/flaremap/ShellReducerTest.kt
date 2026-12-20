package com.raddware.flaremap

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Every partial in each State the shell has (MVI-06): shown or hidden, with or without a destination. */
class ShellReducerTest {
    private val start = ShellState()
    private val onToday = ShellState(destination = ShellDestination.Today)
    private val hiddenByLock = onToday.copy(hiddenFor = setOf(ShellHideReason.Lock))
    private val hiddenTwice = onToday.copy(hiddenFor = setOf(ShellHideReason.Lock, ShellHideReason.FlareMode))
    private val every = listOf(start, onToday, hiddenByLock, hiddenTwice)

    @Test
    fun aDestinationChangeSetsTheDestinationAndKeepsWhatHidesTheShell() {
        for (state in every) {
            for (destination in ShellDestination.entries + null) {
                for (above in ShellAbove.entries) {
                    assertEquals(
                        state.copy(destination = destination, above = above),
                        ShellReducer.reduce(state, ShellPartial.DestinationChanged(destination, above)),
                    )
                }
            }
        }
    }

    @Test
    fun eachReasonHidesTheShellOnItsOwn() {
        for (state in every) {
            for (reason in ShellHideReason.entries) {
                val hidden = ShellReducer.reduce(state, ShellPartial.HiddenChanged(reason, isHidden = true))

                assertEquals(state.copy(hiddenFor = state.hiddenFor + reason), hidden)
                assertFalse(hidden.isShown)
            }
        }
    }

    @Test
    fun theShellComesBackOnlyWhenTheLastReasonEnds() {
        val oneEnded = ShellReducer.reduce(hiddenTwice, ShellPartial.HiddenChanged(ShellHideReason.Lock, false))
        val bothEnded = ShellReducer.reduce(oneEnded, ShellPartial.HiddenChanged(ShellHideReason.FlareMode, false))

        assertEquals(setOf(ShellHideReason.FlareMode), oneEnded.hiddenFor)
        assertFalse(oneEnded.isShown)
        assertEquals(onToday, bothEnded)
        assertTrue(bothEnded.isShown)
    }

    @Test
    fun aReasonThatDoesNotHideTheShellChangesNothingWhenItEnds() {
        for (state in every) {
            for (reason in ShellHideReason.entries - state.hiddenFor) {
                assertEquals(state, ShellReducer.reduce(state, ShellPartial.HiddenChanged(reason, isHidden = false)))
            }
        }
    }

    @Test
    fun aReasonThatAlreadyHidesTheShellChangesNothingWhenItStartsAgain() {
        assertEquals(
            hiddenByLock,
            ShellReducer.reduce(hiddenByLock, ShellPartial.HiddenChanged(ShellHideReason.Lock, isHidden = true)),
        )
    }

    /** "Discard changes?" is open while a change waits, but never over what hides the shell, such as the lock. */
    @Test
    fun aHeldChangeAsksOnlyWhileTheShellIsShown() {
        for (state in every) {
            val held = ShellReducer.reduce(state, ShellPartial.HeldChanged(isHeld = true))

            assertEquals(state.copy(isChangeHeld = true), held)
            assertEquals(state.isShown, held.asksToDiscard)
            assertEquals(state, ShellReducer.reduce(held, ShellPartial.HeldChanged(isHeld = false)))
        }
    }
}
