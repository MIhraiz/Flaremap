package com.raddware.flaremap.feature.settings.impl.trackers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.data.dataStrings
import com.raddware.flaremap.core.data.trackers.TrackerKey
import com.raddware.flaremap.core.designsystem.AppIconSource
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.IconAppSwitchRow
import com.raddware.flaremap.core.designsystem.LocalAppLanguage
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * Trackers (settings design, `trackers-content`, `-loading`, `-error`; 05-b5): the top bar titled with the person
 * ("Sam's trackers") with Back, then the phase through `ScreenStateLayout` (UI-06). Content is the line "Trackers that
 * are on appear in the check-in." and one switch row for each tracker, with its icon and name, in the order of the
 * definition file. Each switch saves at once and there is no Save button. A switch shows its position as chosen even
 * when its save failed, while the failure toast is open (S520). Its own failure is worded here (UI-16).
 * [TrackersState.notices] is sent as a toast by the entry, not drawn here.
 */
@Composable
internal fun TrackersScreen(state: TrackersState, onIntent: (TrackersIntent) -> Unit, modifier: Modifier = Modifier) {
    val retry = { onIntent(TrackersIntent.Retry) }
    val strings = currentSettingsStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(
            title = state.person?.let { strings.trackersOf(it.name) } ?: strings.trackers,
            back = AppTopBarBack(strings.back) { onIntent(TrackersIntent.Back) },
        )
        ScreenStateLayout(
            phase = state.phase,
            onRetry = retry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(
                error = specificErrorSlot<TrackersFailure> { failure ->
                    when (failure) {
                        TrackersFailure.DidNotLoad -> ErrorState(
                            message = strings.trackersDidNotLoad,
                            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
                        )
                    }
                },
            ),
        ) {
            TrackersContent(state, onIntent)
        }
    }
}

/** The line, then the rows a row gap apart. They keep clear of the side system bars and scroll above the bottom one. */
@Composable
private fun TrackersContent(state: TrackersState, onIntent: (TrackersIntent) -> Unit) {
    val strings = currentSettingsStrings()
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Column(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(sideBars).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap),
    ) {
        AppText(
            text = strings.trackersLine,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.x4, vertical = AppTheme.spacing.x2),
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.onSurfaceVariant,
        )
        val person = state.person
        for (key in state.trackers) {
            IconAppSwitchRow(
                icon = key.icon(),
                label = key.label(),
                checked = state.isShownOn(key),
                onCheckedChange = { on ->
                    if (person != null) onIntent(TrackersIntent.Switch(TrackerChange(person.id, key, on)))
                },
            )
        }
    }
}

/** The tracker's icon (`ic_stress`, `ic_exercise`, ...); a new tracker must be placed here. */
private fun TrackerKey.icon(): AppIconSource = when (this) {
    TrackerKey.Stress -> AppIcons.Stress
    TrackerKey.Exercise -> AppIcons.Exercise
    TrackerKey.Caffeine -> AppIcons.Caffeine
    TrackerKey.Alcohol -> AppIcons.Alcohol
    TrackerKey.Water -> AppIcons.Water
}

/** The tracker's name in the app's language (L10N-06). */
@Composable
@ReadOnlyComposable
private fun TrackerKey.label(): String = dataStrings(LocalAppLanguage.current).trackers.tracker(this)

@Preview
@Composable
private fun TrackersScreenPreview(
    @PreviewParameter(TrackersPreviewProvider::class) preview: ThemedPreviewParameter<TrackersState>,
) {
    AppPreview(preview.config) {
        TrackersScreen(state = preview.value, onIntent = {})
    }
}
