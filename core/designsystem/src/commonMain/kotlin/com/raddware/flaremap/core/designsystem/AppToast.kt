package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.preview_banner_dismiss
import flaremap.core.designsystem.generated.resources.preview_banner_title
import flaremap.core.designsystem.generated.resources.preview_details
import org.jetbrains.compose.resources.stringResource

internal const val TOAST_CARD_TAG = "AppToast.card"
internal const val TOAST_ICON_TAG = "AppToast.icon"
internal const val TOAST_ACTION_TAG = "AppToast.action"

/** The border's width on every kind (17-b1; S20). */
private val BorderWidth = 2.dp

/** How far a swipe must go before the toast leaves, as a share of its width (toast hand-off, section 2.5). */
private const val SWIPE_SHARE = 0.4f

/** The sizes the toast gets from [AppToastDefaults]. */
public object AppToastDefaults {
    /** The widest a toast grows on a window wider than compact (`DESIGN_SYSTEM.md` section 11). */
    public val MaxWidth: Dp = 480.dp
}

/** The six kinds of toast (`DESIGN_SYSTEM.md` section 11). The kind decides the colours and the icon. */
public enum class AppToastKind { Confirmation, Info, Warning, Error, Offline, Undo }

/** Why a toast reports that its timer should stop (17-b4). The host starts the timer again when it ends. */
public enum class AppToastPause { Press, Hover, Focus }

/** A toast's text action: the label screen readers read for it, an optional [icon] before it, and what it does. */
@Immutable
public class AppToastAction(
    public val label: String,
    public val icon: AppIconSource? = null,
    public val onClick: () -> Unit,
)

/** A toast's close button: the label screen readers read for it, and what it does. */
@Immutable
public class AppToastClose(public val label: String, public val onClick: () -> Unit)

/**
 * What a toast says. [stays] is true for a toast that hides only when closed (Error and Undo), which decides its close
 * button and whether it can be swiped away. [undoIcon] is the icon of the action an Undo toast reverses, or null for
 * none; other kinds have their own icon. [spokenKind] is read before the message ("Problem") by screen readers, and
 * null when the message needs no prefix (17-b9, hand-off section 5).
 */
@Immutable
public class AppToastContent(
    public val kind: AppToastKind,
    public val message: String,
    public val action: AppToastAction? = null,
    public val stays: Boolean = false,
    public val undoIcon: AppIconSource? = null,
    public val spokenKind: String? = null,
)

/**
 * A toast (`DESIGN_SYSTEM.md` sections 6.1 and 11; toast design 17-b1 to 17-b12, proof slice 21-n7 and 21-n8):
 * Material's `OutlinedCard` (UI-17; S20) with `medium` corners and no shadow, a 2dp border in the kind's
 * colour (Confirmation `primary`, Warning `secondary`, Error `error`, the rest `outline`) and the kind's container. It
 * holds the kind's icon, the message in `bodyMedium`, an optional text action and, by the rule below, a close button.
 * Each part is Material's, customised through its parameters.
 *
 * The close button shows on every toast at Compact density (owner, 2026-12-07; an exception to UI-09), and at Default
 * density only on a toast with an action or one that [AppToastContent.stays] (17-b5; S20). A toast without an action
 * that hides by itself can be swiped away, past 40% of its width or by a fling (17-b2); one with an action or that
 * stays can be closed only with its close button or Escape while it has focus. The card is a polite live region and
 * takes no focus (17-b9); a tap on it stays on it.
 *
 * It reports through [onPause] when a pause begins or ends: pressed, hovered, or keyboard focus inside it (17-b4). That
 * a screen reader is reading it has no common signal and is not reported (`UNVERIFIED.md`). It is only the card: where
 * it sits, how wide it may grow and how it moves belong to [AppToastHost].
 */
@Composable
public fun AppToast(
    content: AppToastContent,
    close: AppToastClose,
    modifier: Modifier = Modifier,
    onPause: (AppToastPause, Boolean) -> Unit = { _, _ -> },
) {
    val look = content.kind.look()
    val swipeable = content.action == null && !content.stays
    val state = rememberSwipeToDismissBoxState(positionalThreshold = { distance -> distance * SWIPE_SHARE })
    val closeNow by rememberUpdatedState(close.onClick)
    SwipeToDismissBox(
        state = state,
        backgroundContent = {},
        modifier = modifier,
        gesturesEnabled = swipeable,
        onDismiss = { closeNow() },
    ) {
        ToastCard(content, close, look, onPause)
    }
}

/** The card with its pause reports, Escape and live region. */
@Composable
private fun ToastCard(
    content: AppToastContent,
    close: AppToastClose,
    look: ToastLook,
    onPause: (AppToastPause, Boolean) -> Unit,
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    ReportPause(AppToastPause.Hover, hovered, onPause)
    ReportPause(AppToastPause.Focus, focused, onPause)
    ReportPause(AppToastPause.Press, pressed, onPause)
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TOAST_CARD_TAG)
            .hoverable(hover)
            .onFocusChanged { focused = it.hasFocus }
            .onKeyEvent { event -> closeOnEscape(event.type, event.key, close.onClick) }
            .reportPress { pressed = it }
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = AppTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(containerColor = look.container, contentColor = look.content),
        elevation = CardDefaults.outlinedCardElevation(),
        border = BorderStroke(BorderWidth, look.border),
    ) {
        ToastRow(content, close, look)
    }
}

private fun closeOnEscape(type: KeyEventType, key: Key, onClose: () -> Unit): Boolean =
    if (type == KeyEventType.KeyUp && key == Key.Escape) {
        onClose()
        true
    } else {
        false
    }

