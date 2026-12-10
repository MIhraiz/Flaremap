package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** How far a toast slides in and out (hand-off section 2.5). */
private val SlideDistance = 16.dp

/**
 * Where toasts sit and how wide they grow (`DESIGN_SYSTEM.md` section 11; hand-off section 2.3; 17-b10 with proof slice
 * d21; 21-n8). It fills its parent, which is the window's content, and lets every touch outside the toasts reach what
 * is behind. It is drawn in the window, not in a popup or dialog, so a Material sheet or dialog, its own layer,
 * covers it with its scrim (d21) and it never takes their focus. It never pushes content.
 *
 * On a compact window a toast fills the width less 16dp on each side and sits 16dp above the system bar, or 8dp above
 * the shell's floating navigation pill when [clearance] is given: the space from the system bar to the top of the pill,
 * which the shell knows (12 + 64 on a phone). On a wider window it is centred in the content area beside the shell's
 * rail, which takes [startInset] at the start (17-b10, S129), at most [AppToastDefaults.MaxWidth] wide and 24dp from
 * the bottom. An open keyboard lifts it to 8dp above the keyboard. [content] is the toasts, from the
 * top: a plain toast above an action toast, 8dp apart, each in an [AppToastSlot].
 */
@Composable
public fun AppToastHost(
    modifier: Modifier = Modifier,
    clearance: Dp? = null,
    startInset: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = AppTheme.spacing
    val bottom = toastBottomOffset(
        windowSize = AppTheme.windowSize,
        clearance = clearance,
        navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
        spacing = spacing,
    )
    Box(
        modifier.fillMaxSize().padding(start = startInset ?: AppNavigationPillDefaults.None),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .padding(start = spacing.x4, end = spacing.x4, bottom = bottom)
                .widthIn(max = AppToastDefaults.MaxWidth)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.x2, Alignment.Bottom),
            content = content,
        )
    }
}

/**
 * The distance from the window's bottom edge to the toasts' bottom edge. Above the keyboard when it is open (taller
 * than the system bar), otherwise above the system bar by 8dp over the shell's [clearance], 16dp with none on a compact
 * window, and 24dp on a wider one (21-n8).
 */
internal fun toastBottomOffset(
    windowSize: AppWindowSize,
    clearance: Dp?,
    navigationBar: Dp,
    keyboard: Dp,
    spacing: AppSpacing,
): Dp {
    val base = when {
        windowSize != AppWindowSize.Compact -> spacing.x6
        clearance != null -> clearance + spacing.x2
        else -> spacing.x4
    }
    return if (keyboard > navigationBar) keyboard + spacing.x2 else navigationBar + base
}

/**
 * One place for one toast: shows [state], and slides and fades the old one out as a new one in (hand-off section 2.5).
 * [key] tells two states of the same toast from two toasts, so a change inside one toast does not animate. With reduced
 * motion the slide jumps and only the fade stays (A11Y-06). A null [state] shows nothing, and takes no room.
 */
@Composable
public fun <T : Any> AppToastSlot(
    state: T?,
    key: (T) -> Long,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val motion = AppTheme.motion
    val distance = with(LocalDensity.current) { SlideDistance.roundToPx() }
    val slideIn: FiniteAnimationSpec<IntOffset> = motion.spatial()
    val slideOut: FiniteAnimationSpec<IntOffset> = motion.spatial(MotionSpeed.Fast)
    AnimatedContent(
        targetState = state,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            (slideInVertically(slideIn) { distance } + fadeIn(motion.effects())) togetherWith
                (slideOutVertically(slideOut) { distance } + fadeOut(motion.effects(MotionSpeed.Fast)))
        },
        contentKey = { target -> target?.let(key) },
        label = "AppToastSlot",
    ) { target ->
        if (target != null) content(target)
    }
}
