package com.raddware.flaremap

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDirection
import com.raddware.flaremap.core.designsystem.AppBanner
import com.raddware.flaremap.core.designsystem.AppBannerDefaults
import com.raddware.flaremap.core.designsystem.AppBannerDismiss
import com.raddware.flaremap.core.designsystem.AppBottomSheet
import com.raddware.flaremap.core.designsystem.AppCodeBlock
import com.raddware.flaremap.core.designsystem.AppDialog
import com.raddware.flaremap.core.designsystem.AppDivider
import com.raddware.flaremap.core.designsystem.AppText
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.designsystem.OnCardAppButton
import com.raddware.flaremap.core.designsystem.currentAppWindowSize
import com.raddware.flaremap.core.logging.ExceptionRecord
import flaremap.composeapp.generated.resources.Res
import flaremap.composeapp.generated.resources.crash_banner_details
import flaremap.composeapp.generated.resources.crash_banner_dismiss
import flaremap.composeapp.generated.resources.crash_banner_title
import flaremap.composeapp.generated.resources.crash_banner_title_count
import flaremap.composeapp.generated.resources.crash_record_close
import flaremap.composeapp.generated.resources.crash_record_repeated
import flaremap.composeapp.generated.resources.crash_record_title
import flaremap.composeapp.generated.resources.crash_record_title_several
import flaremap.composeapp.generated.resources.crash_record_trace
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform

internal const val CRASH_RECORD_DIVIDER_TAG = "CrashRecord.divider"

/**
 * The debug crash overlay at the window root (ADR 0010, decision 3; plan step 32): the banner's Store, read once from
 * the graph, drawn for the current window. A composition root (DI-02).
 */
@Composable
internal fun CrashOverlay(modifier: Modifier = Modifier) {
    val store = remember { KoinPlatform.getKoin().get<CrashBannerStore>() }
    val state by store.state.collectAsState()
    AppWindowSizeProvider(currentAppWindowSize()) {
        CrashOverlayContent(state, onIntent = store::dispatch, modifier = modifier)
    }
}

/**
 * The banner over the top of the window and the open record, from [state] alone. The banner sits 8dp under the top
 * inset, the window less the screen margin wide on a compact window and centred, 560dp at most, on wider ones; it
 * enters from the top edge while fading in and leaves by fading out (`HANDOFF.md` sections 2.4 and 6). The record is a
 * sheet on a compact window and a dialog on wider ones (`HANDOFF-21.md` section 3.5); as Material's modals they sit
 * above the banner (owner, 2026-12-04). It draws any report, with no guard against a crash of its own (owner,
 * 2026-12-05; ADR 0010). Times are in [timeZone], the device's.
 */
@Composable
internal fun CrashOverlayContent(
    state: CrashBannerState,
    onIntent: (CrashBannerIntent) -> Unit,
    modifier: Modifier = Modifier,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
) {
    val newest = state.records.firstOrNull()
    val motion = AppTheme.motion
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        AnimatedVisibility(
            visible = state.isShown && newest != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = AppTheme.spacing.x2, start = AppTheme.screenMargin, end = AppTheme.screenMargin)
                .widthIn(max = AppBannerDefaults.MaxWidth)
                .fillMaxWidth(),
            enter = slideInVertically(motion.spatial()) { height -> -height } + fadeIn(motion.effects()),
            exit = fadeOut(motion.effects()),
        ) {
            if (newest != null) {
                CrashBanner(state.records.size, newest, onIntent)
            }
        }
    }
    if (state.isRecordOpen && state.records.isNotEmpty()) {
        CrashRecord(state.records, onIntent, timeZone)
    }
}