/** Icon, message, action and close, with the padding of the density (hand-off section 2.1; DS 6.1). */
@Composable
private fun ToastRow(content: AppToastContent, close: AppToastClose, look: ToastLook) {
    val metrics = ToastMetrics.of(AppTheme.density)
    val spacing = AppTheme.spacing
    val showClose = AppTheme.density == AppDensity.Compact || content.action != null || content.stays
    val hasControl = showClose || content.action != null
    val icon = content.icon()
    Row(
        modifier = Modifier
            .heightIn(min = metrics.minHeight)
            .padding(
                start = metrics.start,
                end = if (hasControl) metrics.endWithControl else metrics.start,
                top = metrics.vertical,
                bottom = metrics.vertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            AppIcon(
                icon = icon,
                contentDescription = content.spokenKind,
                modifier = Modifier.testTag(TOAST_ICON_TAG),
                tint = look.border,
            )
            Spacer(Modifier.width(spacing.x3))
        }
        AppText(
            text = content.message,
            modifier = Modifier.weight(1f).padding(vertical = spacing.x2),
            style = AppTheme.typography.bodyMedium,
        )
        val action = content.action
        if (action != null) {
            val undo = content.kind == AppToastKind.Undo
            AppToastButton(
                action = action,
                color = look.action,
                size = ToastButtonSize(
                    height = if (undo) metrics.undoHeight else metrics.actionHeight,
                    // The owner's 40dp "Undo" is also the Compact minimum (A11Y-01, CR2).
                    target = if (undo) AppDensity.Compact.minimumTarget else AppTheme.density.minimumTarget,
                ),
            )
        }
        if (showClose) {
            AppIconButton(AppIcons.Close, contentDescription = close.label, onClick = close.onClick)
        }
    }
}

/** The icon of [AppToastContent.kind]: its own, or an Undo toast's chosen one, which may be none. */
private fun AppToastContent.icon(): AppIconSource? = when (kind) {
    AppToastKind.Confirmation -> AppIcons.Check
    AppToastKind.Info -> AppIcons.Info
    AppToastKind.Warning, AppToastKind.Error -> AppIcons.Warning
    AppToastKind.Offline -> AppIcons.Offline
    AppToastKind.Undo -> undoIcon
}

/** The colours of a kind (`DESIGN_SYSTEM.md` section 11; 21-n7). The icon takes the border's colour. */
private class ToastLook(val container: Color, val content: Color, val border: Color, val action: Color)

@Composable
@ReadOnlyComposable
private fun AppToastKind.look(): ToastLook = with(AppTheme.colors) {
    when (this@look) {
        AppToastKind.Confirmation -> ToastLook(primaryContainer, onPrimaryContainer, primary, onPrimaryContainer)

        AppToastKind.Warning -> ToastLook(secondaryContainer, onSecondaryContainer, secondary, onSecondaryContainer)

        AppToastKind.Error -> ToastLook(errorContainer, onErrorContainer, error, onErrorContainer)

        AppToastKind.Info, AppToastKind.Offline, AppToastKind.Undo ->
            ToastLook(surfaceContainerHighest, onSurface, outline, primary)
    }
}

/**
 * The sizes of the card by density (`DESIGN_SYSTEM.md` section 6.1). At Compact the controls are 36dp circles in 40dp
 * targets, so the vertical and end padding are 2dp less and the drawn gaps stay the same (the main session's call,
 * 2026-12-06).
 */
private class ToastMetrics(
    val minHeight: Dp,
    val start: Dp,
    val endWithControl: Dp,
    val vertical: Dp,
    val actionHeight: Dp,
    val undoHeight: Dp,
) {
    companion object {
        private val Default =
            ToastMetrics(56.dp, 16.dp, 4.dp, 4.dp, actionHeight = 48.dp, undoHeight = 40.dp)
        private val Compact =
            ToastMetrics(44.dp, 12.dp, 2.dp, 2.dp, actionHeight = 36.dp, undoHeight = 36.dp)

        fun of(density: AppDensity): ToastMetrics = if (density == AppDensity.Compact) Compact else Default
    }
}

/** Tells [report] when [active] turns true, and when it turns false or this leaves the screen. */
@Composable
private fun ReportPause(pause: AppToastPause, active: Boolean, report: (AppToastPause, Boolean) -> Unit) {
    val current by rememberUpdatedState(report)
    DisposableEffect(active) {
        if (active) current(pause, true)
        onDispose { if (active) current(pause, false) }
    }
}

/** Reports a pointer being down anywhere on the card, before its children see it and without consuming it. */
private fun Modifier.reportPress(onPress: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onPress(true)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
        } while (event.changes.any { it.pressed })
        onPress(false)
    }
}

/** Every kind, plain and with an action. */
internal class ToastPreviewProvider : ThemedPreviewParameterProvider<AppToastKind>() {
    override val parameters: Set<AppToastKind> = AppToastKind.entries.toSet()
}

@Preview
@Composable
private fun AppToastPreview(
    @PreviewParameter(ToastPreviewProvider::class) parameter: ThemedPreviewParameter<AppToastKind>,
) {
    AppPreview(parameter.config) {
        AppToast(
            content = AppToastContent(
                kind = parameter.value,
                message = stringResource(Res.string.preview_banner_title),
                action = AppToastAction(stringResource(Res.string.preview_details), onClick = {}),
            ),
            close = AppToastClose(stringResource(Res.string.preview_banner_dismiss), onClick = {}),
            modifier = Modifier.padding(AppTheme.spacing.x4),
        )
    }
}
