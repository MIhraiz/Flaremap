package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.raddware.flaremap.core.designsystem.AppCopyButton
import com.raddware.flaremap.core.designsystem.AppCopyButtonLabels
import com.raddware.flaremap.core.designsystem.AppCopyState
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.LogEvent
import com.raddware.flaremap.core.logging.LogTag
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_record_copied
import flaremap.composeapp.generated.resources.crash_record_copy
import flaremap.composeapp.generated.resources.crash_record_copy_failed
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/** How long "Copied" or "Couldn't copy" shows before the button reads "Copy" again (owner, 2026-12-05). */
internal val COPY_RESULT_SHOWN = 2.seconds

/** What a failed copy logs; no user data (SEC-01). */
internal enum class CrashCopyEvent : LogEvent {
    /** The clipboard refused the text with an `IllegalStateException`. */
    ClipboardRefused,

    /** The platform has no clipboard to write to, an `UnsupportedOperationException`. */
    ClipboardUnsupported,
}

/**
 * Puts [text] on this clipboard; true if it got there. It uses `ClipboardManager`, which is deprecated for
 * `Clipboard`, because common code cannot build a text `ClipEntry` (`expect class ClipEntry`, Compose Multiplatform
 * 1.12.2); move to `Clipboard.setClipEntry` when it can (owner, 2026-12-07; `UNVERIFIED.md`). Only the two common
 * types the call can throw are caught (KT-08): each is logged with its own event and is a failed copy. The call does
 * not suspend, so no `CancellationException` can come from it. A platform-only failure, such as Android's
 * `SecurityException`, is not caught and reaches the crash handler (ADR 0010; `UNVERIFIED.md`).
 */
internal fun ClipboardManager.putText(text: String, logger: AppLogger): Boolean {
    try {
        setText(AnnotatedString(text))
        return true
    } catch (refused: IllegalStateException) {
        logger.warn(LogTag.App, CrashCopyEvent.ClipboardRefused, cause = refused)
    } catch (unsupported: UnsupportedOperationException) {
        logger.warn(LogTag.App, CrashCopyEvent.ClipboardUnsupported, cause = unsupported)
    }
    return false
}

/**
 * The crash record's "Copy" (B3; plan step 33): puts [crashCopyText] of [records] on the clipboard, then reads "Copied"
 * or "Couldn't copy" for [COPY_RESULT_SHOWN], then "Copy" again. A new press while a result shows starts over.
 */
@Composable
internal fun CrashCopyButton(records: List<CrashFeedRecord>, logger: AppLogger, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(AppCopyState.Ready) }
    var showing by remember { mutableStateOf<Job?>(null) }
    val labels = AppCopyButtonLabels(
        copy = stringResource(Res.string.crash_record_copy),
        copied = stringResource(Res.string.crash_record_copied),
        failed = stringResource(Res.string.crash_record_copy_failed),
    )
    AppCopyButton(
        labels = labels,
        state = state,
        onClick = {
            showing?.cancel()
            showing = scope.launch {
                val copied = clipboard.putText(crashCopyText(records), logger)
                state = if (copied) AppCopyState.Copied else AppCopyState.Failed
                delay(COPY_RESULT_SHOWN)
                state = AppCopyState.Ready
            }
        },
        modifier = modifier,
    )
}
