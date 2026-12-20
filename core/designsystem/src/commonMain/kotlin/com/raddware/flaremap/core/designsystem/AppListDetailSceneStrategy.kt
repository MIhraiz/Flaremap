package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldDefaults
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.calculateThreePaneScaffoldValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/** The fewest horizontal partitions that put a list and its detail side by side (840dp and wider). */
private const val TWO_PANES = 2

/** Starts the key of every list-detail scene; the list's content key follows. */
private const val KEY_PREFIX = "list-detail:"

/** True only inside a list pane drawn beside the detail pane; read through [isListBesideDetail]. */
private val LocalListBesideDetail = staticCompositionLocalOf { false }

/**
 * Whether the content reading it is a [AppPaneRole.list] that the list-detail scene shows beside its detail pane,
 * whether that pane holds a detail or the placeholder. False on one pane, where a detail is pushed over the list, and
 * everywhere outside the scene. A list draws its selected item only while this is true (ADR 0010, decision 1); the
 * window size must not stand in for it, because the scene decides from partitions and the hinge.
 */
@Composable
@ReadOnlyComposable
public fun isListBesideDetail(): Boolean = LocalListBesideDetail.current

/**
 * Lays a [AppPaneRole.list] and its [AppPaneRole.detail] out side by side when [directive] allows two panes, and
 * animates the detail, or the list's placeholder, in and out of the detail pane, clipped at the window edge (ADR 0004,
 * "Detail pane motion" and its 2026-12-04 amendment). Below two panes it gives no scene, so each entry shows alone.
 *
 * The top entry must have a role, or be an [AppModalRole.form] over an entry with a role. The list is the last list in
 * the unbroken run of role entries at the top of the stack, and the detail is the last detail after it, if any. A form
 * on top opens in the scene's supporting pane; this strategy runs only once the modal strategy has passed it on, in an
 * expanded or larger window. Back closes the top entry.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal class AppListDetailSceneStrategy<T : Any>(private val directive: PaneScaffoldDirective) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val pane = entries.lastOrNull()?.takeIf { it.isModalForm() && entries.size > 1 }
        val screens = if (pane == null) entries else entries.dropLast(1)
        // Below two panes there is no run of role entries to lay out, so no scene.
        val run = if (directive.maxHorizontalPartitions >= TWO_PANES) {
            screens.takeLastWhile { it.metadata[PaneRoleKey] != null }
        } else {
            emptyList()
        }
        val listIndex = run.indexOfLast { it.metadata[PaneRoleKey] == PaneRole.List }
        if (listIndex < 0) return null
        val detail = run.drop(listIndex + 1).lastOrNull { it.metadata[PaneRoleKey] == PaneRole.Detail }
        return ListDetailScene(
            list = run[listIndex],
            detail = detail,
            pane = pane,
            directive = directive,
            previousEntries = entries.dropLast(1),
        )
    }
}

/**
 * A list with or without its detail. Its key comes from the list alone, so opening or closing the detail keeps the
 * same scene to `NavDisplay`: the list stays put and only the detail pane animates. Two lists are two scenes.
 *
 * With a form open in the supporting [pane], the screen keeps only its top entry, the detail or else the list, alone
 * in the room left beside the pane (S97); the key does not change, so `NavDisplay` runs no transition. The list leaves
 * and the entry moves to the start at once, without motion, while the pane slides in; closing the pane brings the
 * list back at once while the pane slides out.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private data class ListDetailScene<T : Any>(
    val list: NavEntry<T>,
    val detail: NavEntry<T>?,
    val pane: NavEntry<T>?,
    val directive: PaneScaffoldDirective,
    override val previousEntries: List<NavEntry<T>>,
) : Scene<T> {
    override val key: String = KEY_PREFIX + list.contentKey.toString()

    override val entries: List<NavEntry<T>> =
        if (pane == null) listOfNotNull(list, detail) else listOf(detail ?: list, pane)

    override val content: @Composable () -> Unit = {
        SupportingPaneLayout(pane, directive) {
            if (pane == null) ListDetailPanes(list, detail, directive) else LoneEntry(detail ?: list)
        }
    }
}

/**
 * Lays out the list and the detail pane. The scaffold value is computed as the library's list-detail scene computed
 * it, from the list and the open detail as destinations, so the scaffold decides which panes show; focus moves to an
 * entering detail through [FocusedOnEntry]. The sizes are the proof slice design's
 * (`docs/designs/proof-slice/REVIEW.md` a1 and a2, `HANDOFF-21.md` section 3.3): the list pane has
 * [AppSpacing.listPaneWidth] on the leading side, the detail takes the rest after [AppSpacing.paneGap], with no
 * divider.
 *
 * Margins (owner, 2026-12-03, "Follow the frames"; `REVIEW.md` d10, d39): a pane's own content keeps
 * [AppSpacing.paneInset] inside the pane edge (16 at Default, 12 at Compact density), so the scene puts
 * `screenMargin - paneInset` outside each pane and the content lands on the screen margin.
 *
 * Side insets: the scene pads for the system bars on both sides of the window and consumes them, so the panes' own
 * top bars pad only for the top (`UNVERIFIED.md`). It takes the shell's rail the same way, outside both panes, so the
 * list keeps its whole width beside the rail (S990).
 *
 * A detail sliding in or out is clipped at the window's edge, not at its pane's, so it runs through the margin as the
 * frames draw it (owner, 2026-12-03, "Window edge"; `REVIEW.md` d13). So the detail pane is not wrapped in the
 * library's `AnimatedPane`, which clips at the pane; in this scene the detail pane is always shown, so the pane's own
 * enter and exit animations would never run.
 *
 * Escape (L6): while a detail is open, Escape pressed with focus anywhere in the scene closes it through the back
 * event, as any back does. A focused control that uses Escape itself gets it first, because the scene sees only the
 * key events its content leaves unhandled.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun <T : Any> ListDetailPanes(
    list: NavEntry<T>,
    detail: NavEntry<T>?,
    directive: PaneScaffoldDirective,
    modifier: Modifier = Modifier,
) {
    val value = remember(directive, list.contentKey, detail?.contentKey) {
        calculateThreePaneScaffoldValue(
            maxHorizontalPartitions = directive.maxHorizontalPartitions,
            maxVerticalPartitions = directive.maxVerticalPartitions,
            adaptStrategies = ListDetailPaneScaffoldDefaults.adaptStrategies(),
            destinationHistory = listOfNotNull(
                ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.List, list.contentKey),
                detail?.let { ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.Detail, it.contentKey) },
            ),
        )
    }
    val spacing = AppTheme.spacing
    val besideDetail = value[ListDetailPaneScaffoldRole.Detail] == PaneAdaptedValue.Expanded
    val placeholder = list.metadata[DetailPlaceholderKey] ?: {}
    val closeOnEscape = rememberBackOnEscape(enabled = detail != null)
    ListDetailPaneScaffold(
        directive = directive.copy(horizontalPartitionSpacerSize = spacing.paneGap),
        value = value,
        modifier = modifier
            .onKeyEvent(closeOnEscape)
            .clipToBounds()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
            .padding(start = AppTheme.shellStartInset)
            .padding(horizontal = AppTheme.screenMargin - spacing.paneInset),
        listPane = {
            AnimatedPane(Modifier.preferredWidth(spacing.listPaneWidth)) {
                CompositionLocalProvider(LocalListBesideDetail provides besideDetail) {
                    PaneContent { list.Content() }
                }
            }
        },
        detailPane = { PaneContent { DetailPane(detail, placeholder) } },
    )
}

/**
 * What a pane of the scene holds. The scene has put the rail and the rest of the screen margin outside the pane, so the
 * content gets no start inset and [AppSpacing.paneInset] as its `AppTheme.screenMargin`: a screen reads the same token
 * in a pane as it does alone in the window (S998).
 */
