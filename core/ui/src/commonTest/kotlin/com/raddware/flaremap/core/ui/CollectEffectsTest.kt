package com.raddware.flaremap.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A lifecycle the test moves by hand, as an entry that starts and stops. */
private class TestOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    fun moveTo(state: Lifecycle.State) {
        registry.currentState = state
    }
}

/** An effect source like the Store's: a channel read once, as a flow. */
private class Source {
    val channel = Channel<String>(Channel.UNLIMITED)
    val flow = channel.receiveAsFlow()
}

private class Screen(val owner: TestOwner, val source: Source) {
    val received = mutableListOf<String>()
    var shown by mutableStateOf(true)
    val receivedLater = mutableListOf<String>()
    var useLater by mutableStateOf(false)

    @Composable
    fun Content() {
        CompositionLocalProvider(LocalLifecycleOwner provides owner) {
            if (shown) {
                // Chosen while composing, so a change gives CollectEffects a new lambda.
                val sink = if (useLater) receivedLater else received
                CollectEffects(source.flow) { sink += it }
            }
        }
    }
}

private fun ComposeUiTest.screen(state: Lifecycle.State): Screen {
    val owner = TestOwner()
    runOnUiThread { owner.moveTo(state) }
    val screen = Screen(owner, Source())
    setContent { screen.Content() }
    return screen
}

private fun ComposeUiTest.move(screen: Screen, state: Lifecycle.State) {
    runOnUiThread { screen.owner.moveTo(state) }
    waitForIdle()
}

class CollectEffectsTest {
    @Test
    fun collectsEffectsWhileTheLifecycleIsStarted() = runComposeUiTest {
        val screen = screen(Lifecycle.State.STARTED)
        screen.source.channel.trySend("one")
        screen.source.channel.trySend("two")
        waitForIdle()

        assertEquals(listOf("one", "two"), screen.received)
    }

    @Test
    fun doesNotCollectWhileStoppedAndDeliversOnceWhenItStartsAgain() = runComposeUiTest {
        val screen = screen(Lifecycle.State.CREATED)
        screen.source.channel.trySend("waiting")
        waitForIdle()
        assertTrue(screen.received.isEmpty())

        move(screen, Lifecycle.State.STARTED)
        assertEquals(listOf("waiting"), screen.received)

        move(screen, Lifecycle.State.CREATED)
        move(screen, Lifecycle.State.RESUMED)
        assertEquals(listOf("waiting"), screen.received)
    }

    @Test
    fun anEffectSentAfterAStopWaitsForTheNextStart() = runComposeUiTest {
        val screen = screen(Lifecycle.State.STARTED)
        move(screen, Lifecycle.State.CREATED)
        screen.source.channel.trySend("late")
        waitForIdle()
        assertTrue(screen.received.isEmpty())

        move(screen, Lifecycle.State.STARTED)
        assertEquals(listOf("late"), screen.received)
    }

    @Test
    fun stopsCollectingWhenItLeavesTheComposition() = runComposeUiTest {
        val screen = screen(Lifecycle.State.STARTED)
        screen.source.channel.trySend("before")
        waitForIdle()

        runOnUiThread { screen.shown = false }
        waitForIdle()
        screen.source.channel.trySend("after")
        waitForIdle()

        assertEquals(listOf("before"), screen.received)
    }

    @Test
    fun callsTheLatestOnEffectWithoutRestartingTheCollection() = runComposeUiTest {
        val screen = screen(Lifecycle.State.STARTED)
        screen.source.channel.trySend("first")
        waitForIdle()

        runOnUiThread { screen.useLater = true }
        waitForIdle()
        screen.source.channel.trySend("second")
        waitForIdle()

        assertEquals(listOf("first"), screen.received)
        assertEquals(listOf("second"), screen.receivedLater)
    }
}
