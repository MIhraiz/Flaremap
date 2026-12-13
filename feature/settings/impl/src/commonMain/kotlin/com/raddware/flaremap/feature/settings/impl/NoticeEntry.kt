package com.raddware.flaremap.feature.settings.impl

/** A notice in State with the sequence number the Reducer gave it, so it is named by that number, not its value. */
internal data class NoticeEntry<N>(val id: Int, val notice: N)

/**
 * The entries of [shown] that have not been sent yet, oldest first; [sent] holds the numbers of those the screen has
 * sent and not yet seen removed, and is brought up to date. Entries are matched by number, so a notice equal to one
 * just removed is still a new notice, even when the removal and the new one are reduced before the next composition
 * (MVI-10).
 */
internal fun <N> unsentNotices(shown: List<NoticeEntry<N>>, sent: MutableSet<Int>): List<NoticeEntry<N>> {
    sent.retainAll(shown.map(NoticeEntry<N>::id).toSet())
    val unsent = shown.filter { it.id !in sent }
    sent += unsent.map(NoticeEntry<N>::id)
    return unsent
}
