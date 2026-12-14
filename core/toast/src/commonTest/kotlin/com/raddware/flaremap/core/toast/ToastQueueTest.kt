package com.raddware.flaremap.core.toast

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Two different messages; the queue compares them by value, never their text. */
private val SAVED = TestText("Saved", "تم الحفظ")
private val RANGE = TestText("Range changed", "تغيّر النطاق")

private val retry = ToastAction(RANGE) {}
private val t0 = Duration.ZERO

private fun ToastQueue.add(toast: Toast, now: Duration = t0): ToastQueue = show(toast, now).queue

private fun ToastQueue.ids(): List<Long> = visible.map { it.id }

private fun ToastQueue.waitingIds(): List<Long> = waiting.map { it.id }

class ToastQueueTest {
    @Test
    fun `the base times are 4 s plain, 10 s with an action, and Error and Undo stay`() {
        assertEquals(4.seconds, baseTimeout(Toast.Confirmation(SAVED)))
        assertEquals(4.seconds, baseTimeout(Toast.Info(SAVED)))
        assertEquals(10.seconds, baseTimeout(Toast.Info(SAVED, retry)))
        assertEquals(10.seconds, baseTimeout(Toast.Warning(SAVED, retry)))
        assertEquals(10.seconds, baseTimeout(Toast.Offline(SAVED, retry)))
        assertEquals(4.seconds, baseTimeout(Toast.Offline(SAVED)))
        assertNull(baseTimeout(Toast.Error(SAVED)))
        assertNull(baseTimeout(Toast.Error(SAVED, retry)))
        assertNull(baseTimeout(Toast.Undo(SAVED, {})))
    }

    @Test
    fun `an Error without an action takes the action place, because it stays`() {
        assertEquals(ToastSlot.Action, Toast.Error(SAVED).slot)
        assertEquals(ToastSlot.Plain, Toast.Warning(SAVED).slot)
        assertEquals(ToastSlot.Action, Toast.Warning(SAVED, retry).slot)
    }

