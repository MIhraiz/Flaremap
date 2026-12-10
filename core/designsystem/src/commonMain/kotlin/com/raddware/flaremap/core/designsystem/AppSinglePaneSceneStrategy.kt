package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.restoreFocusedChild
import androidx.compose.ui.focus.saveFocusedChild
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/** The supporting pane's width (`DESIGN_SYSTEM.md` section 10; check-in `REVIEW.md` b9). */
private val SupportingPaneWidth = 400.dp

/**
 * True inside the supporting pane, where [AppModalForm] names the pane for screen readers with its title (S105). The
 * pane cannot name itself: the title is the form's, and an entry's content takes no parameters (ADR 0009 allowlist).
 */
internal val LocalInSupportingPane = staticCompositionLocalOf { false }

/** The system bars the pane keeps clear of: those above, below and at its end. */
private val PaneBars = WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End

/**
 * Shows the top entry alone, at every window size, as the library's single-pane scene does, and with the same key, the
 * entry's content key. It is the project's own so that its class stays the same when the window crosses 840dp: a
 * scene of another class there would make `NavDisplay` slide the whole screen (ADR 0004, DS2 amendment).
 *
 * In an expanded or larger window an [AppModalRole.form] on top opens in a supporting pane beside the entry under it,
 * in the same scene, so the screen does not move; a form alone on the stack shows as a screen.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal class AppSinglePaneSceneStrategy<T : Any>(
    private val windowSize: AppWindowSize,
    private val directive: PaneScaffoldDirective,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val top = entries.lastOrNull() ?: return null
        val besidePane = windowSize.hasSupportingPane()
        val pane = top.takeIf { besidePane && it.isModalForm() && entries.size > 1 }
        val main = if (pane == null) top else entries[entries.lastIndex - 1]
        return SinglePaneScene(main, pane, besidePane, directive, previousEntries = entries.dropLast(1))
    }
}

/** Whether a form opens in a supporting pane at this size: expanded and larger (`DESIGN_SYSTEM.md` section 10). */
internal fun AppWindowSize.hasSupportingPane(): Boolean = this >= AppWindowSize.Expanded

/**
 * One screen, [main], with the form [pane] beside it when one is open. Its key is [main]'s content key alone, so
 * opening or closing the pane keeps the scene and only the pane moves. Below an expanded window ([besidePane] false)
 * it is the screen alone, laid out exactly as the library's single-pane scene.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private data class SinglePaneScene<T : Any>(
    val main: NavEntry<T>,
    val pane: NavEntry<T>?,
    val besidePane: Boolean,
    val directive: PaneScaffoldDirective,
    override val previousEntries: List<NavEntry<T>>,
) : Scene<T> {
    // The library's default content key is the route's text, so its text names the screen as the key itself does.
    override val key: String = main.contentKey.toString()

    override val entries: List<NavEntry<T>> = listOfNotNull(main, pane)

    override val content: @Composable () -> Unit = {
        if (besidePane) SupportingPaneLayout(pane, directive) { main.Content() } else main.Content()
    }
}

/**
 * The [main] screen with the supporting [pane] on the trailing side (`DESIGN_SYSTEM.md` section 10).
 *
 * Geometry (S94, S95): the pane is a 400dp `surfaceContainerLow` surface with `extraLarge` corners and no shadow,
 * `screenMargin` from the top, bottom and end edges inside the system bars, with `paneGap` before it, so the screen
 * keeps the width less 400dp, `paneGap` and `screenMargin`. It is not modal: no scrim, and the screen still works.
 * While the pane is open the screen does not take the end system-bar inset, as it is not at the window's end.
 *
 * Hinge (owner, 2026-12-10, "Split at the hinge"): when [directive] has a vertical hinge inside the scene, the screen
 * ends where the hinge starts and the pane fills the side after it, keeping `screenMargin` at the top, bottom and end;
 * the hinge is the gap. The scene learns its own place in the window when it is first placed, so a hinged window shows
 * the 400dp pane for one frame. Material's `SupportingPaneScaffold` is not used, as a UI-17 gap: its pane is clipped
 * at the pane and the screen beside it resizes with the pane, against the window-edge clip and S96 (ADR 0004).
 *
 * Motion (`DESIGN_SYSTEM.md` section 7, S96): the pane comes in from the end edge on the default spatial spring while
 * fading in, and leaves the same way reversed, clipped at the window edge; with reduced motion it only cross-fades.
 * The screen narrows at once when the pane opens and widens once the pane has left, because the pane keeps its place
 * until its exit ends. The screen itself never moves.
 *
 * Focus: an opening pane takes keyboard focus, and when it closes focus goes back to what had it in the screen, if
 * anything did. Escape pressed anywhere in the scene while the pane is open goes back, which closes the pane, unless a
 * focused control uses Escape itself.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun <T : Any> SupportingPaneLayout(
    pane: NavEntry<T>?,
    directive: PaneScaffoldDirective,
    modifier: Modifier = Modifier,
    main: @Composable () -> Unit,
) {
    val mainFocus = remember { FocusRequester() }
    val motion = AppTheme.motion
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val closeOnEscape = rememberBackOnEscape(enabled = pane != null)
    // The screen beside an open pane is not at the window's end, so it does not take the end system bar.
    val endBar = WindowInsets.systemBars.only(WindowInsetsSides.End)
    var sceneInWindow by remember { mutableStateOf<Rect?>(null) }
    val afterHinge = sceneInWindow?.let { sideAfterHinge(directive.excludedBounds, it, layoutDirection, density) }
    ReturnFocusWhenClosed(open = pane != null, mainFocus = mainFocus)
    Row(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { sceneInWindow = it.boundsInWindow() }
            .onKeyEvent(closeOnEscape)
            .clipToBounds(),
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(if (pane != null) Modifier.consumeWindowInsets(endBar) else Modifier)
                .focusRequester(mainFocus)
                .focusGroup(),
        ) { main() }
        AnimatedContent(
            targetState = pane,
            modifier = Modifier.fillMaxHeight(),
            transitionSpec = { paneTransform(motion, layoutDirection) },
            contentKey = { it?.contentKey },
            label = "supporting pane",
        ) { shown ->
            if (shown != null) SupportingPane(shown, mainFocus, afterHinge)
        }
    }
}

/** The pane's side of a hinged scene: [width] from the hinge's near edge to the scene's end; [hinge] is the fold. */
private class SideAfterHinge(val width: Dp, val hinge: Dp)