@Composable
private fun PaneContent(content: @Composable () -> Unit) {
    val spacing = AppTheme.spacing
    val inPane = remember(spacing) {
        spacing.copy(screenMargin = ByWindowSize(spacing.paneInset, spacing.paneInset, spacing.paneInset))
    }
    WithoutShellStartInset { CompositionLocalProvider(LocalSpacing provides inPane, content = content) }
}

/**
 * The scene's top entry alone beside the supporting pane, with the margins the two panes have on the start side: the
 * start system-bar inset, the shell's rail (S990) and `screenMargin - paneInset`, so its content, kept
 * [AppSpacing.paneInset] inside, starts on the screen margin. The pane brings the gap after it, and the end inset is
 * not taken here (S97).
 */
@Composable
private fun <T : Any> LoneEntry(entry: NavEntry<T>) {
    Box(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Start))
            .padding(start = AppTheme.shellStartInset)
            .padding(start = AppTheme.screenMargin - AppTheme.spacing.paneInset),
    ) { PaneContent { entry.Content() } }
}

/**
 * A key handler that, while [enabled], turns an unhandled Escape press into a completed back event on the window's
 * navigation event dispatcher, so `NavDisplay` goes back as for the system back. It reports the key as handled only
 * then; with no dispatcher it does nothing.
 */
