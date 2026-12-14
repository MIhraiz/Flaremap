package com.raddware.flaremap.core.toast

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Different messages; the queue compares them by value, never their text. */
private val SAVED = TestText("Saved", "تم الحفظ")
private val RANGE = TestText("Range changed", "تغيّر النطاق")
private val MOVED = TestText("Entry moved", "نُقل الإدخال")
private val COPIED = TestText("Entry copied", "نُسخ الإدخال")

private val retry = ToastAction(RANGE) {}
private val t0 = Duration.ZERO

private fun ToastQueue.add(toast: Toast, now: Duration = t0): ToastQueue = show(toast, now).queue

/** The host's report that the stack as it is now has room beside it. */
private fun ToastQueue.fits(): ToastQueue = roomReported(stack, fits = true)

/** The host's report that the stack as it is now has no room beside it. */
private fun ToastQueue.full(): ToastQueue = roomReported(stack, fits = false)

/** Sends [toasts] one by one, the host reporting room after each, as a host with space does. */
private fun ToastQueue.stacked(vararg toasts: Toast): ToastQueue = toasts.fold(this) { queue, toast ->
    queue.add(toast).fits()
}

private fun ToastQueue.ids(): List<Long> = visible.map { it.id }

private fun ToastQueue.waitingIds(): List<Long> = waiting.map { it.id }

