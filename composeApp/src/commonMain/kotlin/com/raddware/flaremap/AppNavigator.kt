package com.raddware.flaremap

import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.checkin.api.CheckInRoute
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single
import kotlin.coroutines.EmptyCoroutineContext

/** Where the app starts, and where Back at another destination's root returns to (ADR 0004). */
internal val StartRoute: NavKey = DemoListRoute

/**
 * The back stacks of the top-level destinations, one per open destination, each named by its root route (ADR 0004,
 * amendment of 2026-12-05). The host gets every kept stack in one list, the shown one last, so the entries of a
 * destination the user left keep their saved state and ViewModels. Owner, 2026-12-05 ("Back goes to Today"): Back at
 * the root of another destination returns to the start destination, and going to the start destination, by Back or by
 * switching, drops every other stack; switching between other destinations keeps both. So the start stack is the only
 * stack or the one directly below the shown one, and a predictive back gesture shows it.
 *
 * Every change is handed to the main dispatcher, whichever dispatcher the caller is on, and changes apply in call
 * order (NAV-04). No coroutine scope is needed: each change is a plain block given to the dispatcher (KT-05). The
 * list and the shown destination are mirrored into flows in the same block, because snapshot state is not seen as a
 * `Flow` without a composition (ADR 0010, "Not verified").
 */
@Single
internal class AppNavigator(private val dispatchers: AppDispatchers) : Navigator {
    /** The kept stacks, the shown one last; changed only on the main dispatcher or by [restore]. */
    private var stacks: List<List<NavKey>> = listOf(listOf(StartRoute))
    private val shown = mutableStateListOf(StartRoute)
    private val mirror = MutableStateFlow(shown.toList())
    private val destination = MutableStateFlow(StartRoute)
    private val shownStack = MutableStateFlow(listOf<NavKey>(StartRoute))

    /** The host's list as a `Flow`, for app code that observes it outside a composition, such as the open item. */
    val backStackFlow: StateFlow<List<NavKey>> = mirror.asStateFlow()

    /** The root route of the shown destination, for the shell (ADR 0004). */
    val activeDestination: StateFlow<NavKey> = destination.asStateFlow()

    /**
     * The shown stack alone (its first route is the shown destination's root), published in the same block as the
     * rest, so the shell reads the destination and whether it is at its root from one observation.
     */
    val shownStackFlow: StateFlow<List<NavKey>> = shownStack.asStateFlow()

    override val backStack: List<NavKey> get() = shown

    override val canGoBack: Boolean get() = shown.size > 1

    override fun navigate(route: NavKey) {
        change { editShown { it + route } }
    }

    /**
     * Pushes [route] onto the shown stack, or puts it in place of the top route when [replaces] accepts that one, in
     * one change on the main dispatcher, so nothing ever sees the stack between the two (L5). The top is judged when
     * the change runs, after every change queued before it (NAV-04).
     */
    fun navigateReplacing(route: NavKey, replaces: (NavKey) -> Boolean) {
        change { editShown { stack -> if (replaces(stack.last())) stack.dropLast(1) + route else stack + route } }
    }

    /**
     * Opens a new check-in on the shown stack (owner, 2026-12-07: "Open a new one here", "Ignore if one is on top"):
     * nothing happens when the top of the shown stack already is one. It is numbered past every check-in kept in any
     * stack, so equal routes in two kept stacks never share saved state or a ViewModel. Both are decided when the
     * change runs, after every change queued before it (NAV-04).
     */
    fun openCheckIn() {
        change {
            editShown { stack ->
                if (stack.last() is CheckInRoute) {
                    stack
                } else {
                    val next = stacks.flatten().filterIsInstance<CheckInRoute>().maxOfOrNull { it.opening + 1 } ?: 0
                    stack + CheckInRoute(opening = next)
                }
            }
        }
    }

    /**
     * Shows the destination whose root is [root]: its kept stack, or a new stack of [root] alone. Going to the start
     * destination drops every other stack; going to another keeps the one it leaves. Nothing changes when [root] is
     * the shown destination's.
     */
    fun switchTo(root: NavKey) {
        change {
            stacks = when (root) {
                stacks.last().first() -> stacks

                StartRoute -> listOf(startStack())

                else -> {
                    val others = stacks.filter { it.first() != root && it.first() != StartRoute }
                    others + listOf(startStack(), stacks.firstOrNull { it.first() == root } ?: listOf(root))
                }
            }
        }
    }

    /**
     * Pops the shown stack. At the root of another destination it returns to the start destination and drops every
     * other stack (owner, 2026-12-05). At the start destination's root it does nothing.
     */
    override fun goBack() {
        change {
            val current = stacks.last()
            stacks = when {
                current.size > 1 -> stacks.dropLast(1) + listOf(current.dropLast(1))
                current.first() != StartRoute -> listOf(startStack())
                else -> stacks
            }
        }
    }

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(stacks)

    /**
     * Applied at once, not queued: the root calls it on the main dispatcher before the host first reads the stack, so
     * the host never shows the start route first and the restored entries get their saved state back (ADR 0004).
     * The saved stacks are put in this navigator's order whatever order they were saved in: with the start destination
     * shown, it is the only stack, and otherwise it is directly below the shown stack, added if it is missing, so Back
     * leads there and Back at its root reaches the platform.
     */
    override fun restore(snapshot: NavigationSnapshot) {
        val saved = snapshot.stacks
        val shownStack = saved.last()
        val start = saved.firstOrNull { it.first() == StartRoute } ?: listOf(StartRoute)
        stacks = if (shownStack.first() == StartRoute) {
            listOf(shownStack)
        } else {
            saved.dropLast(1).filter { it.first() != StartRoute } + listOf(start, shownStack)
        }
        publish()
    }

    private fun startStack(): List<NavKey> = stacks.firstOrNull { it.first() == StartRoute } ?: listOf(StartRoute)

    private fun editShown(edit: (List<NavKey>) -> List<NavKey>) {
        stacks = stacks.dropLast(1) + listOf(edit(stacks.last()))
    }

    /** Runs [edit] on the main dispatcher, then shows its result (NAV-04). */
    private fun change(edit: () -> Unit) {
        dispatchers.main.dispatch(
            EmptyCoroutineContext,
            Runnable {
                edit()
                publish()
            },
        )
    }

    private fun publish() {
        val list = stacks.flatten()
        shown.clear()
        shown.addAll(list)
        mirror.value = list
        destination.value = stacks.last().first()
        shownStack.value = stacks.last()
    }
}
