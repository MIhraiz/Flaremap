package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.EditorDraft
import com.raddware.flaremap.core.navigation.EditorDrafts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/** The kept stacks of [AppNavigator], the shown one last. */
internal typealias BackStacks = List<List<NavKey>>

/**
 * The user's navigation that waits for an answer, because it would drop an editor with something to lose (ADR 0004,
 * amendment of 2026-12-20). It decides; [AppNavigator] applies, and the shell asks. Used on the main dispatcher only.
 *
 * What is held is the result of the change, not the code that made it, so the answer does exactly what was asked for.
 * A newer change that has to wait takes its place, and any other change that is applied drops it.
 */
internal class HeldChange : EditorDrafts {
    private class Editor(val route: NavKey, val draft: () -> EditorDraft)

    private class Held(val stacks: BackStacks, val editors: List<Editor>)

    private val editors = mutableListOf<Editor>()
    private val held = MutableStateFlow<Held?>(null)

    /** Whether a change waits for the user's answer. */
    val isHeld: Flow<Boolean> = held.map { it != null }.distinctUntilChanged()

    /** The held change goes with the last editor it waits for. */
    override fun register(route: NavKey, draft: () -> EditorDraft): AutoCloseable {
        val editor = Editor(route, draft)
        editors += editor
        return AutoCloseable {
            editors -= editor
            held.value = held.value?.let { Held(it.stacks, it.editors - editor) }?.takeIf { it.editors.isNotEmpty() }
        }
    }

    /**
     * What the stacks become when the user changes them from [now] to [next]: [next], or still [now] while the change
     * waits. While the editor on top saves, nothing happens: covered by another screen, its leave would close nothing
     * (NAV-06).
     */
    fun judged(now: BackStacks, next: BackStacks): BackStacks {
        val top = now.last().last()
        val isRefused = editors.any { it.route == top && it.draft() == EditorDraft.Saving }
        if (next == now || isRefused) return now
        val asking = asking(now, next)
        held.value = if (asking.isEmpty()) null else Held(next, asking)
        return if (asking.isEmpty()) next else now
    }

    /** What the stacks become after a change that never waits: [next], for which a held change is dropped. */
    fun unasked(now: BackStacks, next: BackStacks): BackStacks {
        if (next != now) held.value = null
        return next
    }

    /** Ends the wait: the held stacks if the user agreed to [discard], otherwise [now]. */
    fun answered(now: BackStacks, discard: Boolean): BackStacks {
        val result = held.value?.stacks?.takeIf { discard } ?: now
        held.value = null
        return result
    }

    /** Whether the change from [now] to [next] would have to wait. */
    fun wouldAsk(now: BackStacks, next: BackStacks): Boolean = asking(now, next).isNotEmpty()

    /** The editors that [next] no longer has and that have something to lose. */
    private fun asking(now: BackStacks, next: BackStacks): List<Editor> {
        val dropped = now.flatten().toSet() - next.flatten().toSet()
        return editors.filter { it.route in dropped && it.draft() != EditorDraft.Unchanged }
    }
}

/** The features' way to the navigator's [HeldChange] (DI-02). */
@Single
internal class AppEditorDrafts(navigator: AppNavigator) : EditorDrafts by navigator.heldChange
