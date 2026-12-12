package com.raddware.flaremap

import androidx.compose.ui.test.ComposeUiTest
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.designsystem.AppWindowSize
import com.raddware.flaremap.core.designsystem.AppWindowSizeProvider
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.logging.AppLogger
import com.raddware.flaremap.core.logging.CrashReport
import com.raddware.flaremap.core.logging.ExceptionRecord
import com.raddware.flaremap.core.testing.RecordingLogger
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** The newest sample record's first frame, as its trace shows it. */
internal const val NEWEST_FRAME = "example.alpha.First.one(First.kt:12)"

/** The older sample record's frame, which its entry never shows. */
internal const val OLDER_FRAME = "example.beta.Second.two(Second.kt:8)"

/** The newest sample record's time in UTC, as the record shows it. */
internal const val NEWEST_TIME = "3 Dec 2026, 00:12:05"

/** Shows the overlay for [state] at [size], in UTC and [language], sending its intents to [onIntent]. */
internal fun ComposeUiTest.showOverlay(
    state: CrashBannerState,
    size: AppWindowSize = AppWindowSize.Compact,
    onIntent: (CrashBannerIntent) -> Unit = {},
    logger: AppLogger = RecordingLogger(),
    language: AppLanguage = AppLanguage.English,
) {
    setContent {
        AppTheme(darkTheme = false, language = language) {
            ProvideAppStrings(language) {
                AppWindowSizeProvider(size) {
                    CrashOverlayContent(state, onIntent = onIntent, logger = logger, timeZone = TimeZone.UTC)
                }
            }
        }
    }
}

/** An `IllegalStateException` record at [NEWEST_TIME]. */
internal fun sampleRecord(
    message: String? = "sample failure",
    frames: List<String> = listOf(NEWEST_FRAME),
    count: Int = 1,
): CrashFeedRecord =
    CrashFeedRecord(sampleReport(listOf(ExceptionRecord("java.lang.IllegalStateException", message, frames))), count)

/** An `IllegalArgumentException` record from before the sample record. */
internal fun olderSampleRecord(): CrashFeedRecord = CrashFeedRecord(
    sampleReport(
        listOf(ExceptionRecord("java.lang.IllegalArgumentException", "sample input", listOf(OLDER_FRAME))),
        time = "2026-12-03T00:09:41Z",
    ),
)

internal fun sampleReport(exceptions: List<ExceptionRecord>, time: String = "2026-12-03T00:12:05Z"): CrashReport =
    CrashReport(Instant.parse(time), appVersion = "1.0", platform = "Desktop", exceptions = exceptions)
