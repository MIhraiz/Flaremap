package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey

/**
 * Screens that asked to leave while something else was on top of them, such as an illness editor saved beside the
 * check-in pane: each leaves as soon as it is on top of its stack, in the change that puts it there, and is forgotten
 * once it is in no stack (NAV-06: a leave pops only its own screen, and only from the top). Used on the main dispatcher
 * only.
 */
internal class WaitingLeaves {
    private class Leave(val route: NavKey, val alsoLeaving: (NavKey) -> Boolean)

    private val waiting = mutableListOf<Leave>()

    /** [route] leaves when it is on top, and the screen under it with it when [alsoLeaving] accepts that one. */
    fun add(route: NavKey, alsoLeaving: (NavKey) -> Boolean) {
        if (waiting.none { it.route == route }) waiting += Leave(route, alsoLeaving)
    }

    /** [stacks] with every waiting screen on top of its stack gone, also one that is on top once another went. */
    fun applied(stacks: BackStacks): BackStacks {
        var result = stacks
        repeat(waiting.size) {
            result = result.map { stack ->
                val leave = waiting.firstOrNull { it.route == stack.last() }
                when {
                    leave == null || stack.size < 2 -> stack
                    stack.size > 2 && leave.alsoLeaving(stack[stack.lastIndex - 1]) -> stack.dropLast(2)
                    else -> stack.dropLast(1)
                }
            }
        }
        return result
    }

    /**
     * [stacks] as they will be once every waiting screen has left, wherever it is now: what is saved, so a screen that
     * has left in all but its place, such as a new illness saved beside the check-in pane, never comes back after the
     * process ends and is saved again. A root never goes.
     */
    fun left(stacks: BackStacks): BackStacks = stacks.map { stack ->
        val kept = stack.toMutableList()
        for (leave in waiting) {
            val at = kept.indexOf(leave.route)
            if (at < 1) continue
            kept.removeAt(at)
            if (at > 1 && leave.alsoLeaving(kept[at - 1])) kept.removeAt(at - 1)
        }
        kept
    }

    /** Forgets the screens that are in none of [stacks]. */
    fun keepOnly(stacks: BackStacks) {
        val kept = stacks.flatten().toSet()
        waiting.removeAll { it.route !in kept }
    }
}
