package com.raddware.flaremap.feature.settings.impl.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.raddware.flaremap.core.designsystem.AppButton
import com.raddware.flaremap.core.designsystem.AppChip
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppIcons
import com.raddware.flaremap.core.designsystem.AppNote
import com.raddware.flaremap.core.designsystem.AppPreview
import com.raddware.flaremap.core.designsystem.AppRowMark
import com.raddware.flaremap.core.designsystem.AppSwitchRowContent
import com.raddware.flaremap.core.designsystem.AppSwitchRowOptions
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppTopBar
import com.raddware.flaremap.core.designsystem.AppTopBarBack
import com.raddware.flaremap.core.designsystem.AvatarAppSwitchRow
import com.raddware.flaremap.core.designsystem.IconAppSwitchRow
import com.raddware.flaremap.core.designsystem.PrimaryAppButton
import com.raddware.flaremap.core.designsystem.ThemedPreviewParameter
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.platform.LockAvailability
import com.raddware.flaremap.core.platform.MaskingCoverage
import com.raddware.flaremap.core.ui.ErrorState
import com.raddware.flaremap.core.ui.ErrorStateAction
import com.raddware.flaremap.core.ui.ScreenStateLayout
import com.raddware.flaremap.core.ui.ScreenStateSlots
import com.raddware.flaremap.core.ui.identityOf
import com.raddware.flaremap.core.ui.specificErrorSlot
import com.raddware.flaremap.feature.settings.impl.SettingsStrings
import com.raddware.flaremap.feature.settings.impl.currentSettingsStrings

/**
 * Privacy and lock (SPEC I1; settings design, `privacy-off`, `-on`, `-unavailable`; follow-ups F3): the top bar with
 * Back, then the phase through `ScreenStateLayout` (UI-06). Content is the "App lock" switch with its line "The
 * device's own unlock" (S764), or, where the device's lock cannot be used, a note in its place (S763); while the lock
 * is on, the "Lock after" chips; the masking switch, worded by what masking covers and left out where it covers
 * nothing (16-b6); and while the lock is on, "Hidden people", one switch per person, "Me" shown but never hidden
 * (S762). Each control saves at once. A control shows the user's choice while the toast of its failed save is open
 * (S520). Turning the lock off with someone hidden asks first (F3). Its own failure is worded by its error slot
 * (UI-16). [PrivacyState.notices] is sent as a toast by the entry, not drawn here.
 */
@Composable
internal fun PrivacyScreen(state: PrivacyState, onIntent: (PrivacyIntent) -> Unit, modifier: Modifier = Modifier) {
    val strings = currentSettingsStrings()
    Column(modifier = modifier.fillMaxSize()) {
        AppTopBar(
            title = strings.privacy.title,
            back = AppTopBarBack(strings.back) { onIntent(PrivacyIntent.Back) },
        )
        ScreenStateLayout(
            phase = state.phase,
            onRetry = { onIntent(PrivacyIntent.Retry) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            slots = ScreenStateSlots(error = privacyErrorSlot(strings) { onIntent(PrivacyIntent.Retry) }),
        ) {
            PrivacyContent(state, onIntent)
        }
    }
    state.lockOffQuestion?.let { LockOffDialog(it, strings, onIntent) }
}

/** The controls a row gap apart. They keep clear of the side system bars and scroll above the bottom one. */
@Composable
private fun PrivacyContent(state: PrivacyState, onIntent: (PrivacyIntent) -> Unit) {
    val strings = currentSettingsStrings().privacy
    val sideBars = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Column(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(sideBars).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap),
    ) {
        LockControl(state, strings, onIntent)
        if (state.lockOn) TimeoutChips(state.shownTimeout, strings, onIntent)
        maskLine(state.masking, strings)?.let { line ->
            IconAppSwitchRow(
                content = AppSwitchRowContent(strings.maskPreview, AppIcons.Mask, line),
                checked = state.shownMasked,
                onCheckedChange = { onIntent(PrivacyIntent.Change(PrivacyChange.Mask(it))) },
            )
        }
        if (state.lockOn) HiddenPeople(state, strings, onIntent)
    }
}

/**
 * The lock's switch where the device's lock can be used, else the note that says why not (S763). Turning it off
 * asks first when someone is hidden (F3), so it is not a change of its own.
 */
@Composable
private fun LockControl(state: PrivacyState, strings: SettingsStrings.Privacy, onIntent: (PrivacyIntent) -> Unit) {
    val note = Modifier.padding(horizontal = AppTheme.spacing.x4)
    when (state.lock) {
        LockAvailability.Available -> IconAppSwitchRow(
            content = AppSwitchRowContent(strings.appLock, AppIcons.Lock, strings.appLockLine),
            checked = state.shownLockOn,
            onCheckedChange = { on ->
                onIntent(if (on) PrivacyIntent.Change(PrivacyChange.Lock(on = true)) else PrivacyIntent.AskLockOff)
            },
        )

        LockAvailability.NoCredential -> AppNote(strings.lockNoCredential, note)

        LockAvailability.NotAvailable -> AppNote(strings.lockNotAvailable, note)
    }
}

