package com.raddware.flaremap.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The saved back stacks, one per kept top-level destination, in the order the host shows them: the shown stack last,
 * each stack bottom first (Memento, ADR 0004). There is at least one stack, no stack is empty, because a stack always
 * has its root, and no two stacks share a root; a decoded one that breaks any of these fails here. Each route is
 * encoded polymorphically, so a format can only encode or decode it with a serializers module in which every route is
 * registered.
 */
@Serializable
public data class NavigationSnapshot(val stacks: List<List<NavKey>>) {
    init {
        require(stacks.isNotEmpty()) { "A saved navigation has at least one stack" }
        require(stacks.none { it.isEmpty() }) { "A saved back stack has at least its root" }
        require(stacks.map { it.first() }.toSet().size == stacks.size) { "Two saved stacks have the same root" }
    }
}
