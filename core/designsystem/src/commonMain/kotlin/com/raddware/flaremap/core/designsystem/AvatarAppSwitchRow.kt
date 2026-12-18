package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/** A mark before a row's switch: a small [icon] that only decorates, and its [label], which screen readers read. */
@Immutable
public class AppRowMark(public val icon: AppIconSource, public val label: String)

/** How an [AvatarAppSwitchRow] differs from the plain one: not [enabled], or with a [mark] before its switch. */
@Immutable
public class AppSwitchRowOptions(public val enabled: Boolean = true, public val mark: AppRowMark? = null)

/**
 * A switch row led by the [identity]'s avatar (follow-ups design, F3, Hidden people): the avatar, 40dp (28dp at
 * Compact density), the identity's name in `titleMedium`, then the optional mark (`ic_hidden` and "Hidden") and
 * Material's `Switch`. The whole row is one control with the switch role and its state, read as the name, then the
 * mark (A11Y-03). A row whose `options.enabled` is false keeps its position but cannot be changed: Material greys it,
 * ignores taps and screen readers announce it as disabled (owner, 2026-12-18, S762). Built on Material's toggleable
 * `ListItem` (UI-17), at least the switch row's height and growing with its text (UI-15).
 */
@Composable
public fun AvatarAppSwitchRow(
    identity: AppIdentity,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    options: AppSwitchRowOptions = AppSwitchRowOptions(),
) {
    val gap = rowSizes(hasLine = false).besideGap
    SwitchListRow(
        SwitchRowSpec(identity.name, line = null, checked, options.enabled, options.mark),
        onCheckedChange,
        modifier,
    ) {
        Box(Modifier.padding(end = gap)) { AppAvatar(identity) }
    }
}

/** Three people: one with the mark and on, one off, one that cannot be changed. */
@Preview
@Composable
private fun AvatarAppSwitchRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accents = AppTheme.accents
        val first = AppIdentity(strings.sampleRowTitle, accents.blue, AppIdentityShape.Square)
        val second = AppIdentity(strings.sampleRowTitleSecond, accents.rose, AppIdentityShape.Arch)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap)) {
            AvatarAppSwitchRow(
                first,
                checked = true,
                onCheckedChange = {},
                options = AppSwitchRowOptions(mark = AppRowMark(AppIcons.Hidden, strings.sampleRowLine)),
            )
            AvatarAppSwitchRow(second, checked = false, onCheckedChange = {})
            AvatarAppSwitchRow(second, checked = false, onCheckedChange = {}, options = AppSwitchRowOptions(false))
        }
    }
}
