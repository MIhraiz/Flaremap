package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/** Starts the key of a form's sheet scene. The sheet and the dialog need different keys: see [FormSheetScene]. */
private const val SHEET_KEY_PREFIX = "form-sheet:"

/** Starts the key of a form's dialog scene. */
private const val DIALOG_KEY_PREFIX = "form-dialog:"

/** Starts the key of a menu's sheet scene: not the form's, and not the menu's own, so each container has its key. */
private const val MENU_SHEET_KEY_PREFIX = "menu-sheet:"

/** Starts the key of a menu's scene ([MenuScene]). */
private const val MENU_KEY_PREFIX = "menu:"

/** The form dialog's widest (`DESIGN_SYSTEM.md` section 10). */
private val FormDialogMaxWidth = 560.dp

/** The space the form dialog keeps above and below it, so it is at most the window's height less 48dp. */
private val FormDialogVerticalMargin = 24.dp

/**
 * Opens an [AppModalRole.form] on top of the stack over the screen below it: as a bottom sheet in a compact window and
 * as a centred dialog up to 560dp wide in a medium one (`DESIGN_SYSTEM.md` section 10). In an expanded or larger
 * window it gives no scene, so the form goes to the supporting pane of the screen's own scene. An [AppModalRole.dialog]
 * is the same sheet in a compact window and the same dialog in every other (ADR 0004, amendment of 2026-12-19). An
 * [AppModalRole.menu]
 * opens as the same bottom sheet in a compact window and as a 320dp menu ([MenuScene]) in a medium or larger one
 * (ADR 0004, amendment of 2026-12-17). A form or a menu alone on the stack gives no scene, because an overlay needs a
 * screen under it; it then shows as a screen.
 */
internal class AppModalSceneStrategy<T : Any>(private val windowSize: AppWindowSize) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val top = entries.lastOrNull()
        val below = entries.dropLast(1)
        return when {
            top == null || below.isEmpty() -> null

            top.isModalForm() -> formScene(top, below, onBack)

            top.isModalDialog() && windowSize == AppWindowSize.Compact ->
                FormSheetScene(top, below, onBack, SHEET_KEY_PREFIX)

            top.isModalDialog() -> FormDialogScene(top, below, onBack)

            top.isModalMenu() && windowSize == AppWindowSize.Compact ->
                FormSheetScene(top, below, onBack, MENU_SHEET_KEY_PREFIX)

            top.isModalMenu() -> MenuScene(top, below, onBack)

            else -> null
        }
    }

    private fun formScene(form: NavEntry<T>, below: List<NavEntry<T>>, onBack: () -> Unit): Scene<T>? =
        when (windowSize) {
            AppWindowSize.Compact -> FormSheetScene(form, below, onBack, SHEET_KEY_PREFIX)
            AppWindowSize.Medium -> FormDialogScene(form, below, onBack)
            AppWindowSize.Expanded, AppWindowSize.Large -> null
        }
}

/**
 * A form, or a menu in a compact window, in the shared sheet container ([ModalSheetContainer]); [keyPrefix] tells
 * the two apart. The scrim and dragging down end in the back of this
 * form's own entry ([formBack]); Back and Escape end in the host's back of the top entry. A form whose interceptor is
 * enabled ([AppBackInterceptor]) is asked and the sheet stays where it is; any other form is popped, and the sheet
 * hides first. A dismissal that arrives after the form was popped pops nothing. When the form leaves the stack, by
 * its own Close for one, `NavDisplay` calls [onRemove] before it removes the scene, and the sheet hides there, so it
 * always slides away.
 *
 * `NavDisplay` keeps one overlay per key, and calls [content] and [onRemove] on the instance it kept, so the sheet's
 * state is held here. The key names the container: a form moving from the sheet to the dialog changes key, so the
 * sheet leaves (it hides first, while the dialog waits) and the dialog comes. Equality leaves out the state and
 * [onBack], as the library's own dialog scene does.
 */
