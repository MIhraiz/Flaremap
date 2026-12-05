package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.MutatePriority
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

/** How long the pointer rests on a control before its tooltip shows (`DESIGN_SYSTEM.md` section 6.1). */
private const val HOVER_DELAY_MS = 500L

/**
 * Names the control in [content] with [text] in a tooltip (section 6.1; desktop density review c3): Material's plain
 * tooltip (UI-17), `inverseSurface` with `bodySmall` text, 24dp high with 8dp side padding and 4dp corners, 4dp from
 * the control, above it when there is room and below it otherwise. It shows after 500 ms of hover and at once on
 * keyboard focus, as Material does, and Material's touch long press shows it too.
 */
@Composable
internal fun AppTooltip(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val material = rememberTooltipState()
    val state = remember(material) { HoverDelayedTooltipState(material) }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { AppText(text = text, style = AppTheme.typography.bodySmall) } },
        state = state,
        modifier = modifier,
        content = content,
    )
}

/**
 * Material's tooltip state, with its hover showing after [HOVER_DELAY_MS]. Material shows on hover at once, with
 * [MutatePriority.UserInput], the priority only hover uses; leaving the control dismisses, which cancels a wait.
 */
private class HoverDelayedTooltipState(private val material: TooltipState) : TooltipState by material {
    private var hovers = 0

    override suspend fun show(mutatePriority: MutatePriority) {
        if (mutatePriority == MutatePriority.UserInput) {
            val hover = ++hovers
            delay(HOVER_DELAY_MS)
            if (hover != hovers) return
        }
        material.show(mutatePriority)
    }

    override fun dismiss() {
        hovers++
        material.dismiss()
    }
}