@Composable
internal fun rememberBackOnEscape(enabled: Boolean): (KeyEvent) -> Boolean {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val input = remember(dispatcher) { DirectNavigationEventInput() }
    DisposableEffect(dispatcher, input) {
        dispatcher?.addInput(input)
        onDispose { dispatcher?.removeInput(input) }
    }
    return remember(dispatcher, input, enabled) {
        { event ->
            val escape = event.type == KeyEventType.KeyDown && event.key == Key.Escape
            if (enabled && escape && dispatcher != null) {
                input.backCompleted()
                true
            } else {
                false
            }
        }
    }
}

/**
 * The detail, or the list's [placeholder] while none is open. The placeholder enters and leaves exactly as a detail
 * does (owner, 2026-12-03, "Slide like a detail"; `REVIEW.md` d12). A detail that leaves keeps composing, with its
 * state and ViewModel, until its exit ends, because each state below is drawn from the lambda's own parameter. A
 * detail that enters takes keyboard focus (owner, 2026-11-30): when it opens beside the list, over another detail, or
 * comes back when the one over it closes.
 */
@Composable
private fun <T : Any> DetailPane(detail: NavEntry<T>?, placeholder: @Composable () -> Unit) {
    val motion = AppTheme.motion
    AnimatedContent(
        targetState = detail,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = { detailTransform(motion) },
        contentKey = { it?.contentKey },
        label = "detail pane",
    ) { shown ->
        if (shown == null) {
            Box(Modifier.fillMaxSize()) { placeholder() }
        } else {
            FocusedOnEntry(shown)
        }
    }
}

/**
 * Shows [entry] full size, so the slide covers the pane's width, and moves focus to its first focusable content once,
 * when it enters composition; a leaving entry has already run its request and does not take focus back. With nothing
 * focusable inside, the request does nothing.
 */
@Composable
private fun <T : Any> FocusedOnEntry(entry: NavEntry<T>) {
    val focus = remember { FocusRequester() }
    Box(Modifier.fillMaxSize().focusRequester(focus).focusGroup()) { entry.Content() }
    // Once per entry entering composition, not on every recomposition, so a leaving entry does not take focus back.
    // While the entering content is being applied its focus targets are not ready (a request from a
    // DisposableEffect finds nothing), so the request waits for the next frame.
    LaunchedEffect(focus) {
        withFrameNanos {}
        focus.requestFocus()
    }
}

/**
 * With full motion the detail comes in from the end edge, sliding and fading, and leaves the same way reversed; the
 * container's layout direction decides which side the end is (UI-05). With reduced motion it only cross-fades
 * (A11Y-06).
 */
private fun <S> AnimatedContentTransitionScope<S>.detailTransform(motion: AppMotion): ContentTransform {
    val fadeIn = fadeIn(motion.effects(MotionSpeed.Default))
    val fadeOut = fadeOut(motion.effects(MotionSpeed.Default))
    if (motion.isReduced) {
        return ContentTransform(targetContentEnter = fadeIn, initialContentExit = fadeOut, sizeTransform = null)
    }
    return ContentTransform(
        targetContentEnter = slideIntoContainer(SlideDirection.Start, motion.spatial(MotionSpeed.Default)) + fadeIn,
        initialContentExit = slideOutOfContainer(SlideDirection.End, motion.spatial(MotionSpeed.Default)) + fadeOut,
        sizeTransform = null,
    )
}
