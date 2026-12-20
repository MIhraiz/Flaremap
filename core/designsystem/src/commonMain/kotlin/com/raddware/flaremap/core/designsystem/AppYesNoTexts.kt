package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Immutable

/** What a yes/no input says: its [name] for screen readers, which read it as the group's name, and its two choices. */
@Immutable
public data class AppYesNoTexts(val name: String, val yes: String, val no: String)
