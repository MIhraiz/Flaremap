package com.raddware.flaremap.feature.checkin.impl

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.raddware.flaremap.core.designsystem.AppModalRole
import com.raddware.flaremap.core.designsystem.AppScaffold
import com.raddware.flaremap.feature.checkin.api.CheckInRoute

/**
 * Adds this feature's entries; the `:composeApp` host calls it (ADR 0004). Check-in is a form: a sheet at Compact, a
 * dialog of 560dp at most at Medium and a 400dp supporting pane at Expanded and larger (`AppModalRole.form()`; P1 S5).
 */
public fun EntryProviderScope<NavKey>.checkInEntries() {
    entry<CheckInRoute>(metadata = AppModalRole.form()) { CheckInPlaceholder() }
}

/**
 * Blank until the feature's screens land, where the form is drawn with `AppModalForm` as the entry's root and keeps its
 * state in saveable state, as the form role asks. Quick log reaches it already (S3), so until then it opens as an empty
 * sheet, dialog or pane with no title and no Close (`UNVERIFIED.md`).
 */
@Composable
private fun CheckInPlaceholder() {
    AppScaffold {}
}
