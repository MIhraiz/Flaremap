package com.raddware.flaremap

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier

/**
 * The overlay of a build without the debug tools (ADR 0010, decision 3): an empty box, which draws nothing and takes
 * no space or input.
 */
@Composable
@NonRestartableComposable
internal fun CrashOverlay(modifier: Modifier = Modifier) {
    Box(modifier)
}