/** The banner: "Something crashed" for one record, "N crashes" for more (owner, 2026-12-05); the newest's line. */
@Composable
private fun CrashBanner(recordCount: Int, newest: CrashFeedRecord, onIntent: (CrashBannerIntent) -> Unit) {
    val title = if (recordCount == 1) {
        stringResource(Res.string.crash_banner_title)
    } else {
        pluralStringResource(Res.plurals.crash_banner_title_count, recordCount, recordCount)
    }
    AppBanner(
        title = title,
        dismiss = AppBannerDismiss(stringResource(Res.string.crash_banner_dismiss)) {
            onIntent(CrashBannerIntent.Dismiss)
        },
        line = newest.report.exceptions.firstOrNull()?.let(::bannerLine),
        action = {
            OnCardAppButton(
                text = stringResource(Res.string.crash_banner_details),
                onClick = { onIntent(CrashBannerIntent.OpenRecord) },
            )
        },
    )
}

/** "IllegalStateException: sample failure": the type's simple name, then the masked message if there is one. */
private fun bannerLine(exception: ExceptionRecord): String =
    exception.message?.let { "${exception.simpleType()}: $it" } ?: exception.simpleType()

private fun ExceptionRecord.simpleType(): String = type.substringAfterLast('.')

/** The open record: titled by how many records there are, closed by Close, the scrim, Back or dragging down. */
@Composable
private fun CrashRecord(records: List<CrashFeedRecord>, onIntent: (CrashBannerIntent) -> Unit, timeZone: TimeZone) {
    val title = stringResource(
        if (records.size == 1) Res.string.crash_record_title else Res.string.crash_record_title_several,
    )
    val closeLabel = stringResource(Res.string.crash_record_close)
    val close = { onIntent(CrashBannerIntent.CloseRecord) }
    val content: @Composable ColumnScope.() -> Unit = { CrashRecordEntries(records, timeZone) }
    if (AppTheme.windowSize == AppWindowSize.Compact) {
        AppBottomSheet(title = title, closeLabel = closeLabel, onDismissRequest = close, content = content)
    } else {
        AppDialog(title = title, closeLabel = closeLabel, onDismissRequest = close, content = content)
    }
}

/**
 * The records newest first, as drawn: the newest with its trace, the older ones with time, type and message only
 * (owner, 2026-12-05), each pair divided by a line with 12dp on each side, as the frame draws it.
 */
@Composable
private fun CrashRecordEntries(records: List<CrashFeedRecord>, timeZone: TimeZone) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        records.forEachIndexed { index, record ->
            if (index > 0) {
                AppDivider(Modifier.padding(vertical = AppTheme.spacing.x3).testTag(CRASH_RECORD_DIVIDER_TAG))
            }
            CrashRecordEntry(record, showsTrace = index == 0, timeZone = timeZone)
        }
    }
}

/**
 * One record: its time, then the first exception's type and message, always left to right; "Repeated N times" when
 * it came more than once, in Copy's words (owner, 2026-12-05); and the trace, named "Stack trace", if [showsTrace].
 */
@Composable
private fun CrashRecordEntry(record: CrashFeedRecord, showsTrace: Boolean, timeZone: TimeZone) {
    val report = record.report
    val first = report.exceptions.firstOrNull()
    Column(Modifier.fillMaxWidth()) {
        CrashRecordLines(record, first, timeZone)
        if (showsTrace && first != null) {
            Spacer(Modifier.height(AppTheme.spacing.x2))
            AppCodeBlock(
                text = remember(report) { report.traceText() },
                label = stringResource(Res.string.crash_record_trace),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** A record's time, its first exception's type and message, and how often it came, one line each. */
@Composable
private fun ColumnScope.CrashRecordLines(record: CrashFeedRecord, first: ExceptionRecord?, timeZone: TimeZone) {
    val typography = AppTheme.typography
    val quiet = AppTheme.colors.onSurfaceVariant
    val report = record.report
    AppText(text = remember(report.time, timeZone) { crashTimeText(report.time, timeZone) }, color = quiet)
    if (first != null) {
        AppText(text = first.simpleType(), style = typography.titleMedium.copy(textDirection = TextDirection.Ltr))
        first.message?.let { message ->
            AppText(text = message, style = typography.bodyMedium.copy(textDirection = TextDirection.Ltr))
        }
    }
    if (record.count > 1) {
        AppText(
            text = pluralStringResource(Res.plurals.crash_record_repeated, record.count, record.count),
            color = quiet,
        )
    }
}
