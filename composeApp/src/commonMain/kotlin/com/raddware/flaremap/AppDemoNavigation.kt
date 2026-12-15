package com.raddware.flaremap

import com.raddware.flaremap.feature.demo.api.DemoNavigation
import com.raddware.flaremap.feature.demodetail.api.DemoDetailRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Where the demo's wishes lead; Koin binds it to [DemoNavigation] (NAV-02, ADR 0005). It reads the stack through
 * [AppNavigator], whose mirror is a `Flow` with no composition (ADR 0010, decision 1).
 */
@Single
internal class AppDemoNavigation(private val navigator: AppNavigator) : DemoNavigation {
    /** The top entry's id when it is a detail, otherwise `null`; this holds for `[list, d1, d2]` too. */
    override val openItemId: Flow<String?> =
        navigator.backStackFlow.map { stack -> (stack.lastOrNull() as? DemoDetailRoute)?.itemId }.distinctUntilChanged()

    /** Replaces an open detail instead of pushing a second one, so Back returns to the list (L5). */
    override fun openDetail(itemId: String) {
        navigator.navigateReplacing(DemoDetailRoute(itemId)) { it is DemoDetailRoute }
    }

    /** Closes the detail open above the list, and only that (NAV-06). */
    override fun back() {
        navigator.goBackFrom { it is DemoDetailRoute }
    }
}