/**
 * The pane's side when one of [excluded] (the window's separating hinges, in window coordinates) is vertical and
 * crosses the [scene] from top to bottom strictly inside it; the end follows [layoutDirection]. Null otherwise.
 */
private fun sideAfterHinge(
    excluded: List<Rect>,
    scene: Rect,
    layoutDirection: LayoutDirection,
    density: Density,
): SideAfterHinge? {
    val hinge = excluded.firstOrNull {
        it.height > it.width && it.left > scene.left && it.right < scene.right && it.top <= scene.top &&
            it.bottom >= scene.bottom
    } ?: return null
    val width = if (layoutDirection == LayoutDirection.Ltr) scene.right - hinge.left else hinge.right - scene.left
    return with(density) { SideAfterHinge(width = width.toDp(), hinge = hinge.width.toDp()) }
}

/**
 * The pane's surface around [entry]. It gives the form the pane's full height, less 16dp above the title row, so the
 * form's footer sits at the pane's bottom. When it enters it remembers what had focus in the screen ([mainFocus]) and
 * takes focus; a pane that leaves has run its request already and does not take focus back.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun <T : Any> SupportingPane(entry: NavEntry<T>, mainFocus: FocusRequester, afterHinge: SideAfterHinge?) {
    val spacing = AppTheme.spacing
    val margin = AppTheme.screenMargin
    val focus = remember { FocusRequester() }
    // Beside a hinge the pane's side starts at the hinge, so the hinge is the gap and the surface fills the rest.
    val size = if (afterHinge == null) {
        Modifier
            .windowInsetsPadding(WindowInsets.systemBars.only(PaneBars))
            .padding(start = spacing.paneGap, top = margin, end = margin, bottom = margin)
            .width(SupportingPaneWidth)
    } else {
        Modifier
            .width(afterHinge.width)
            .windowInsetsPadding(WindowInsets.systemBars.only(PaneBars))
            .padding(start = afterHinge.hinge, top = margin, end = margin, bottom = margin)
    }
    Surface(
        modifier = size
            .fillMaxHeight(),
        shape = AppTheme.shapes.extraLarge,
        color = AppTheme.colors.surfaceContainerLow,
        contentColor = AppTheme.colors.onSurface,
    ) {
        Box(
            Modifier.fillMaxSize().padding(top = spacing.x4).focusRequester(focus).focusGroup(),
            propagateMinConstraints = true,
        ) {
            CompositionLocalProvider(LocalInSupportingPane provides true) {
                WithoutShellStartInset { entry.Content() }
            }
        }
    }
    // Once, when the pane enters; its focus targets are ready on the next frame (as in the list-detail scene).
    LaunchedEffect(focus) {
        withFrameNanos {}
        mainFocus.saveFocusedChild()
        focus.requestFocus()
    }
}

/**
 * With full motion the pane comes in from the end edge, sliding its own width and fading, and leaves the same way
 * reversed; the end follows [layoutDirection] (UI-05). With reduced motion it only cross-fades (A11Y-06). The slide is
 * by the pane's own width, not the container's, because the container is empty before the pane comes.
 */
private fun paneTransform(motion: AppMotion, layoutDirection: LayoutDirection): ContentTransform {
    val fadeIn = fadeIn(motion.effects(MotionSpeed.Default))
    val fadeOut = fadeOut(motion.effects(MotionSpeed.Default))
    if (motion.isReduced) {
        return ContentTransform(targetContentEnter = fadeIn, initialContentExit = fadeOut, sizeTransform = null)
    }
    // The sign that moves the pane towards the end edge.
    val end = if (layoutDirection == LayoutDirection.Ltr) 1 else -1
    return ContentTransform(
        targetContentEnter = slideInHorizontally(motion.spatial(MotionSpeed.Default)) { end * it } + fadeIn,
        initialContentExit = slideOutHorizontally(motion.spatial(MotionSpeed.Default)) { end * it } + fadeOut,
        sizeTransform = null,
    )
}

/** When the pane closes, after it was open here, gives focus back to what [mainFocus] saved, if anything. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ReturnFocusWhenClosed(open: Boolean, mainFocus: FocusRequester) {
    val wasOpen = remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            wasOpen.value = true
        } else if (wasOpen.value) {
            wasOpen.value = false
            withFrameNanos {}
            mainFocus.restoreFocusedChild()
        }
    }
}
