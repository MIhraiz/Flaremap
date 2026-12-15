package com.raddware.flaremap

import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.navigation.Navigator

/**
 * For a host over a fake [Navigator] that applies each change at once: the guarded pop `AppNavigator.goBackFrom` gives
 * the app's host (NAV-06), judged now because the fake has no queue.
 */
internal fun Navigator.goBackFrom(route: NavKey, size: Int) {
    if (backStack.size == size && backStack.lastOrNull() == route) goBack()
}