/** ADR 0011, "toasts stack", rules 1 to 10, and the `awaitEnded` amendment: every rule is a row here. */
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

    // Rules 1 and 2: two lists, and the order of waiting.

    @Test
    fun `a toast sent to an empty stack shows at once`() {
        val queue = ToastQueue().add(Toast.Info(SAVED))

        assertEquals(listOf(1L), queue.ids())
        assertEquals(ToastStatus.Showing, queue.status(1))
    }

    @Test
    fun `newer toasts stack on top in the order shown, three at most, and the rest wait in send order`() {
        val queue = ToastQueue().stacked(
            Toast.Info(SAVED),
            Toast.Info(RANGE),
            Toast.Confirmation(SAVED),
            Toast.Confirmation(RANGE),
            Toast.Warning(SAVED),
        )

        assertEquals(listOf(1L, 2L, 3L), queue.ids())
        assertEquals(listOf(4L, 5L), queue.waitingIds())
        assertEquals(ToastStatus.Waiting, queue.status(4))
    }

    @Test
    fun `undo offers and Errors wait at the front, each group in send order`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE), Toast.Info(MOVED))
            .add(Toast.Info(COPIED, retry))
            .add(Toast.Error(SAVED))
            .add(Toast.Warning(SAVED, retry))
            .add(Toast.Undo(SAVED, {}))
            .add(Toast.Error(RANGE, retry))

        assertEquals(listOf(1L, 2L, 3L), queue.ids(), "nothing visible is pushed out")
        assertEquals(listOf(5L, 7L, 8L, 4L, 6L), queue.waitingIds())
    }

    @Test
    fun `an Info, Warning or Offline toast with an action waits behind an Error, with the others`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE), Toast.Info(MOVED))
            .add(Toast.Info(SAVED, retry))
            .add(Toast.Warning(SAVED, retry))
            .add(Toast.Offline(SAVED, retry))
            .add(Toast.Error(COPIED))

        assertEquals(listOf(7L, 4L, 5L, 6L), queue.waitingIds())
    }

    // Rule 3: coming forward, one rule after every step.

    @Test
    fun `a waiting toast comes forward when one ends and the host reports room for the new stack`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE), Toast.Info(MOVED))
            .add(Toast.Info(COPIED))

        val ended = queue.ended(1, ToastEnd.Closed)
        assertEquals(listOf(2L, 3L), ended.ids(), "room is unknown after the end")

        val after = ended.fits()
        assertEquals(listOf(2L, 3L, 4L), after.ids())
        assertEquals(ToastStatus.Showing, after.status(4))
    }

    @Test
    fun `an empty stack always admits one, and only one`() {
        val queue = ToastQueue().add(Toast.Error(SAVED)).add(Toast.Error(RANGE)).add(Toast.Error(SAVED, retry))

        val after = queue.ended(1, ToastEnd.Closed)

        assertEquals(listOf(2L), after.ids())
        assertEquals(listOf(3L), after.waitingIds())
    }

    @Test
    fun `within a step the toast that can show comes forward before the waiting list is counted`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {}))
            .add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Info(MOVED))

        val after = queue.add(Toast.Undo(RANGE, {}))

        assertEquals(listOf(5L), after.ids())
        assertEquals(listOf(2L, 3L, 4L), after.waitingIds(), "nothing dropped: the new offer is not counted as waiting")
    }

    // Rule 4: ending, and closing up.

    @Test
    fun `a toast that ends in the middle leaves and the others keep their order`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Error(SAVED), Toast.Info(RANGE))

        val after = queue.ended(2, ToastEnd.Closed)

        assertEquals(listOf(1L, 3L), after.ids())
    }

    @Test
    fun `a toast that waited at the front sits above toasts sent after it`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE), Toast.Info(MOVED))
            .add(Toast.Confirmation(SAVED))
            .add(Toast.Error(SAVED))

        val after = queue.ended(1, ToastEnd.Closed).fits()

        assertEquals(listOf(2L, 3L, 5L), after.ids())
        assertEquals(listOf(4L), after.waitingIds())
    }

    // Rule 5: a timer per toast.

    @Test
    fun `each visible toast has its own timer, started when it is shown`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE, retry))
            .shown(1, 4.seconds, t0).shown(2, 10.seconds, 1.seconds)

        assertEquals(4.seconds, queue.nextDeadline())
        val after = queue.expired(4.seconds)
        assertEquals(listOf(2L), after.ids())
        assertEquals(11.seconds, after.nextDeadline())
    }

    @Test
    fun `a pause stops that toast's timer only`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE))
            .shown(1, 4.seconds, t0).shown(2, 4.seconds, t0)
            .pause(1, ToastPause.Hover, 1.seconds)

        val after = queue.expired(4.seconds)

        assertEquals(listOf(1L), after.ids())
        assertEquals(ToastEnd.TimedOut, after.end(2))
        assertEquals(13.seconds, after.resume(1, ToastPause.Hover, 10.seconds).nextDeadline())
    }

    @Test
    fun `a waiting toast has no timer, and its time starts when it is shown`() {
        val queue = ToastQueue().add(Toast.Error(SAVED)).add(Toast.Info(SAVED)).shown(1, null, t0)

        assertNull(queue.nextDeadline())
        assertEquals(listOf(2L), queue.expired(100.seconds).waitingIds())
        val after = queue.ended(1, ToastEnd.Closed).shown(2, 4.seconds, 100.seconds)
        assertEquals(104.seconds, after.nextDeadline())
    }

    @Test
    fun `two toasts that time out together end in one step`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).fits().add(Toast.Info(RANGE))
            .add(Toast.Info(MOVED)).add(Toast.Info(COPIED))
            .shown(1, 4.seconds, t0).shown(2, 4.seconds, t0)

        val after = queue.expired(4.seconds)

        assertEquals(ToastEnd.TimedOut, after.end(1))
        assertEquals(ToastEnd.TimedOut, after.end(2))
        assertEquals(listOf(3L), after.ids())
        assertEquals(listOf(4L), after.waitingIds())
    }

    @Test
    fun `the timer starts when the toast is shown, not when it is sent`() {
        val queue = ToastQueue().add(Toast.Info(SAVED))

        assertNull(queue.nextDeadline())
        assertEquals(listOf(1L), queue.expired(100.seconds).ids())
        assertEquals(5.seconds, queue.shown(1, 4.seconds, 1.seconds).nextDeadline())
    }

    @Test
    fun `a toast that stays never times out`() {
        val queue = ToastQueue().add(Toast.Error(SAVED)).shown(1, null, t0)

        assertNull(queue.nextDeadline())
        assertEquals(listOf(1L), queue.expired(1000.seconds).ids())
    }

    @Test
    fun `a timed out toast ends just at its deadline`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0)

        assertEquals(listOf(1L), queue.expired(4.seconds - 1.milliseconds).ids())
        assertEquals(ToastStatus.Ended, queue.expired(4.seconds).status(1))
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

    // Rule 6: a repeat stays one toast, in its place.

    @Test
    fun `a repeat of a visible toast restarts its timer and keeps its id and place`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE)).shown(1, 4.seconds, t0)

        val repeated = queue.show(Toast.Info(SAVED), 3.seconds)

        assertEquals(1L, repeated.id)
        assertEquals(listOf(1L, 2L), repeated.queue.ids())
        assertEquals(7.seconds, repeated.queue.nextDeadline())
    }

    @Test
    fun `a repeat of a waiting toast takes the newer callbacks and stays where it waits`() {
        val newer = {}
        val queue = ToastQueue().add(Toast.Error(SAVED)).add(Toast.Error(RANGE, ToastAction(SAVED) {}))
            .add(Toast.Error(MOVED))

        val repeated = queue.show(Toast.Error(RANGE, ToastAction(SAVED, onAction = newer)), t0)

        assertEquals(2L, repeated.id)
        assertEquals(listOf(2L, 3L), repeated.queue.waitingIds())
        assertEquals(newer, (repeated.queue.entry(2)?.toast as Toast.Error).action?.onAction)
    }

    @Test
    fun `a repeat while paused restarts the full time but stays paused`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0).pause(1, ToastPause.Press, 3.seconds)
            .add(Toast.Info(SAVED), 5.seconds)

        assertNull(queue.nextDeadline())
        assertEquals(10.seconds, queue.resume(1, ToastPause.Press, 6.seconds).nextDeadline())
    }

    /** A sender builds its message anew each time; an equal one is the same message (ADR 0011 amendment, L10N-05). */
    @Test
    fun `an equal message built apart is a repeat, compared by value`() {
        val first = TestText("Saved", "تم الحفظ")
        val again = TestText("Saved", "تم الحفظ")
        assertNotSame(first, again)
        val queue = ToastQueue().add(Toast.Info(first))

        val repeated = queue.show(Toast.Info(again), t0)

        assertEquals(1L, repeated.id)
        assertEquals(listOf(1L), repeated.queue.ids())
        assertEquals(emptyList(), repeated.queue.waitingIds())
    }

    @Test
    fun `an equal text in another language, or the same message in another kind, is another toast`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(TestText("Saved", "حُفظ")))
            .add(Toast.Confirmation(SAVED))

        assertEquals(listOf(2L, 3L), queue.waitingIds())
    }

    @Test
    fun `a toast that gains or loses its action is a new toast`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(SAVED, retry))
            .add(Toast.Error(SAVED)).add(Toast.Error(SAVED, retry))

        assertEquals(listOf(1L), queue.ids())
        assertEquals(listOf(3L, 4L, 2L), queue.waitingIds())
    }

    // Rule 7: one undo offer; replacing it is one step (S21, S609).

    @Test
    fun `a newer undo offer ends the visible one, which never returns, and goes on top`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Undo(SAVED, {}))

        val after = queue.add(Toast.Undo(RANGE, {})).fits()

        assertEquals(ToastEnd.Removed, after.end(2))
        assertEquals(listOf(1L, 3L), after.ids())
        assertEquals(ToastStatus.Ended, after.ended(3, ToastEnd.Closed).fits().status(2))
    }

    @Test
    fun `a newer undo offer with the same message is a new toast with its own handle`() {
        val newer = {}
        val shown = ToastQueue().add(Toast.Undo(SAVED, {})).show(Toast.Undo(SAVED, newer), t0)

        assertEquals(2L, shown.id)
        assertEquals(ToastStatus.Ended, shown.queue.status(1))
        assertEquals(listOf(2L), shown.queue.ids())
        assertEquals(newer, (shown.queue.visible.single().toast as Toast.Undo).onUndo)
    }

    @Test
    fun `a newer undo offer also ends an older one that waits, and waits at the back of the front group`() {
        val queue = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE), Toast.Info(MOVED))
            .add(Toast.Error(SAVED)).add(Toast.Undo(SAVED, {})).add(Toast.Info(COPIED))

        val after = queue.add(Toast.Undo(RANGE, {}))

        assertEquals(ToastEnd.Removed, after.end(5))
        assertEquals(listOf(4L, 7L, 6L), after.waitingIds())
    }

    @Test
    fun `an Error waiting before the new offer comes forward first, and nothing comes between the two changes`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Error(SAVED))

        val after = queue.add(Toast.Undo(RANGE, {}))

        assertEquals(listOf(2L), after.ids())
        assertEquals(listOf(3L), after.waitingIds())
    }

    @Test
    fun `with only other toasts waiting, the new offer shows at once and none of them comes forward between`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Info(SAVED))

        val after = queue.add(Toast.Undo(RANGE, {}))

        assertEquals(listOf(3L), after.ids())
        assertEquals(listOf(2L), after.waitingIds())
    }

    @Test
    fun `replacing the offer in a full stack brings nothing forward until the host reports room`() {
        val queue = ToastQueue().stacked(Toast.Undo(SAVED, {}), Toast.Info(SAVED), Toast.Info(RANGE))

        val replaced = queue.add(Toast.Undo(RANGE, {}))

        assertEquals(listOf(2L, 3L), replaced.ids())
        assertEquals(listOf(4L), replaced.waitingIds())
        assertEquals(listOf(2L, 3L, 4L), replaced.fits().ids())
    }

    // Rule 8: a person switch.

    @Test
    fun `a person switch ends the offer, showing or waiting, and the others close up`() {
        val showing = ToastQueue().stacked(Toast.Info(SAVED), Toast.Undo(SAVED, {}), Toast.Info(RANGE)).withoutUndo()
        val waiting = ToastQueue().add(Toast.Error(SAVED)).add(Toast.Undo(SAVED, {})).withoutUndo()

        assertEquals(ToastEnd.Removed, showing.end(2))
        assertEquals(listOf(1L, 3L), showing.ids())
        assertEquals(ToastEnd.Removed, waiting.end(2))
        assertEquals(listOf(1L), waiting.ids())
        assertEquals(emptyList(), waiting.waitingIds())
    }

    @Test
    fun `after a person switch the next waiting toast comes forward`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).add(Toast.Info(SAVED))

        assertEquals(listOf(2L), queue.withoutUndo().ids())
    }

    // Rule 9: the waiting list's limit (S18).

    @Test
    fun `at most three wait, and one more drops the oldest waiting toast that hides by itself`() {
        val queue = ToastQueue().stacked(Toast.Error(SAVED), Toast.Error(RANGE), Toast.Error(MOVED))
            .add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Confirmation(SAVED))
            .add(Toast.Confirmation(RANGE))

        assertEquals(listOf(5L, 6L, 7L), queue.waitingIds())
        assertEquals(ToastEnd.Removed, queue.end(4))
        assertEquals(ToastStatus.Ended, queue.status(4))
    }

    @Test
    fun `an undo offer or an Error joining the front can drop a plain toast sent before it`() {
        val queue = ToastQueue().stacked(Toast.Error(SAVED), Toast.Error(RANGE), Toast.Error(MOVED))
            .add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Confirmation(SAVED))

        val after = queue.add(Toast.Undo(SAVED, {}))

        assertEquals(listOf(7L, 5L, 6L), after.waitingIds())
        assertEquals(ToastEnd.Removed, after.end(4))
    }

    @Test
    fun `a toast that stays, an undo offer or a toast with an action is never dropped, so more may wait`() {
        val queue = ToastQueue().stacked(Toast.Error(SAVED), Toast.Error(RANGE), Toast.Error(MOVED))
            .add(Toast.Undo(SAVED, {})).add(Toast.Error(COPIED)).add(Toast.Info(SAVED, retry))
            .add(Toast.Warning(SAVED, retry))

        assertEquals(listOf(4L, 5L, 6L, 7L), queue.waitingIds())
        assertEquals(emptyMap(), queue.ends)
    }

    @Test
    fun `the new toast is dropped when it is the only one that can be, ending Removed unseen`() {
        val queue = ToastQueue().stacked(Toast.Error(SAVED), Toast.Error(RANGE), Toast.Error(MOVED))
            .add(Toast.Undo(SAVED, {})).add(Toast.Error(COPIED)).add(Toast.Info(SAVED, retry))

        val shown = queue.show(Toast.Confirmation(SAVED), t0)

        assertEquals(7L, shown.id)
        assertEquals(ToastStatus.Ended, shown.queue.status(7))
        assertEquals(ToastEnd.Removed, shown.queue.end(7))
        assertEquals(listOf(4L, 5L, 6L), shown.queue.waitingIds())
    }

    // Rule 10: room, tied to the stack it was measured on.

    @Test
    fun `an empty stack admits one with room unknown and with no room`() {
        val unknown = ToastQueue().add(Toast.Info(SAVED))
        val none = ToastQueue().full().add(Toast.Info(SAVED))

        assertEquals(StackRoom.Unknown, ToastQueue().room)
        assertEquals(listOf(1L), unknown.ids())
        assertEquals(listOf(1L), none.ids())
    }

    @Test
    fun `a second toast does not come forward until the host reports yes for the current stack`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE))

        assertEquals(listOf(1L), queue.ids())
        assertEquals(listOf(1L), queue.full().ids(), "no room")
        assertEquals(listOf(1L, 2L), queue.fits().ids())
    }

    @Test
    fun `one report of yes brings one toast forward, not two`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE)).add(Toast.Info(MOVED))

        val after = queue.fits()

        assertEquals(listOf(1L, 2L), after.ids())
        assertEquals(listOf(3L), after.waitingIds())
        assertEquals(StackRoom.Unknown, after.room)
    }

    @Test
    fun `a report for an old stack is ignored`() {
        val twoVisible = ToastQueue().stacked(Toast.Info(SAVED), Toast.Info(RANGE))
        val measuredWithTwo = twoVisible.stack
        val threeVisible = twoVisible.add(Toast.Info(MOVED)).add(Toast.Info(COPIED))
        assertEquals(listOf(1L, 2L, 3L), threeVisible.ids())

        val late = threeVisible.ended(1, ToastEnd.Closed).roomReported(measuredWithTwo, fits = true)

        assertEquals(listOf(2L, 3L), late.ids(), "a yes for two toasts brings no toast beside the current two")
        assertEquals(StackRoom.Unknown, late.room)
        assertEquals(threeVisible, threeVisible.roomReported(measuredWithTwo, fits = true))
    }

    @Test
    fun `an end makes room unknown, and nothing comes forward beside others until the report for the new stack`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).fits().add(Toast.Info(RANGE)).add(Toast.Info(MOVED)).full()
        val before = queue.stack

        val ended = queue.ended(2, ToastEnd.Closed)

        assertEquals(StackRoom.Unknown, ended.room)
        assertTrue(ended.stack > before)
        assertEquals(listOf(1L), ended.ids())
        assertEquals(listOf(1L, 3L), ended.fits().ids())
    }

    @Test
    fun `a report of yes with nothing waiting changes nothing but the value`() {
        val queue = ToastQueue().add(Toast.Info(SAVED))

        val after = queue.fits()

        assertEquals(StackRoom.Yes, after.room)
        assertEquals(queue.copy(room = StackRoom.Yes), after)
        assertEquals(listOf(1L, 2L), after.add(Toast.Info(RANGE)).ids(), "the yes still holds for the next toast")
    }

    @Test
    fun `the count goes up when a toast comes forward or a visible one ends, and not for a waiting one`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE))
        assertEquals(1L, queue.stack, "one toast came forward")

        assertEquals(1L, queue.ended(2, ToastEnd.Dismissed).stack, "a waiting toast ended")
        assertEquals(3L, queue.ended(1, ToastEnd.Dismissed).stack, "a visible toast ended, then the next came forward")
    }

    // Ending: unknown ids, waiting toasts.

    @Test
    fun `closing an unknown or ended toast changes nothing`() {
        val queue = ToastQueue().add(Toast.Info(SAVED))

        assertEquals(queue, queue.ended(42, ToastEnd.Closed))
        assertEquals(queue.ended(1, ToastEnd.Closed), queue.ended(1, ToastEnd.Closed).ended(1, ToastEnd.Closed))
    }

    @Test
    fun `closing a waiting toast takes it out of the waiting list and leaves the stack as it is`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE))

        val after = queue.ended(2, ToastEnd.Dismissed)

        assertEquals(emptyList(), after.waitingIds())
        assertEquals(listOf(1L), after.ids())
        assertEquals(queue.stack, after.stack)
    }

    // The `awaitEnded` amendment (ADR 0011): each step that removes a toast records why, in the same change.

    @Test
    fun `a toast whose time is up ends TimedOut`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0).expired(4.seconds)

        assertEquals(ToastEnd.TimedOut, queue.end(1))
    }

    @Test
    fun `the close button, dismiss and the action are three reasons`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Error(SAVED))

        assertEquals(ToastEnd.Closed, queue.ended(1, ToastEnd.Closed).end(1))
        assertEquals(ToastEnd.Dismissed, queue.ended(1, ToastEnd.Dismissed).end(1))
        assertEquals(ToastEnd.Acted, queue.ended(2, ToastEnd.Acted).end(2))
    }

    @Test
    fun `the first reason stands and a later end changes nothing`() {
        val queue = ToastQueue().add(Toast.Undo(SAVED, {})).ended(1, ToastEnd.Dismissed)

        assertEquals(queue, queue.ended(1, ToastEnd.Closed))
        assertEquals(queue, queue.withoutUndo())
        assertEquals(ToastEnd.Dismissed, queue.end(1))
    }

    @Test
    fun `waiting is not an end, and a waiting toast can end without having been shown`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).add(Toast.Info(RANGE))

        assertNull(queue.end(2))
        assertEquals(emptyMap(), queue.ends)
        assertEquals(ToastEnd.Dismissed, queue.ended(2, ToastEnd.Dismissed).end(2))
    }

    @Test
    fun `a repeat is not an end and shares its toast's end`() {
        val queue = ToastQueue().add(Toast.Info(SAVED)).shown(1, 4.seconds, t0)
        val repeated = queue.show(Toast.Info(SAVED), 1.seconds)

        assertNull(repeated.queue.end(1))
        assertEquals(ToastEnd.TimedOut, repeated.queue.expired(5.seconds).end(repeated.id))
    }
}
