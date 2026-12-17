package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp

/** The menu's width at both densities (`DESIGN_SYSTEM.md` section 11; S713). */
internal val MenuWidth = 320.dp

/** The controls a menu can open under (ADR 0004, amendment of 2026-12-17; S711). A new anchored menu adds one. */
public enum class AppMenuAnchor {
    /** Today's avatar, which opens the person switcher. */
    PersonAvatar,
}

/**
 * Marks this control as [anchor]: an [AppModalRole.menu] that names it opens under it, its top on the control's
 * bottom and its start on the control's start. The control's bounds in the window are reported each time it is placed
 * and dropped when it leaves; of two controls with one name, the last placed wins. Under no [AppWindowSizeProvider] it
 * does nothing.
 */
public fun Modifier.appMenuAnchor(anchor: AppMenuAnchor): Modifier = this then MenuAnchorElement(anchor)

/**
 * The window's marked controls and where they are (S711): a registry in snapshot state, so a menu that reads it moves
 * with its control after a resize, a scroll or a change of layout direction. Provided by [AppWindowSizeProvider].
 */
@Stable
internal class AppMenuAnchors {
    private val placed = mutableStateMapOf<AppMenuAnchor, PlacedAnchor>()

    /** Records that [owner], marked [anchor], is at [bounds] in the window. */
    fun place(anchor: AppMenuAnchor, owner: MenuAnchorOwner, bounds: Rect) {
        placed[anchor] = PlacedAnchor(owner, bounds)
    }

    /** Drops [anchor] if [owner] is the control that holds it, so a control leaving never drops a later one's place. */
    fun remove(anchor: AppMenuAnchor, owner: MenuAnchorOwner) {
        if (placed[anchor]?.owner === owner) placed.remove(anchor)
    }

    /** Where the control marked [anchor] is in the window; null when none is, or it is scrolled out of sight. */
    fun boundsOf(anchor: AppMenuAnchor): Rect? = placed[anchor]?.bounds?.takeUnless { it.isEmpty }
}

/** One marked control: who it is and where it is in the window. */
private class PlacedAnchor(val owner: MenuAnchorOwner, val bounds: Rect)

/** A control that marks itself as a menu's anchor, told apart from another with the same name by identity. */
internal interface MenuAnchorOwner

/** The window's [AppMenuAnchors]; null outside an [AppWindowSizeProvider]. */
internal val LocalAppMenuAnchors = staticCompositionLocalOf<AppMenuAnchors?> { null }

/** Whether the content is in a menu's container ([ModalMenuContainer]) rather than in a sheet or alone. */
internal val LocalInMenu = staticCompositionLocalOf { false }

private data class MenuAnchorElement(val anchor: AppMenuAnchor) : ModifierNodeElement<MenuAnchorNode>() {
    override fun create(): MenuAnchorNode = MenuAnchorNode(anchor)

    override fun update(node: MenuAnchorNode) {
        node.rename(anchor)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "appMenuAnchor"
        properties["anchor"] = anchor
    }
}

private class MenuAnchorNode(private var anchor: AppMenuAnchor) :
    Modifier.Node(),
    MenuAnchorOwner,
    CompositionLocalConsumerModifierNode,
    GlobalPositionAwareModifierNode {
    private var registry: AppMenuAnchors? = null

    /** Where the control was last placed, so a new name is recorded at once rather than on the next layout. */
    private var lastBounds: Rect? = null

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val anchors = currentValueOf(LocalAppMenuAnchors) ?: return
        val bounds = coordinates.boundsInWindow()
        registry = anchors
        lastBounds = bounds
        anchors.place(anchor, this, bounds)
    }

    fun rename(newAnchor: AppMenuAnchor) {
        if (newAnchor == anchor) return
        registry?.remove(anchor, this)
        anchor = newAnchor
        val bounds = lastBounds ?: return
        registry?.place(newAnchor, this, bounds)
    }

    override fun onDetach() {
        registry?.remove(anchor, this)
        registry = null
    }
}

/**
 * The content of an entry marked [AppModalRole.menu]: the feature writes its rows once and the container decides the
 * frame (ADR 0004, amendment of 2026-12-17). Make it the entry's root.
 *
 * In the 320dp menu it draws [content] only and names the menu [title] for screen readers (A11Y-03); there is no
 * Close button there, and Escape, Back and a press outside close it. In the sheet, and as a screen when the entry is
 * alone, it draws the title row, [title] as a heading and the Close button [close], as every sheet does, then
 * [content] 8dp under it, scrolling once the sheet is full. The rows set their own heights and sides.
 */
@Composable
public fun AppModalMenu(
    title: String,
    close: AppModalClose,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalInMenu.current) {
        Column(modifier.fillMaxWidth().semantics { paneTitle = title }, content = content)
    } else {
        val spacing = AppTheme.spacing
        Column(modifier.fillMaxWidth()) {
            ModalTitleRow(title, close.label, close.onClick, Modifier.padding(start = spacing.x4, end = spacing.x4))
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = spacing.x2, bottom = spacing.x4),
                content = content,
            )
        }
    }
}

/**
 * A menu on its own, for a screen that opens one from its State, such as a row's More menu: the same container as an
 * [AppModalRole.menu] entry's ([ModalMenuContainer]), placed against the layout it is called in, its start on that
 * layout's start and its top on its bottom where the window allows. A press outside, Escape and Back call
 * [onDismissRequest]; the caller then sets [expanded] to false, and the menu leaves with Material's exit.
 */
@Composable
@NonRestartableComposable
public fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalMenuContainer(expanded, onDismissRequest, modifier, content)
}

/**
 * What a menu entry and [AppMenu] share: Material 3's `DropdownMenu`, customised through its parameters (UI-17), 320dp
 * wide at both densities, `AppTheme.shapes.medium`, `surfaceContainerHighest` with `onSurface`, no tonal elevation
 * and Material's level 2 shadow; Material's popup, placement, scrolling, motion, 8dp above and below the rows, and
 * keys, untouched (`DESIGN_SYSTEM.md` section 11; ADR 0004, amendment of 2026-12-17). Inside an [AppToastLayer] it
 * is a surface of the layer: its content reads the layer one level deeper and its popup draws the window's toasts in
 * their place, so a press on a toast's button acts rather than only closing the menu (section 8 of the amendment).
 */
@Composable
internal fun ModalMenuContainer(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier.width(MenuWidth).then(modifier),
        shape = AppTheme.shapes.medium,
        containerColor = AppTheme.colors.surfaceContainerHighest,
        tonalElevation = 0.dp,
        shadowElevation = MenuDefaults.ShadowElevation,
    ) {
        CompositionLocalProvider(LocalInMenu provides true) {
            ToastLayerNested { content() }
        }
        ToastSurfaceCopy()
    }
}

/** An open menu with two people, the second selected, as the switcher's rows are drawn. */
@Preview
@Composable
private fun AppMenuPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accents = AppTheme.accents
        Box {
            AppMenu(expanded = true, onDismissRequest = {}) {
                AppModalMenu(strings.sampleSheetTitle, AppModalClose(strings.sampleClose, onClick = {})) {
                    AvatarAppListRow(AppIdentity(strings.sampleRowTitle, accents.blue, AppIdentityShape.Square), {})
                    AvatarAppListRow(
                        AppIdentity(strings.sampleRowTitleSecond, accents.rose, AppIdentityShape.Arch),
                        onClick = {},
                        selected = true,
                    )
                }
            }
        }
    }
}
