package com.raddware.flaremap

import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.navigation.NavigationSnapshot
import com.raddware.flaremap.core.navigation.Navigator
import com.raddware.flaremap.feature.demo.api.DemoRoute
import kotlinx.coroutines.Runnable
import org.koin.core.annotation.Single
import kotlin.coroutines.EmptyCoroutineContext

/**
 * The one back stack, held in snapshot state for the host. Every change is handed to the main
 * dispatcher, whichever dispatcher the caller is on, and changes apply in call order (NAV-04).
 * No coroutine scope is needed: each change is a plain block given to the dispatcher (KT-05).
 */
@Single
internal class AppNavigator(private val dispatchers: AppDispatchers) : Navigator {
    private val stack = mutableStateListOf<NavKey>(DemoRoute)

    override val backStack: List<NavKey> get() = stack

    override val canGoBack: Boolean get() = stack.size > 1

    override fun navigate(route: NavKey) {
        onMain { stack.add(route) }
    }

    override fun goBack() {
        onMain { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    }

    override fun snapshot(): NavigationSnapshot = NavigationSnapshot(stack.toList())

    /**
     * Applied at once, not queued: the root calls it on the main dispatcher before the host first reads the stack, so
     * the host never shows the start route first and the restored entries get their saved state back (ADR 0004).
     */
    override fun restore(snapshot: NavigationSnapshot) {
        stack.clear()
        stack.addAll(snapshot.stack)
    }

    private fun onMain(change: () -> Unit) {
        dispatchers.main.dispatch(EmptyCoroutineContext, Runnable { change() })
    }
}