/** "Lock after" and its four chips, one selected (16-b4). */
@Composable
private fun TimeoutChips(shown: LockTimeout, strings: SettingsStrings.Privacy, onIntent: (PrivacyIntent) -> Unit) {
    val spacing = AppTheme.spacing
    Column(modifier = Modifier.padding(horizontal = spacing.x4)) {
        GroupHeading(strings.lockAfter)
        FlowRow(
            modifier = Modifier.padding(top = spacing.x2),
            horizontalArrangement = Arrangement.spacedBy(spacing.x2),
        ) {
            for (timeout in LockTimeout.entries) {
                AppChip(
                    label = timeout.label(strings),
                    selected = timeout == shown,
                    onClick = { onIntent(PrivacyIntent.Change(PrivacyChange.Timeout(timeout))) },
                )
            }
        }
    }
}

/** "Hidden people", its line, and one switch per person; "Me" is shown with its switch off and disabled (S762). */
@Composable
private fun HiddenPeople(state: PrivacyState, strings: SettingsStrings.Privacy, onIntent: (PrivacyIntent) -> Unit) {
    val spacing = AppTheme.spacing
    Column(modifier = Modifier.padding(horizontal = spacing.x4)) {
        GroupHeading(strings.hiddenPeople)
        AppText(
            text = strings.hiddenPeopleLine,
            modifier = Modifier.padding(top = spacing.x1),
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.onSurfaceVariant,
        )
    }
    for (person in state.people) {
        val hidden = state.isShownHidden(person)
        AvatarAppSwitchRow(
            identity = identityOf(person.name, person.accent, person.shape),
            checked = hidden,
            onCheckedChange = { onIntent(PrivacyIntent.Change(PrivacyChange.Hide(person.id, person.name, it))) },
            options = AppSwitchRowOptions(
                enabled = !person.isMe,
                mark = if (hidden) AppRowMark(AppIcons.Hidden, strings.hidden) else null,
            ),
        )
    }
}

/**
 * Privacy's error slot (UI-16): its own failure is worded, "Couldn't load privacy settings" with "Try again" as
 * [retry]; a failure with no kind stays the default slot's.
 */
private fun privacyErrorSlot(
    strings: SettingsStrings,
    retry: () -> Unit,
): @Composable (ScreenError, () -> Unit) -> Unit = specificErrorSlot<PrivacyFailure> { failure ->
    when (failure) {
        PrivacyFailure.DidNotLoad -> ErrorState(
            message = strings.privacy.privacyDidNotLoad,
            action = ErrorStateAction(strings.tryAgain, onClick = retry, icon = AppIcons.Retry),
        )
    }
}

/** The masking switch's line for what masking covers here, or `null` where it covers nothing (16-b6). */
private fun maskLine(coverage: MaskingCoverage, strings: SettingsStrings.Privacy): String? = when (coverage) {
    MaskingCoverage.AppSwitcherAndScreenshots -> strings.maskLineScreenshots
    MaskingCoverage.AppSwitcher -> strings.maskLineSwitcher
    MaskingCoverage.NotAvailable -> null
}

/**
 * The question before the lock turns off with someone hidden (F3): who shows again, by name for one or two and as a
 * count for more (S765). "Keep lock on", Close, Back and a tap outside keep it; "Turn off lock" goes on to the
 * device's unlock (S528).
 */
@Composable
private fun LockOffDialog(question: LockOffQuestion, strings: SettingsStrings, onIntent: (PrivacyIntent) -> Unit) {
    val privacy = strings.privacy
    val keep = { onIntent(PrivacyIntent.KeepLockOn) }
    AppDialog(title = privacy.lockOffTitle, closeLabel = strings.close, onDismissRequest = keep) {
        val names = question.names
        AppText(
            when (names.size) {
                1 -> privacy.lockOffOne(names[0])
                2 -> privacy.lockOffTwo(names[0], names[1])
                else -> privacy.lockOffMany(names.size)
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.x4),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2, Alignment.End),
        ) {
            AppButton(text = privacy.keepLockOn, onClick = keep)
            PrimaryAppButton(text = privacy.turnOffLock, onClick = { onIntent(PrivacyIntent.ConfirmLockOff) })
        }
    }
}

/** A group's heading in `titleSmall` and `onSurfaceVariant`, a heading for screen readers (F1). */
@Composable
private fun GroupHeading(text: String) {
    AppText(
        text = text,
        modifier = Modifier.padding(top = AppTheme.spacing.x2).semantics { heading() },
        style = AppTheme.typography.titleSmall,
        color = AppTheme.colors.onSurfaceVariant,
    )
}

@Preview
@Composable
private fun PrivacyScreenPreview(
    @PreviewParameter(PrivacyPreviewProvider::class) preview: ThemedPreviewParameter<PrivacyState>,
) {
    AppPreview(preview.config) {
        PrivacyScreen(state = preview.value, onIntent = {})
    }
}
