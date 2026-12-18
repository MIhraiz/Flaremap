package com.raddware.flaremap.core.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.test.Test
import kotlin.test.assertEquals

/** A lifecycle the test moves by hand, as an entry that starts and stops. */
private class MovedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    fun moveTo(state: Lifecycle.State) {
        registry.currentState = state
    }
}

private fun ComposeUiTest.calls(owner: MovedOwner): MutableList<Unit> {
    val calls = mutableListOf<Unit>()
    setContent {
        CompositionLocalProvider(LocalLifecycleOwner provides owner) {
            OnStartedAgain { calls += Unit }
        }
    }
    return calls
}

private fun ComposeUiTest.move(owner: MovedOwner, state: Lifecycle.State) {
    runOnUiThread { owner.moveTo(state) }
    waitForIdle()
}

class OnStartedAgainTest {
    @Test
    fun theFirstStartCallsNothing() = runComposeUiTest {
        val owner = MovedOwner()
        runOnUiThread { owner.moveTo(Lifecycle.State.RESUMED) }
        val calls = calls(owner)
        waitForIdle()

        assertEquals(0, calls.size)
    }

    @Test
    fun eachStartAfterAStopCallsOnce() = runComposeUiTest {
        val owner = MovedOwner()
        runOnUiThread { owner.moveTo(Lifecycle.State.STARTED) }
        val calls = calls(owner)
        waitForIdle()

        move(owner, Lifecycle.State.CREATED)
        move(owner, Lifecycle.State.STARTED)
        assertEquals(1, calls.size)

        move(owner, Lifecycle.State.CREATED)
        move(owner, Lifecycle.State.RESUMED)
        assertEquals(2, calls.size)
    }

    /** A system dialog over the screen pauses it but does not stop it. */
    @Test
    fun aPauseWithoutAStopCallsNothing() = runComposeUiTest {
        val owner = MovedOwner()
        runOnUiThread { owner.moveTo(Lifecycle.State.RESUMED) }
        val calls = calls(owner)
        waitForIdle()

        move(owner, Lifecycle.State.STARTED)
        move(owner, Lifecycle.State.RESUMED)

        assertEquals(0, calls.size)
    }
}
