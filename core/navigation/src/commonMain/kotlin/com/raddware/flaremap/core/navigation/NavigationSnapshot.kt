package com.raddware.flaremap.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The saved back stacks, one per kept top-level destination, in the order the host shows them: the shown stack last,
 * each stack bottom first (Memento, ADR 0004). There is at least one stack, no stack is empty, because a stack always
 * has its root, and no two stacks share a root; a decoded one that breaks any of these fails here. Each route is
 * encoded polymorphically, so a format can only encode or decode it with a serializers module in which every route is
 * registered.
 *
 * [nextOpening] is the number for the next route that is told apart by one, such as a check-in or an editor (ADR 0004,
 * addenda of 2026-12-23), past the numbers of every kind: a screen that was still to leave is not in [stacks], but what
 * the host saved for it is, so its number must not come back. State saved before this field existed has none, and it
 * starts at 0.
 */
@Serializable
public data class NavigationSnapshot(val stacks: List<List<NavKey>>, val nextOpening: Int = 0) {
    init {
        require(stacks.isNotEmpty()) { "A saved navigation has at least one stack" }
        require(stacks.none { it.isEmpty() }) { "A saved back stack has at least its root" }
        require(stacks.map { it.first() }.toSet().size == stacks.size) { "Two saved stacks have the same root" }
    }
}
