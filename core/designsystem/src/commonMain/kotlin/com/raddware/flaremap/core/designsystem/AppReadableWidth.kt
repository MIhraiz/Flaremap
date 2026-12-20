package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The widest a card or a form gets (`DESIGN_SYSTEM.md` section 10; owner, 2026-12-03, n3, and 2026-12-19). */
private val ReadableMaxWidth = 720.dp

/**
 * Fills the width up to 720dp and sits at the start of it, at every window width, so lines and fields stay readable and
 * a wide pane leaves the space at its end. [AppCard] has it; a form in a wide pane uses it for its fields and its save.
 */
public fun Modifier.appReadableWidth(): Modifier = this
    .fillMaxWidth()
    .wrapContentWidth(Alignment.Start)
    .widthIn(max = ReadableMaxWidth)
    .fillMaxWidth()
