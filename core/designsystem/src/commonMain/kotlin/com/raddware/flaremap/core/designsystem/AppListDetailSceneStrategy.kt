package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldDefaults
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.calculateThreePaneScaffoldValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/** The fewest horizontal partitions that put a list and its detail side by side (840dp and wider). */
private const val TWO_PANES = 2

/** Starts the key of every list-detail scene; the list's content key follows. */
private const val KEY_PREFIX = "list-detail:"

/**
 * Lays a [AppPaneRole.list] and its [AppPaneRole.detail] out side by side when [directive] allows two panes, and
 * animates the detail in and out of its pane (ADR 0004, "Detail pane motion"). Below two panes it gives no scene, so
 * each entry shows alone.
 *
 * The top entry must have a role. The list is the last list in the unbroken run of role entries at the top of the
 * stack, and the detail is the last detail after it, if any. Back closes the top entry.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal class AppListDetailSceneStrategy<T : Any>(private val directive: PaneScaffoldDirective) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        // Below two panes there is no run of role entries to lay out, so no scene.
        val run = if (directive.maxHorizontalPartitions >= TWO_PANES) {
            entries.takeLastWhile { it.metadata[PaneRoleKey] != null }
        } else {
            emptyList()
        }
        val listIndex = run.indexOfLast { it.metadata[PaneRoleKey] == PaneRole.List }
        if (listIndex < 0) return null
        val detail = run.drop(listIndex + 1).lastOrNull { it.metadata[PaneRoleKey] == PaneRole.Detail }
        return ListDetailScene(
            list = run[listIndex],
            detail = detail,
            directive = directive,
            previousEntries = entries.dropLast(1),
        )
    }
}

/**
 * A list with or without its detail. Its key comes from the list alone, so opening or closing the detail keeps the
 * same scene to `NavDisplay`: the list stays put and only the detail pane animates. Two lists are two scenes.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private data class ListDetailScene<T : Any>(
    val list: NavEntry<T>,
    val detail: NavEntry<T>?,
    val directive: PaneScaffoldDirective,
    override val previousEntries: List<NavEntry<T>>,
) : Scene<T> {
    override val key: String = KEY_PREFIX + list.contentKey.toString()

    override val entries: List<NavEntry<T>> = listOfNotNull(list, detail)

    override val content: @Composable () -> Unit = { ListDetailPanes(list, detail, directive) }
}

/**
 * Lays out the list and the detail pane. The scaffold value is computed as the library's list-detail scene computed
 * it, from the list and the open detail as destinations, so the panes keep the library's widths at every size and
 * the scaffold moves focus to the pane just opened.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun <T : Any> ListDetailPanes(list: NavEntry<T>, detail: NavEntry<T>?, directive: PaneScaffoldDirective) {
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
    ListDetailPaneScaffold(
        directive = directive,
        value = value,
        listPane = { AnimatedPane { list.Content() } },
        detailPane = { AnimatedPane { DetailPane(detail) } },
    )
}

/**
 * The detail, or nothing. A detail that leaves keeps composing, with its state and ViewModel, until its exit ends,
 * because each state below is drawn from the lambda's own parameter. A detail that enters takes keyboard focus
 * (owner, 2026-11-30): when it opens beside the list, over another detail, or comes back when the one over it closes.
 */
@Composable
private fun <T : Any> DetailPane(detail: NavEntry<T>?) {
    val motion = AppTheme.motion
    AnimatedContent(
        targetState = detail,
        modifier = Modifier.fillMaxSize().clipToBounds(),
        transitionSpec = { detailTransform(motion) },
        contentKey = { it?.contentKey },
        label = "detail pane",
    ) { shown ->
        if (shown == null) {
            Box(Modifier.fillMaxSize())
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
