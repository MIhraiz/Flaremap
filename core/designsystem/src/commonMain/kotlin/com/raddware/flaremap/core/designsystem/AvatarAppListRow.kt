package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter

/**
 * [AppListRow] led by the [identity]'s avatar (`DESIGN_SYSTEM.md` section 11; design 07, the people list): the
 * person's or illness's shape in its accent container with the first letter of the name, 40dp (28dp at Compact
 * density), then the identity's name as the title, the optional [line] and `ic_forward`. Everything else is
 * [LetterAppListRow]'s: one button read as the name, then the line; the avatar only decorates, so screen readers skip
 * it; [selected] is the `primaryContainer` pill, read as "selected", and the avatar keeps its accent on it. Built on
 * Material's `ListItem` (UI-17). The title is the identity's name, so the row needs no sixth parameter (detekt's
 * `LongParameterList`, BUILD-04).
 */
@Composable
public fun AvatarAppListRow(
    identity: AppIdentity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    line: String? = null,
    selected: Boolean = false,
) {
    ListRow(ListRowText(identity.name, line), selected, onClick, modifier) {
        AppAvatar(identity)
    }
}

/** Two people, each in their accent and shape, one with a line and one selected. */
@Preview
@Composable
private fun AvatarAppListRowPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val strings = currentDesignSystemStrings()
        val accents = AppTheme.accents
        val first = AppIdentity(strings.sampleRowTitle, accents.blue, AppIdentityShape.Square)
        val second = AppIdentity(strings.sampleRowTitleSecond, accents.rose, AppIdentityShape.Arch)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.rowGap)) {
            AvatarAppListRow(first, onClick = {}, line = strings.sampleRowLine)
            AvatarAppListRow(second, onClick = {})
            AvatarAppListRow(second, onClick = {}, selected = true)
        }
    }
}
