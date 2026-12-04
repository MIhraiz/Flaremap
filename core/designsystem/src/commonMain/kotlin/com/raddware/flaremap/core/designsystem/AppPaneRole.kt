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
    /**
     * A list whose selection opens a [detail] beside it when the window is wide enough. While no detail is open
     * beside it, the detail pane shows [detailPlaceholder] at the pane's full size; by default it is empty. The
     * placeholder must be stateless, with no ViewModel and no saveable state, because it sits outside the entry's
     * decorators.
     */
    public fun list(detailPlaceholder: @Composable () -> Unit = {}): Map<String, Any> = metadata {
        put(PaneRoleKey, PaneRole.List)
        put(DetailPlaceholderKey, detailPlaceholder)
    }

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

/** Where a list entry keeps what its detail pane shows while none is open; read by [AppListDetailSceneStrategy]. */
internal object DetailPlaceholderKey : NavMetadataKey<@Composable () -> Unit> {
    // The metadata map is keyed by this text, so it is fixed and names this project.
    override fun toString(): String = "com.raddware.flaremap.core.designsystem.DetailPlaceholderKey"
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