    @Test
    fun `one plain toast shows and the next ones wait in order`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Confirmation(SAVED))

        assertEquals(listOf(1L), queue.ids())
        assertEquals(listOf(2L, 3L), queue.waitingIds())
        assertEquals(ToastStatus.Showing, queue.status(1))
        assertEquals(ToastStatus.Waiting, queue.status(2))
    }

    @Test
    fun `at most three wait, and a full queue drops its oldest`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Confirmation(SAVED))
            .add(Toast.Confirmation(RANGE)).add(Toast.Warning(SAVED))

        assertEquals(listOf(3L, 4L, 5L), queue.waitingIds())
        assertEquals(ToastStatus.Ended, queue.status(2))
    }

    @Test
    fun `a full queue never drops the undo offer`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Error(SAVED)).add(Toast.Info(SAVED))
            .add(Toast.Info(RANGE)).add(Toast.Confirmation(SAVED)).add(Toast.Confirmation(RANGE))
            .add(Toast.Warning(SAVED))

        assertEquals(ToastStatus.Waiting, queue.status(1))
        assertEquals(MAX_WAITING, queue.waiting.size)
    }

    @Test
    fun `a repeat of the showing toast restarts its timer and keeps its id`() {
        val shown = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0)

        val repeated = shown.show(Toast.Info(SAVED), 3.seconds)

        assertEquals(1L, repeated.id)
        assertEquals(listOf(1L), repeated.queue.ids())
        assertEquals(7.seconds, repeated.queue.nextDeadline())
    }

    @Test
    fun `a repeat of a waiting toast is left out`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE))

        val repeated = queue.show(Toast.Info(RANGE), t0)

        assertEquals(2L, repeated.id)
        assertEquals(listOf(2L), repeated.queue.waitingIds())
    }

    /** A sender builds its message anew each time; an equal one is the same message (ADR 0011 amendment, L10N-05). */
    @Test
    fun `an equal message built apart is a repeat, compared by value`() {
        val first = TestText("Saved", "تم الحفظ")
        val again = TestText("Saved", "تم الحفظ")
        assertNotSame(first, again)
        val queue = ToastQueue().add(Toast.Info(first)).add(Toast.Warning(RANGE, retry))

        val plain = queue.show(Toast.Info(again), t0)
        val action = plain.queue.show(Toast.Warning(TestText("Range changed", "تغيّر النطاق"), retry), t0)

        assertEquals(1L, plain.id)
        assertEquals(2L, action.id)
        assertEquals(listOf(2L, 1L), action.queue.ids())
        assertEquals(emptyList<Long>(), action.queue.waitingIds())
    }

    @Test
    fun `an equal text in another language is another message`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(TestText("Saved", "حُفظ")))

        assertEquals(listOf(2L), queue.waitingIds())
    }

    @Test
    fun `the same message in another kind is no repeat`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Confirmation(SAVED))

        assertEquals(listOf(2L), queue.waitingIds())
    }

    @Test
    fun `a plain toast shows above an open action toast`() {
        val queue = ToastQueue().add(Toast.Error(SAVED, retry)).add(Toast.Info(RANGE))

        assertEquals(listOf(1L, 2L), queue.ids())
    }

    @Test
    fun `a newer action toast takes the place and the older returns when it ends`() {
        val queue = ToastQueue().add(Toast.Info(SAVED, retry)).add(Toast.Confirmation(RANGE))
            .add(Toast.Error(RANGE, retry))

        assertEquals(listOf(3L, 2L), queue.ids())
        assertEquals(listOf(1L), queue.waitingIds())

        val after = queue.ended(3, ToastEnd.Closed)

        assertEquals(listOf(1L, 2L), after.ids())
        assertEquals(false, after.action?.shown)
    }

    @Test
    fun `a newer undo offer ends the older one, which never returns`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Undo(RANGE, {}))

        assertEquals(listOf(2L), queue.ids())
        assertEquals(ToastStatus.Ended, queue.status(1))
        assertEquals(emptyList(), queue.ended(2, ToastEnd.Closed).ids())
    }

    @Test
    fun `a newer undo offer also ends an older one that waits`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Error(SAVED)).add(Toast.Undo(RANGE, {}))

        assertEquals(ToastStatus.Ended, queue.status(1))
        assertEquals(listOf(3L), queue.ids())
        assertEquals(listOf(2L), queue.waitingIds())
    }

    @Test
    fun `an undo offer displaced by another action toast waits and returns`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Error(RANGE, retry))

        assertEquals(ToastStatus.Waiting, queue.status(1))
        assertEquals(ToastStatus.Showing, queue.ended(2, ToastEnd.Closed).status(1))
    }

    @Test
    fun `a newer undo offer with the same message is a new toast and ends the older one`() {
        val older = ToastQueue().add(Toast.Undo(SAVED, {}))
        val newer = {}

        val shown = older.show(Toast.Undo(SAVED, newer), t0)

        assertEquals(2L, shown.id)
        assertEquals(ToastStatus.Ended, shown.queue.status(1))
        assertEquals(listOf(2L), shown.queue.ids())
        assertEquals(newer, (shown.queue.action?.toast as Toast.Undo).onUndo)
    }

    @Test
    fun `a plain toast that gains an action is a new toast in the action place`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0)

        val shown = queue.show(Toast.Info(SAVED, retry), t0)

        assertEquals(2L, shown.id)
        assertEquals(1L, shown.queue.plain?.id)
        assertEquals(2L, shown.queue.action?.id)
        assertEquals(ToastSlot.Action, shown.queue.action?.toast?.slot)
    }

    @Test
    fun `an action toast that loses its action is a new toast in the plain place`() {
        val queue = ToastQueue().add(Toast.Info(SAVED, retry)).shown(1, 10.seconds, t0)

        val shown = queue.show(Toast.Info(SAVED), t0)

        assertEquals(2L, shown.id)
        assertEquals(1L, shown.queue.action?.id)
        assertEquals(2L, shown.queue.plain?.id)
    }

    @Test
    fun `a new plain toast drops the oldest waiting plain toast by send order`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Confirmation(SAVED))
            .add(Toast.Confirmation(RANGE)).add(Toast.Warning(RANGE)).add(Toast.Warning(SAVED))

        assertEquals(listOf(4L, 5L, 6L), queue.waitingIds())
        assertEquals(ToastStatus.Ended, queue.status(2))
        assertEquals(ToastStatus.Ended, queue.status(3))
    }

    @Test
    fun `a new plain toast is left out when every waiting toast was pushed aside`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Error(SAVED)).add(Toast.Error(RANGE))
            .add(Toast.Warning(SAVED, retry)).add(Toast.Warning(RANGE, retry))

        val shown = queue.show(Toast.Confirmation(SAVED), t0).let { it.queue.show(Toast.Confirmation(RANGE), t0) }

        assertEquals(ToastStatus.Ended, shown.queue.status(shown.id))
        assertEquals(ToastStatus.Showing, shown.queue.status(1))
        assertEquals(listOf(4L, 3L, 2L), shown.queue.waitingIds())
    }

    @Test
    fun `a showing error is never lost when three plain toasts wait and a newer action toast arrives`() {
        val queue = ToastQueue().add(Toast.Error(SAVED)).add(Toast.Info(SAVED)).add(Toast.Info(RANGE))
            .add(Toast.Confirmation(SAVED)).add(Toast.Confirmation(RANGE))

        val after = queue.add(Toast.Warning(RANGE, retry))

        assertEquals(listOf(6L, 2L), after.ids())
        assertEquals(ToastStatus.Waiting, after.status(1))
        assertEquals(ToastStatus.Ended, after.status(3))
        assertEquals(listOf(1L, 4L, 5L), after.waitingIds())
        assertEquals(ToastStatus.Showing, after.ended(6, ToastEnd.Closed).status(1))
    }

    @Test
    fun `ending the undo offer removes it, showing or waiting`() {
        val showing = ToastQueue().add(Toast.Undo(SAVED, {})).withoutUndo()
        val waiting = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Error(SAVED)).withoutUndo()

        assertEquals(ToastStatus.Ended, showing.status(1))
        assertEquals(ToastStatus.Ended, waiting.status(1))
        assertEquals(listOf(2L), waiting.ids())
    }

    @Test
    fun `the timer starts when the toast is shown, not when it is sent`() {
        val queue = ToastQueue().add(Toast.Info(SAVED))

        assertNull(queue.nextDeadline())
        assertEquals(listOf(1L), queue.expired(1.seconds * 100).ids())
        assertEquals(5.seconds, queue.shown(1, 4.seconds, 1.seconds).nextDeadline())
    }

    @Test
    fun `a toast that stays never times out`() {
        val queue = ToastQueue().add(Toast.Error(SAVED)).shown(1, null, t0)

        assertNull(queue.nextDeadline())
        assertEquals(listOf(1L), queue.expired(1.seconds * 1000).ids())
    }

    @Test
    fun `a timed out toast ends and the next one shows`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).shown(1, 4.seconds, t0)

        assertEquals(listOf(1L), queue.expired(4.seconds - 1.milliseconds).ids())
        val after = queue.expired(4.seconds)
        assertEquals(listOf(2L), after.ids())
        assertEquals(ToastStatus.Ended, after.status(1))
    }

    @Test
    fun `a pause stops the timer and a resume runs what was left`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0)
            .pause(1, ToastPause.Hover, 1.seconds)

        assertNull(queue.nextDeadline())
        assertEquals(listOf(1L), queue.expired(60.seconds).ids())
        assertEquals(13.seconds, queue.resume(1, ToastPause.Hover, 10.seconds).nextDeadline())
    }

    @Test
    fun `the timer runs only once every pause has ended`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0)
            .pause(1, ToastPause.Focus, t0).pause(1, ToastPause.ScreenReader, t0)
            .resume(1, ToastPause.Focus, 2.seconds)

        assertNull(queue.nextDeadline())
        assertEquals(7.seconds, queue.resume(1, ToastPause.ScreenReader, 3.seconds).nextDeadline())
    }

    @Test
    fun `a toast pressed before it is shown starts paused`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).pause(1, ToastPause.Press, t0).shown(1, 4.seconds, t0)

        assertNull(queue.nextDeadline())
        assertEquals(6.seconds, queue.resume(1, ToastPause.Press, 2.seconds).nextDeadline())
    }

    @Test
    fun `a repeat while paused restarts the full time but stays paused`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0).pause(1, ToastPause.Press, 3.seconds)
            .add(Toast.Info(SAVED), 5.seconds)

        assertNull(queue.nextDeadline())
        assertEquals(10.seconds, queue.resume(1, ToastPause.Press, 6.seconds).nextDeadline())
    }

    @Test
    fun `closing an unknown or ended toast changes nothing`() {
        val queue = ToastQueue().add(Toast.Info(SAVED))

        assertEquals(queue, queue.ended(42, ToastEnd.Closed))
        assertEquals(queue.ended(1, ToastEnd.Closed), queue.ended(1, ToastEnd.Closed).ended(1, ToastEnd.Closed))
    }

    @Test
    fun `closing a waiting toast takes it out of the queue`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).ended(2, ToastEnd.Closed)

        assertEquals(emptyList(), queue.waitingIds())
        assertEquals(listOf(1L), queue.ids())
    }

    // The `awaitEnded` amendment (ADR 0011): each step that removes a toast records why, in the same change.

    @Test
    fun `a toast whose time is up ends TimedOut`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0).expired(4.seconds)

        assertEquals(ToastEnd.TimedOut, queue.end(1))
    }

    @Test
    fun `the close button and dismiss are two reasons`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Error(SAVED))

        assertEquals(ToastEnd.Closed, queue.ended(1, ToastEnd.Closed).end(1))
        assertEquals(ToastEnd.Dismissed, queue.ended(1, ToastEnd.Dismissed).end(1))
        assertEquals(ToastEnd.Acted, queue.ended(2, ToastEnd.Acted).end(2))
    }

    @Test
    fun `a newer undo offer and a person switch end the offer Removed`() {
        val replaced = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Undo(RANGE, {}))
        val switched = ToastQueue().add(Toast.Undo(SAVED, {})).withoutUndo()

        assertEquals(ToastEnd.Removed, replaced.end(1))
        assertNull(replaced.end(2))
        assertEquals(ToastEnd.Removed, switched.end(1))
    }

    @Test
    fun `a toast dropped from a full queue ends Removed without having been shown`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Confirmation(SAVED))
            .add(Toast.Confirmation(RANGE)).add(Toast.Warning(SAVED))

        assertEquals(ToastEnd.Removed, queue.end(2))
    }

    @Test
    fun `the first reason stands and a later end changes nothing`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).ended(1, ToastEnd.Dismissed)

        assertEquals(queue, queue.ended(1, ToastEnd.Closed))
        assertEquals(queue, queue.withoutUndo())
        assertEquals(ToastEnd.Dismissed, queue.end(1))
    }

    @Test
    fun `waiting and being pushed aside are not ends`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE))
            .add(Toast.Undo(SAVED, {})).add(Toast.Error(RANGE, retry))

        assertNull(queue.end(2), "waiting")
        assertNull(queue.end(3), "pushed aside")
        assertEquals(emptyMap(), queue.ends)
    }

    @Test
    fun `a repeat is not an end and shares its toast's end`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0)
        val repeated = queue.show(Toast.Info(SAVED), 1.seconds)

        assertNull(repeated.queue.end(1))
        assertEquals(ToastEnd.TimedOut, repeated.queue.expired(5.seconds).end(repeated.id))
    }

    @Test
    fun `two toasts that time out together end in one step and the waiting ones fill both places`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Error(SAVED, retry)).add(Toast.Info(RANGE))
            .add(Toast.Warning(RANGE, retry)).shown(1, 4.seconds, t0)
            .ended(2, ToastEnd.Closed).shown(4, 4.seconds, t0)

        val after = queue.expired(4.seconds)

        assertEquals(ToastEnd.TimedOut, after.end(1))
        assertEquals(ToastEnd.TimedOut, after.end(4))
        assertEquals(listOf(3L), after.ids())
    }
}