@OptIn(ExperimentalMaterial3Api::class)
private class FormSheetScene<T : Any>(
    private val form: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    onBack: () -> Unit,
    keyPrefix: String,
) : OverlayScene<T> {
    private var sheetState: SheetState? = null

    /** Set when the form leaves the stack, so the sheet hides there even while the form intercepts a back. */
    private var leaving = false

    override val key: String = keyPrefix + form.contentKey.toString()

    override val entries: List<NavEntry<T>> = listOf(form)

    override val overlaidEntries: List<NavEntry<T>> = previousEntries

    override val content: @Composable () -> Unit = {
        val interception = LocalAppBackInterception.current?.interception
        // While this form intercepts and is not leaving, the sheet refuses to hide and the form is asked instead.
        val state = rememberModalSheetState { target ->
            val veto = target == SheetValue.Hidden && !leaving && interception?.intercepts(form.contentKey) == true
            if (veto) interception.back(form.contentKey)
            !veto
        }
        SideEffect { sheetState = state }
        ModalSheetContainer(onDismissRequest = { formBack(interception, form, onBack) }, sheetState = state) {
            // Inside the sheet's own layer, so Escape reaches it wherever focus is in the form.
            Box(Modifier.onKeyEvent(rememberBackOnEscape(enabled = true))) { WithoutShellStartInset { form.Content() } }
        }
    }

    override suspend fun onRemove() {
        leaving = true
        sheetState?.hide()
    }

    override fun equals(other: Any?): Boolean = other is FormSheetScene<*> &&
        other.key == key &&
        other.form == form &&
        other.previousEntries == previousEntries

    override fun hashCode(): Int = form.hashCode() * HASH_FACTOR + previousEntries.hashCode()
}

/**
 * A form in the shared dialog container ([ModalDialogContainer]): up to 560dp wide, centred, as tall as the form up to
 * the window's height less 48dp, with the form's body scrolling and its footer fixed. A tap outside ends in the back of
 * this form's own entry ([formBack]); Back and Escape end in the host's back of the top entry. Either asks a form whose
 * interceptor is enabled and pops any other. The dialog's scrim and motion are the platform's (`DESIGN_SYSTEM.md`
 * section 7).
 */
private class FormDialogScene<T : Any>(
    private val form: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    onBack: () -> Unit,
) : OverlayScene<T> {
    override val key: String = DIALOG_KEY_PREFIX + form.contentKey.toString()

    override val entries: List<NavEntry<T>> = listOf(form)

    override val overlaidEntries: List<NavEntry<T>> = previousEntries

    override val content: @Composable () -> Unit = {
        val interception = LocalAppBackInterception.current?.interception
        ModalDialogContainer(
            onDismissRequest = { formBack(interception, form, onBack) },
            modifier = Modifier
                .padding(vertical = FormDialogVerticalMargin)
                .widthIn(max = FormDialogMaxWidth)
                .fillMaxWidth(),
        ) {
            Box(
                Modifier
                    .onKeyEvent(rememberBackOnEscape(enabled = true))
                    .padding(top = AppTheme.spacing.x4),
            ) { WithoutShellStartInset { form.Content() } }
        }
    }

    override fun equals(other: Any?): Boolean =
        other is FormDialogScene<*> && other.form == form && other.previousEntries == previousEntries

    override fun hashCode(): Int = form.hashCode() * HASH_FACTOR + previousEntries.hashCode()
}

/**
 * A menu ([AppModalRole.menu]) in a medium or larger window: [ModalMenuContainer] over the screens below, which stay
 * composed and are not dimmed (no scrim). Material places a menu against its parent, so the scene fills the window,
 * draws nothing, and holds one invisible box for the menu to open under: the bounds of the control marked with the
 * entry's anchor ([appMenuAnchor]), read live, or, with none on screen, a zero-height box at the top-start of the
 * screen area, inside the safe-drawing insets and the shell's start inset and `screenMargin` in from the start
 * (S712). Every dismissal, Escape, Back and a press outside, is the back of this menu's own entry ([formBack]), so
 * one that arrives after the menu was popped pops nothing.
 *
 * When the menu leaves the stack, by a pick or any dismissal, [onRemove] closes it and waits until its content has
 * left the composition, which is when Material's exit has ended (S716); the entry keeps its state until then.
 */
