package com.raddware.flaremap.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * A saved back stack, bottom first (Memento, ADR 0004). It is never empty, because a back stack always has its root;
 * a decoded one that is empty fails here. Each route is encoded polymorphically, so a format can only encode or decode
 * it with a serializers module in which every route is registered.
 */
@Serializable
public data class NavigationSnapshot(val stack: List<NavKey>) {
    init {
        require(stack.isNotEmpty()) { "A saved back stack has at least its root" }
    }
}
