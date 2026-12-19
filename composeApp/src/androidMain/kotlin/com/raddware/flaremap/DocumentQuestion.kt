package com.raddware.flaremap

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal sealed interface DocumentAnswer<out T> {
    data class Chosen<T>(val document: T) : DocumentAnswer<T>

    /** The user closed the dialog. */
    data object Closed : DocumentAnswer<Nothing>

    /** There is no dialog to ask with. */
    data object NoDialog : DocumentAnswer<Nothing>
}

/**
 * One "where to save" question at a time, whose answer comes back later and apart from the call that asked. A document
 * chosen when nobody asks any more goes to [unclaimed]. Each activity has a dialog of its own, and Android may keep two
 * activities of the app alive, so it is told when each one is made and when it is gone. Used on the main thread only.
 *
 * @param A the activity.
 * @param T the document.
 */
internal class DocumentQuestion<A : Any, T : Any>(private val unclaimed: (T) -> Unit) {
    private val oneAtATime = Mutex()
    private var waiting: Question<A, T>? = null

    /** The dialogs of the living activities, the newest last. */
    private val dialogs = mutableListOf<Dialog<A>>()

    /** The open question. [owner] is the activity its answer comes to, `null` until a destroyed one is made again. */
    private class Question<A, T>(var owner: A?) {
        val answer = CompletableDeferred<DocumentAnswer<T>>()
    }

    private class Dialog<A>(val owner: A, val open: (name: String) -> Boolean)

    /** The activity [owner] was made. [open] opens its dialog with a file name filled in and says whether it could. */
    fun dialogMade(owner: A, open: (name: String) -> Boolean) {
        dialogs += Dialog(owner, open)
        waiting?.let { asked -> if (asked.owner == null) asked.owner = owner }
    }

    /**
     * The activity [owner] was destroyed, and the dialog of the one before it is used again. If the open question is
     * its own: closed [forGood], its dialog answers nobody; otherwise the activity made next brings the answer.
     */
    fun dialogGone(owner: A, forGood: Boolean) {
        dialogs.removeAll { it.owner === owner }
        val asked = waiting
        if (asked?.owner !== owner) return
        if (forGood) answered(null) else asked.owner = null
    }

    /** Opens the newest activity's dialog with [name] filled in and waits for [answered]. */
    suspend fun ask(name: String): DocumentAnswer<T> = oneAtATime.withLock {
        // Looked up here, because the activity may have been made again while this waited for another question.
        val dialog = dialogs.lastOrNull() ?: return DocumentAnswer.NoDialog
        val asked = Question<A, T>(dialog.owner)
        waiting = asked
        try {
            if (dialog.open(name)) asked.answer.await() else DocumentAnswer.NoDialog
        } finally {
            waiting = null
        }
    }

    /** The dialog's answer: the document chosen, or `null` when it was closed. */
    fun answered(document: T?) {
        val asked = waiting
        waiting = null
        when {
            asked != null -> asked.answer.complete(document?.let { DocumentAnswer.Chosen(it) } ?: DocumentAnswer.Closed)
            document != null -> unclaimed(document)
        }
    }
}
