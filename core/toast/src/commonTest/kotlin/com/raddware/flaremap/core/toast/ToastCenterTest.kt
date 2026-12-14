package com.raddware.flaremap.core.toast

import kotlinx.coroutines.async
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private val FIRST = TestText("Press Back again to exit", "اضغط رجوع مرة أخرى للخروج")
private val SECOND = TestText("Entry deleted", "حُذف الإدخال")

class ToastCenterTest {
    private val time = TestTimeSource()
    private val center = ToastCenter(time.markNow())

    /** Lane S's exit toast: the second Back exits only while the first Back's toast is up (owner, 2026-12-05). */
    @Test
    fun `a sender sees its toast showing, then ended once its time is up`() {
        val exit = center.show(Toast.Info(FIRST))
        center.shown(center.queue.value.visible.single().id, 4.seconds)

        assertEquals(ToastStatus.Showing, exit.status)
        time += 4.seconds
        center.expire()
        assertEquals(ToastStatus.Ended, exit.status)
    }

    @Test
    fun `a repeat returns a handle to the same toast`() {
        val first = center.show(Toast.Info(FIRST))
        val second = center.show(Toast.Info(FIRST))

        second.dismiss()

        assertEquals(ToastStatus.Ended, first.status)
    }

    @Test
    fun `dismiss takes a toast away without running its action`() {
        var ran = 0
        val handle = center.show(Toast.Error(FIRST, ToastAction(SECOND) { ran++ }))

        handle.dismiss()
        handle.dismiss()

        assertEquals(ToastStatus.Ended, handle.status)
        assertEquals(0, ran)
    }

    @Test
    fun `acting ends the toast and runs its action once`() {
        var ran = 0
        val handle = center.show(Toast.Info(FIRST, ToastAction(SECOND) { ran++ }))
        val id = center.queue.value.visible.single().id

        center.act(id)
        center.act(id)

        assertEquals(ToastStatus.Ended, handle.status)
        assertEquals(1, ran)
    }

    @Test
    fun `Undo runs the newest offer's undo only`() {
        var older = 0
        var newer = 0
        center.show(Toast.Undo(FIRST, { older++ }))
        val offer = center.show(Toast.Undo(SECOND, { newer++ }))

        center.act(center.queue.value.visible.single().id)

        assertEquals(ToastStatus.Ended, offer.status)
        assertEquals(0, older)
        assertEquals(1, newer)
    }

    @Test
    fun `ending the undo offer ends it without undoing`() {
        var undone = 0
        val offer = center.show(Toast.Undo(FIRST, { undone++ }))

        center.endUndoOffer()

        assertEquals(ToastStatus.Ended, offer.status)
        assertEquals(0, undone)
    }

    @Test
    fun `a paused toast outlives its time and times out after it is resumed`() {
        val handle = center.show(Toast.Info(FIRST))
        val id = center.queue.value.visible.single().id
        center.shown(id, 4.seconds)
        time += 1.seconds
        center.pause(id, ToastPause.ScreenReader)
        time += 10.seconds
        center.expire()
        assertEquals(ToastStatus.Showing, handle.status)

        center.resume(id, ToastPause.ScreenReader)
        time += 3.seconds
        center.expire()

        assertEquals(ToastStatus.Ended, handle.status)
    }

    @Test
    fun `a newer undo offer ends the older handle, whose dismiss leaves the newer offer alone`() {
        val older = center.show(Toast.Undo(FIRST, {}))
        val newer = center.show(Toast.Undo(FIRST, {}))

        older.dismiss()

        assertEquals(ToastStatus.Ended, older.status)
        assertEquals(ToastStatus.Showing, newer.status)
    }

    // The `awaitEnded` amendment (ADR 0011): the end, its reason, and who may wait for it.

    private fun visibleId(): Long = center.queue.value.visible.last().id

    @Test
    fun `awaitEnded returns the reason of each end`() = runTest(UnconfinedTestDispatcher()) {
        val timedOut = center.show(Toast.Info(FIRST))
        center.shown(visibleId(), 4.seconds)
        val waits = async { timedOut.awaitEnded() }
        time += 4.seconds
        center.expire()
        assertEquals(ToastEnd.TimedOut, waits.await())

        val closed = center.show(Toast.Error(FIRST))
        center.close(visibleId())
        assertEquals(ToastEnd.Closed, closed.awaitEnded())

        val dismissed = center.show(Toast.Error(FIRST))
        dismissed.dismiss()
        assertEquals(ToastEnd.Dismissed, dismissed.awaitEnded())

        val acted = center.show(Toast.Error(FIRST, ToastAction(SECOND) {}))
        center.act(visibleId())
        assertEquals(ToastEnd.Acted, acted.awaitEnded())

        val switched = center.show(Toast.Undo(FIRST, {}))
        center.endUndoOffer()
        assertEquals(ToastEnd.Removed, switched.awaitEnded())
    }

    @Test
    fun `the end is final, a late call gets the same reason, and many callers get it together`() =
        runTest(UnconfinedTestDispatcher()) {
            val handle = center.show(Toast.Error(FIRST))
            val id = visibleId()
            val first = async { handle.awaitEnded() }
            val second = async { handle.awaitEnded() }

            handle.dismiss()
            center.close(id)

            assertEquals(ToastEnd.Dismissed, first.await())
            assertEquals(ToastEnd.Dismissed, second.await())
            assertEquals(ToastEnd.Dismissed, handle.awaitEnded())
        }

    @Test
    fun `waiting for a place is not an end`() = runTest(UnconfinedTestDispatcher()) {
        center.show(Toast.Info(FIRST))
        val waiting = center.show(Toast.Info(SECOND))
        val wait = async { waiting.awaitEnded() }

        yield()
        assertEquals(ToastStatus.Waiting, waiting.status)
        assertFalse(wait.isCompleted)

        waiting.dismiss()
        assertEquals(ToastEnd.Dismissed, wait.await())
    }

    @Test
    fun `the handles of a repeat share one end`() = runTest(UnconfinedTestDispatcher()) {
        var older = 0
        var newer = 0
        val first = center.show(Toast.Error(FIRST, ToastAction(SECOND) { older++ }))
        val second = center.show(Toast.Error(FIRST, ToastAction(SECOND) { newer++ }))
        val firstWait = async { first.awaitEnded() }
        val secondWait = async { second.awaitEnded() }

        center.act(visibleId())

        assertEquals(ToastEnd.Acted, firstWait.await())
        assertEquals(ToastEnd.Acted, secondWait.await())
        assertEquals(0, older)
        assertEquals(1, newer)
    }

    @Test
    fun `cancelling the wait leaves the toast, and the wait can start again`() = runTest(UnconfinedTestDispatcher()) {
        val handle = center.show(Toast.Error(FIRST))
        val wait = async { handle.awaitEnded() }

        wait.cancel()

        assertTrue(wait.isCancelled)
        assertEquals(ToastStatus.Showing, handle.status)
        val again = async { handle.awaitEnded() }
        handle.dismiss()
        assertEquals(ToastEnd.Dismissed, again.await())
    }

    @Test
    fun `on Acted the toast has ended when its action runs`() = runTest(UnconfinedTestDispatcher()) {
        var statusInAction: ToastStatus? = null
        lateinit var handle: ToastHandle
        handle = center.show(Toast.Error(FIRST, ToastAction(SECOND) { statusInAction = handle.status }))

        center.act(visibleId())

        assertEquals(ToastStatus.Ended, statusInAction)
        assertEquals(ToastEnd.Acted, handle.awaitEnded())
    }
}