private class MenuScene<T : Any>(
    private val menu: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    onBack: () -> Unit,
) : OverlayScene<T> {
    private var expanded by mutableStateOf(true)

    /** Whether the menu's content is composed, in its popup; false again once its exit has ended. */
    private var shown by mutableStateOf(false)

    override val key: String = MENU_KEY_PREFIX + menu.contentKey.toString()

    override val entries: List<NavEntry<T>> = listOf(menu)

    override val overlaidEntries: List<NavEntry<T>> = previousEntries

    override val content: @Composable () -> Unit = {
        val interception = LocalAppBackInterception.current?.interception
        MenuAnchorBox(LocalAppMenuAnchors.current, menu.menuAnchor(), menuFallback()) {
            ModalMenuContainer(expanded = expanded, onDismissRequest = { formBack(interception, menu, onBack) }) {
                DisposableEffect(Unit) {
                    shown = true
                    onDispose { shown = false }
                }
                // Inside the popup, so Escape reaches it wherever focus is in the menu (ADR 0004, amendment,
                // section 6).
                Box(Modifier.onKeyEvent(rememberBackOnEscape(enabled = true))) {
                    WithoutShellStartInset { menu.Content() }
                }
            }
        }
    }

    override suspend fun onRemove() {
        expanded = false
        // At once when the content never came, so a menu re-hosted before it opened never holds the next scene.
        snapshotFlow { shown }.first { !it }
    }

    override fun equals(other: Any?): Boolean =
        other is MenuScene<*> && other.menu == menu && other.previousEntries == previousEntries

    override fun hashCode(): Int = menu.hashCode() * HASH_FACTOR + previousEntries.hashCode()
}

/** Where a menu with no marked control on screen opens: from the window's top and start edges. */
private class MenuFallback(val top: Dp, val start: Dp)

/** The [MenuFallback] of this window: inside the safe-drawing insets, beside the rail, `screenMargin` in. */
@Composable
private fun menuFallback(): MenuFallback {
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val start = safe.calculateStartPadding(LocalLayoutDirection.current) + AppTheme.shellStartInset +
        AppTheme.screenMargin
    return MenuFallback(top = safe.calculateTopPadding(), start = start)
}

/**
 * Fills its parent and places [menu]'s parent box: at the bounds of the control marked [anchor] where [anchors] has
 * it, read each time it lays out, in the window's coordinates, which are already mirrored for right to left; or
 * zero-sized at [fallback], start-relative.
 */
@Composable
private fun MenuAnchorBox(
    anchors: AppMenuAnchors?,
    anchor: AppMenuAnchor?,
    fallback: MenuFallback,
    menu: @Composable () -> Unit,
) {
    Layout(content = { Box { menu() } }, modifier = Modifier.fillMaxSize()) { measurables, constraints ->
        val bounds = anchor?.let { anchors?.boundsOf(it) }
        val box = measurables.single().measure(
            if (bounds == null) {
                Constraints.fixed(0, 0)
            } else {
                Constraints.fixed(bounds.width.roundToInt(), bounds.height.roundToInt())
            },
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            if (bounds == null) {
                box.placeRelative(fallback.start.roundToPx(), fallback.top.roundToPx())
            } else {
                val origin = coordinates?.positionInWindow() ?: Offset.Zero
                box.place((bounds.left - origin.x).roundToInt(), (bounds.top - origin.y).roundToInt())
            }
        }
    }
}

/**
 * The back of the scene's own [form] (or menu), not of whatever is on top when it arrives: a form that left the stack
 * is never popped twice, and a screen under or beside it is never asked. With no host ([AppBackInterceptionHost]) it
 * is the scene's [onBack].
 */
private fun <T : Any> formBack(interception: AppBackInterception?, form: NavEntry<T>, onBack: () -> Unit) {
    if (interception == null) onBack() else interception.back(form.contentKey)
}

private const val HASH_FACTOR = 31
