package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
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

    /** Whether an entry's [metadata] declares it a [detail], for the shell to tell what is shown beside a screen. */
    public fun isDetail(metadata: Map<String, Any>): Boolean = metadata[PaneRoleKey] == PaneRole.Detail
}

/**
 * How an entry opens over the current screen (`DESIGN_SYSTEM.md` section 10; check-in `REVIEW.md` b9): as a modal
 * bottom sheet in a compact window, a centred dialog up to 560dp wide in a medium one, and a 400dp supporting pane on
 * the trailing side, beside the screen, in an expanded or larger one. Declare it as the entry's metadata:
 * `entry<Route>(metadata = AppModalRole.form()) { AppModalForm(...) }`. Its type is the library's metadata map, as for
 * [AppPaneRole].
 */
public object AppModalRole {
    /**
     * A form drawn with [AppModalForm]. It must keep its state in saveable state: when the window changes size class
     * while it is open, the same entry moves to the new container. An entry alone on the stack shows as a screen.
     */
    public fun form(): Map<String, Any> = metadata { put(ModalRoleKey, ModalRole.Form) }

    /**
     * A form drawn with [AppModalForm] that is never a supporting pane: a bottom sheet in a compact window and the
     * 560dp dialog in any other, so the screen that opened it stays whole behind it (owner, 2026-12-19, S850; ADR
     * 0004, amendment of 2026-12-19). It keeps its state as a [form] does. Open it over a screen, never over another
     * form, so two sheets are never on top of each other.
     */
    public fun dialog(): Map<String, Any> = metadata { put(ModalRoleKey, ModalRole.Dialog) }

    /**
     * Whether an entry's [metadata] declares it a [form] or a [dialog], for the shell to tell what is shown over a
     * screen.
     */
    public fun isForm(metadata: Map<String, Any>): Boolean =
        metadata[ModalRoleKey].let { it == ModalRole.Form || it == ModalRole.Dialog }

    /**
     * A short list of choices drawn with [AppModalMenu]: a bottom sheet in a compact window, a 320dp menu in a medium
     * or larger one, under [anchor] where a control marked with it ([appMenuAnchor]) is on screen and at the
     * top-start otherwise (ADR 0004, amendment of 2026-12-17). Like a form, it keeps its state in saveable state, as
     * it moves between the sheet and the menu when the window changes size class, and shows as a screen when alone.
     */
    public fun menu(anchor: AppMenuAnchor? = null): Map<String, Any> = metadata {
        put(ModalRoleKey, ModalRole.Menu)
        if (anchor != null) put(MenuAnchorKey, anchor)
    }

    /** Whether an entry's [metadata] declares it a [menu], for the shell to tell what is shown over a screen. */
    public fun isMenu(metadata: Map<String, Any>): Boolean = metadata[ModalRoleKey] == ModalRole.Menu
}

/** The modal an entry asks for, read by the scene strategies. */
internal enum class ModalRole { Form, Dialog, Menu }

/** Where an entry's [ModalRole] is kept in its metadata. */
internal object ModalRoleKey : NavMetadataKey<ModalRole> {
    // The metadata map is keyed by this text, so it is fixed and names this project.
    override fun toString(): String = "com.raddware.flaremap.core.designsystem.ModalRoleKey"
}

/** Whether this entry is an [AppModalRole.form]. */
internal fun NavEntry<*>.isModalForm(): Boolean = metadata[ModalRoleKey] == ModalRole.Form

/** Whether this entry is an [AppModalRole.dialog]. */
internal fun NavEntry<*>.isModalDialog(): Boolean = metadata[ModalRoleKey] == ModalRole.Dialog

/** Whether this entry is an [AppModalRole.menu]. */
internal fun NavEntry<*>.isModalMenu(): Boolean = metadata[ModalRoleKey] == ModalRole.Menu

/** Where an [AppModalRole.menu]'s anchor is kept in its metadata. */
internal object MenuAnchorKey : NavMetadataKey<AppMenuAnchor> {
    // The metadata map is keyed by this text, so it is fixed and names this project.
    override fun toString(): String = "com.raddware.flaremap.core.designsystem.MenuAnchorKey"
}

/** The anchor this [AppModalRole.menu] entry opens under, or null for the top-start. */
internal fun NavEntry<*>.menuAnchor(): AppMenuAnchor? = metadata[MenuAnchorKey]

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
 * The scenes `NavDisplay` chooses from, in order: an entry marked as a dialog shows as one; an [AppModalRole.form]
 * opens as a sheet in a compact window and as a dialog in a medium one, and an [AppModalRole.dialog] as a dialog in
 * every window that is not compact; a [AppPaneRole.list] and its
 * [AppPaneRole.detail] share the window when it allows two panes (840dp and wider; ADR 0004); and anything else
 * shows alone, in the project's single-pane scene at every size, with an open form in a supporting pane beside it in
 * an expanded or larger window. The size class is `AppTheme.windowSize`, read once at the window root (UI-09); the
 * strategies are rebuilt when it changes, and an open form moves to its new container with its saveable state.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
public fun <T : Any> rememberAppSceneStrategies(): List<SceneStrategy<T>> {
    val directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
    // The size class the window root read once (UI-09), not worked out again here.
    val windowSize = AppTheme.windowSize
    return remember(directive, windowSize) { appSceneStrategies(directive, windowSize) }
}

/** The strategies [rememberAppSceneStrategies] gives, in its order, for a window with [directive] and [windowSize]. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun <T : Any> appSceneStrategies(
    directive: PaneScaffoldDirective,
    windowSize: AppWindowSize,
): List<SceneStrategy<T>> = listOf(
    DialogSceneStrategy(),
    AppModalSceneStrategy(windowSize),
    AppListDetailSceneStrategy(directive),
    AppSinglePaneSceneStrategy(windowSize, directive),
)
