package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SceneStrategy

/**
 * The pane an entry takes in the list-detail scene (`DESIGN_SYSTEM.md` section 10). An entry declares it as its
 * metadata: `entry<Route>(metadata = AppPaneRole.list()) { ... }`. The type is the library's metadata map, which
 * holds `Any` values, so this file is on the KT-03 allowlist (ADR 0004).
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
public object AppPaneRole {
    /** A list whose selection opens a [detail] beside it when the window is wide enough. */
    public fun list(): Map<String, Any> = ListDetailSceneStrategy.listPane()

    /** The detail of a [list]: beside the list in a wide window, on its own otherwise. */
    public fun detail(): Map<String, Any> = ListDetailSceneStrategy.detailPane()
}

/**
 * The scenes `NavDisplay` chooses from, in order: an entry marked as a dialog shows as one, a [AppPaneRole.list] and
 * its [AppPaneRole.detail] share the window when it is wide enough, and anything else shows alone.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
public fun <T : Any> rememberAppSceneStrategies(): List<SceneStrategy<T>> {
    val listDetail = rememberListDetailSceneStrategy<T>()
    return remember(listDetail) { listOf(DialogSceneStrategy(), listDetail) }
}
