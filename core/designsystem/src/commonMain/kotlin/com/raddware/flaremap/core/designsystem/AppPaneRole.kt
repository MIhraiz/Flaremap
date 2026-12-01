package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SceneStrategy

/**
 * The pane an entry takes in the list-detail scene (`DESIGN_SYSTEM.md` section 10). An entry declares it as its
 * metadata: `entry<Route>(metadata = AppPaneRole.list()) { ... }`. The type is the library's metadata map, which
 * holds `Any` values, so this file is on the KT-03 allowlist (ADR 0004).
 */
public object AppPaneRole {
    /** A list whose selection opens a [detail] beside it when the window is wide enough. */
    public fun list(): Map<String, Any> = metadata { put(PaneRoleKey, PaneRole.List) }

    /** The detail of a [list]: beside the list in a wide window, on its own otherwise. */
    public fun detail(): Map<String, Any> = metadata { put(PaneRoleKey, PaneRole.Detail) }
}

/** The pane an entry asks for, read by [AppListDetailSceneStrategy]. */
internal enum class PaneRole { List, Detail }

/** Where an entry's [PaneRole] is kept in its metadata. */
internal object PaneRoleKey : NavMetadataKey<PaneRole> {
    // The metadata map is keyed by this text, so it is fixed and names this project.
    override fun toString(): String = "com.raddware.flaremap.core.designsystem.PaneRoleKey"
}

/**
 * The scenes `NavDisplay` chooses from, in order: an entry marked as a dialog shows as one, a [AppPaneRole.list] and
 * its [AppPaneRole.detail] share the window when it allows two panes (840dp and wider; ADR 0004), and anything else
 * shows alone.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
public fun <T : Any> rememberAppSceneStrategies(): List<SceneStrategy<T>> {
    val directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
    return remember(directive) { listOf(DialogSceneStrategy(), AppListDetailSceneStrategy(directive)) }
}
