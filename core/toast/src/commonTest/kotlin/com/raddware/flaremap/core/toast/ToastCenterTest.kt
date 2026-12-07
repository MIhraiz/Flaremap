package com.raddware.flaremap.core.toast

import flaremap.core.toast.generated.resources.Res
import flaremap.core.toast.generated.resources.toast_dismiss
import flaremap.core.toast.generated.resources.toast_undo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private val FIRST = Res.string.toast_undo
private val SECOND = Res.string.toast_dismiss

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
}
