package com.raddware.flaremap.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppIcon
import com.raddware.flaremap.core.designsystem.AppIconSource
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppProgressIndicator
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import flaremap.core.ui.generated.resources.Res
import flaremap.core.ui.generated.resources.screen_empty
import flaremap.core.ui.generated.resources.screen_error_offline
import flaremap.core.ui.generated.resources.screen_error_unexpected
import flaremap.core.ui.generated.resources.screen_loading
import flaremap.core.ui.generated.resources.screen_retry
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How long a screen stays [ScreenPhase.Loading] before the loading slot appears, so a fast load shows nothing. */
public val LoadingIndicatorDelay: Duration = 300.milliseconds

/** The test tag of the default error slot's icon. */
internal const val ERROR_ICON_TAG: String = "screenErrorIcon"

/**
 * The slots of [ScreenStateLayout] for the phases other than content. A screen overrides only the ones it needs
 * (MVI-03), for example `ScreenStateSlots(empty = { ... })`; the rest stay the defaults. [error] is given the error and
 * the screen's retry action. One value, so the layout's parameter list stays short.
 */
@Immutable
public class ScreenStateSlots(
    public val loading: @Composable () -> Unit = { DefaultLoading() },
    public val empty: @Composable () -> Unit = { DefaultEmpty() },
    public val error: @Composable (error: ScreenError, onRetry: () -> Unit) -> Unit = { shown, retry ->
        DefaultError(shown, retry)
    },
) {
    public companion object {
        /** Every slot the default. */
        public val Default: ScreenStateSlots = ScreenStateSlots()
    }
}

/**
 * Every screen's phase, rendered in one place (UI-06, MVI-03). A screen passes its [content] and [onRetry] and
 * overrides only the [slots] it needs. The loading slot, the default or an override, appears only once the phase has
 * been [ScreenPhase.Loading] for [LoadingIndicatorDelay]; entering the phase again starts the wait again.
 * [content] gets [ScreenPhase.Content.isRefreshing] and lays itself out from the top start; only the other slots are
 * centred.
 */
@Composable
public fun ScreenStateLayout(
    phase: ScreenPhase,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    slots: ScreenStateSlots = ScreenStateSlots.Default,
    content: @Composable (isRefreshing: Boolean) -> Unit,
) {
    Box(modifier = modifier) {
        when (phase) {
            ScreenPhase.Loading -> Centred { AfterLoadingDelay(slots.loading) }
            ScreenPhase.Empty -> Centred { slots.empty() }
            is ScreenPhase.Error -> Centred { slots.error(phase.error, onRetry) }
            is ScreenPhase.Content -> content(phase.isRefreshing)
        }
    }
}

/** The non-content slots sit in the middle of the space; content lays itself out from the top. */
@Composable
private fun Centred(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

/** Shows [content] once it has been in the composition for [LoadingIndicatorDelay]. */
@Composable
private fun AfterLoadingDelay(content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LoadingIndicatorDelay)
        shown = true
    }
    if (shown) content()
}

/** The progress indicator, described for screen readers. */
@Composable
internal fun DefaultLoading(modifier: Modifier = Modifier) {
    AppProgressIndicator(contentDescription = stringResource(Res.string.screen_loading), modifier = modifier)
}

/**
 * One calm line; no guilt copy (UI-14). The design's shape and action wait for the empty-state art and for the screen
 * that knows its action (`DESIGN_SYSTEM.md` section 11).
 */
@Composable
internal fun DefaultEmpty(modifier: Modifier = Modifier) {
    StateMessage(text = stringResource(Res.string.screen_empty), modifier = modifier)
}

/**
 * What went wrong, as an icon over words, with a way to try again. The icon only decorates, because the message says
 * the same (A11Y-03); the retry button stays text only until `AppButton` takes an icon.
 */
@Composable
internal fun DefaultError(error: ScreenError, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(AppTheme.spacing.x4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x4),
    ) {
        AppIcon(
            icon = error.icon(),
            contentDescription = null,
            modifier = Modifier.testTag(ERROR_ICON_TAG),
            tint = AppTheme.colors.onSurfaceVariant,
        )
        StateMessage(text = stringResource(error.message()))
        AppButton(text = stringResource(Res.string.screen_retry), onClick = onRetry)
    }
}

/** `ic_offline` for the offline state, `ic_warning` for any other error (`DESIGN_SYSTEM.md` section 8.6). */
internal fun ScreenError.icon(): AppIconSource = when (this) {
    ScreenError.Offline -> AppIcons.Offline
    ScreenError.Unexpected -> AppIcons.Warning
}

private fun ScreenError.message(): StringResource = when (this) {
    ScreenError.Offline -> Res.string.screen_error_offline
    ScreenError.Unexpected -> Res.string.screen_error_unexpected
}

@Composable
private fun StateMessage(text: String, modifier: Modifier = Modifier) {
    AppText(
        text = text,
        modifier = modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.x4),
        style = AppTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
    )
}
