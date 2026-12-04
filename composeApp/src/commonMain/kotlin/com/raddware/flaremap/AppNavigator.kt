package com.raddware.flaremap

import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.api.DemoListRoute
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single
import kotlin.coroutines.EmptyCoroutineContext

/**
 * The one back stack, held in snapshot state for the host. Every change is handed to the main
 * dispatcher, whichever dispatcher the caller is on, and changes apply in call order (NAV-04).
 * No coroutine scope is needed: each change is a plain block given to the dispatcher (KT-05). The stack is mirrored
 * into [backStackFlow] in the same block, because snapshot state is not seen as a `Flow` without a composition
 * (ADR 0010, "Not verified").
 */
@Single
internal class AppNavigator(private val dispatchers: AppDispatchers) : Navigator {
    private val stack = mutableStateListOf<NavKey>(DemoListRoute)
    private val mirror = MutableStateFlow(stack.toList())

    /** The back stack as a `Flow`, for app code that observes it outside a composition, such as the open item. */
    val backStackFlow: StateFlow<List<NavKey>> = mirror.asStateFlow()

    override val backStack: List<NavKey> get() = stack

    override val canGoBack: Boolean get() = stack.size > 1

    override fun navigate(route: NavKey) {
        onMain {
            stack.add(route)
            mirror.value = stack.toList()
        }
    }

    /**
     * Pushes [route], or puts it in place of the top route when [replaces] accepts that one, in one change on the main
     * dispatcher, so nothing ever sees the stack between the two (L5). The top is judged when the change runs, after
     * every change queued before it (NAV-04).
     */
    fun navigateReplacing(route: NavKey, replaces: (NavKey) -> Boolean) {
        onMain {
            if (replaces(stack.last())) stack[stack.lastIndex] = route else stack.add(route)
            mirror.value = stack.toList()
        }
    }

    override fun goBack() {
        onMain {
            if (stack.size > 1) stack.removeAt(stack.lastIndex)
            mirror.value = stack.toList()
        }
    }

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(stack.toList())

    /**
     * Applied at once, not queued: the root calls it on the main dispatcher before the host first reads the stack, so
     * the host never shows the start route first and the restored entries get their saved state back (ADR 0004).
     */
    override fun restore(snapshot: NavigationSnapshot) {
        stack.clear()
        stack.addAll(snapshot.stack)
        mirror.value = stack.toList()
    }

    private fun onMain(change: () -> Unit) {
        dispatchers.main.dispatch(EmptyCoroutineContext, Runnable { change() })
    }
}
