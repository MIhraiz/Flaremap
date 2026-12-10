package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/** Starts the key of a form's sheet scene. The sheet and the dialog need different keys: see [FormSheetScene]. */
private const val SHEET_KEY_PREFIX = "form-sheet:"

/** Starts the key of a form's dialog scene. */
private const val DIALOG_KEY_PREFIX = "form-dialog:"

/** The form dialog's widest (`DESIGN_SYSTEM.md` section 10). */
private val FormDialogMaxWidth = 560.dp

/** The space the form dialog keeps above and below it, so it is at most the window's height less 48dp. */
private val FormDialogVerticalMargin = 24.dp

/**
 * Opens an [AppModalRole.form] on top of the stack over the screen below it: as a bottom sheet in a compact window and
 * as a centred dialog up to 560dp wide in a medium one (`DESIGN_SYSTEM.md` section 10). In an expanded or larger
 * window it gives no scene, so the form goes to the supporting pane of the screen's own scene. A form alone on the
 * stack gives no scene either, because an overlay needs a screen under it; it then shows as a screen.
 */
internal class AppModalSceneStrategy<T : Any>(private val windowSize: AppWindowSize) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val form = entries.lastOrNull()?.takeIf { it.isModalForm() }
        val below = entries.dropLast(1)
        return when {
            form == null || below.isEmpty() -> null
            windowSize == AppWindowSize.Compact -> FormSheetScene(form, below, onBack)
            windowSize == AppWindowSize.Medium -> FormDialogScene(form, below, onBack)
            else -> null
        }
    }
}

/**
 * A form in the shared sheet container ([ModalSheetContainer]). The scrim, Back, Escape and dragging down hide the
 * sheet and then go back. When the form leaves the stack another way, its own Close for one, `NavDisplay` calls
 * [onRemove] before it removes the scene, and the sheet hides there, so it always slides away.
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
) : OverlayScene<T> {
    private var sheetState: SheetState? = null

    override val key: String = SHEET_KEY_PREFIX + form.contentKey.toString()

    override val entries: List<NavEntry<T>> = listOf(form)

    override val overlaidEntries: List<NavEntry<T>> = previousEntries

    override val content: @Composable () -> Unit = {
        val state = rememberModalSheetState()
        SideEffect { sheetState = state }
        ModalSheetContainer(onDismissRequest = onBack, sheetState = state) {
            // Inside the sheet's own layer, so Escape reaches it wherever focus is in the form.
            Box(Modifier.onKeyEvent(rememberBackOnEscape(enabled = true))) { WithoutShellStartInset { form.Content() } }
        }
    }

    override suspend fun onRemove() {
        sheetState?.hide()
    }

    override fun equals(other: Any?): Boolean =
        other is FormSheetScene<*> && other.form == form && other.previousEntries == previousEntries

    override fun hashCode(): Int = form.hashCode() * HASH_FACTOR + previousEntries.hashCode()
}

/**
 * A form in the shared dialog container ([ModalDialogContainer]): up to 560dp wide, centred, as tall as the form up to
 * the window's height less 48dp, with the form's body scrolling and its footer fixed. A tap outside, Back and Escape
 * go back. The dialog's scrim and motion are the platform's (`DESIGN_SYSTEM.md` section 7).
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
        ModalDialogContainer(
            onDismissRequest = onBack,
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

private const val HASH_FACTOR = 31
