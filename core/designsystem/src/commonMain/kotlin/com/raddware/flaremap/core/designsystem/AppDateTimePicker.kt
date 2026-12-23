package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** Test tags on the shown value and on Material's calendar and clock. */
internal const val DATE_TIME_VALUE_TAG = "AppDateTimePicker.value"
internal const val DATE_PICKER_TAG = "AppDateTimePicker.date"
internal const val TIME_PICKER_TAG = "AppDateTimePicker.time"

/**
 * The width whose seven columns hold a 48dp target each, Material's own for a date picker, and the drawn one, whose
 * columns hold 40dp, the target at Compact density (A11Y-01; S1231).
 */
private val PickerWidth = 360.dp
private val CompactPickerWidth = 328.dp

/** The day's circle as drawn, and its target where the window is narrower than [PickerWidth]. */
private val DayCellSize = 40.dp

/**
 * The most a line of the clock's hour and minute may take in Material's fixed 96 x 80dp boxes. Beyond it two digits
 * would wrap and be cut; the header shows the time at the full size (A11Y-05; S1239).
 */
private val ClockLineRoom = 78.dp

private const val DATE_TAB = 0

/**
 * A day and a time chosen in one dialog with "Date" and "Time" tabs (`DESIGN_SYSTEM.md` section 11; owner,
 * 2026-11-30): Material's `DatePicker` and `TimePicker` with their own headers and input modes off, in the container
 * of [AppDialog] (UI-17). The title, the chosen day and time in `headlineSmall` as a polite live region, and the tabs
 * stay at the top and the buttons at the bottom; the calendar or the clock scrolls between them in a low window.
 *
 * The caller holds [value] and answers each event of [onEvent] with a new one; the picker keeps only which tab and
 * month show. The calendar follows a day the caller sets, and the clock a time. It opens on the date. The time is
 * shown as [timeOfDay] does, by the clock the device uses. The dialog is 360dp wide, and 328dp at Compact density,
 * with 40dp day circles and a 256dp dial.
 *
 * Material limits its months by whole years, so a month button is disabled only at the first January and the last
 * December of [AppDateTimePickerOptions.selectableDays]: a month in those years with no selectable day can be
 * reached, with every day disabled (`docs/UNVERIFIED.md`). The calendar's weekday letters are in the app's language
 * and its digits Western; the clock's digits, AM and PM and Material's own spoken words are in the device's language
 * (ADR 0012). Material rings today by the system's clock and time zone, apart from the caller's range.
 */
@Composable
public fun AppDateTimePicker(
    value: AppDateTime,
    options: AppDateTimePickerOptions,
    onEvent: (AppDateTimeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val is24Hour = deviceUses24HourClock()
    val calendar = rememberCalendarState(value.epochDay, options.selectableDays) {
        onEvent(AppDateTimeEvent.DayChosen(it))
    }
    val clock = rememberClockState(value.minuteOfDay, is24Hour) { onEvent(AppDateTimeEvent.TimeChosen(it)) }
    var tab by rememberSaveable { mutableIntStateOf(DATE_TAB) }
    val strings = currentDesignSystemStrings().dateTime
    val spacing = AppTheme.spacing
    val width = if (AppTheme.density == AppDensity.Compact) CompactPickerWidth else PickerWidth
    ModalDialogContainer(
        onDismissRequest = { onEvent(AppDateTimeEvent.Dismissed) },
        modifier = modifier.width(width),
    ) {
        Column(Modifier.padding(vertical = spacing.x4)) {
            Column(Modifier.padding(horizontal = spacing.x4)) {
                AppText(
                    text = options.title,
                    style = AppTheme.typography.labelLarge,
                    color = AppTheme.colors.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() },
                )
                AppText(
                    text = shownValue(value, options.selectableDays, is24Hour),
                    style = AppTheme.typography.headlineSmall,
                    modifier = Modifier
                        .padding(top = spacing.x1)
                        .testTag(DATE_TIME_VALUE_TAG)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
                AppSegmentedTabs(
                    labels = listOf(strings.dateTab, strings.timeTab),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.fillMaxWidth().padding(top = spacing.x3),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = spacing.x2),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (tab == DATE_TAB) Calendar(calendar) else Clock(clock)
            }
            Actions(options, onEvent, Modifier.padding(horizontal = spacing.x4).padding(top = spacing.x2))
        }
    }
}

/** The day and the time as the header reads them, with the year only when the days to choose from cross one. */
@Composable
private fun shownValue(value: AppDateTime, days: LongRange, is24Hour: Boolean): String {
    val language = LocalAppLanguage.current
    val date = civilDate(value.epochDay)
    val oneYear = civilDate(days.first).year == date.year && civilDate(days.last).year == date.year
    val time = timeOfDay(value.minuteOfDay, is24Hour, language)
    return designSystemStrings(language).dateTime
        .dayAndTime(date.day, date.month, year = date.year.takeUnless { oneYear }, time)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Calendar(state: DatePickerState) {
    val language = LocalAppLanguage.current
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Material gives each day the theme's target; seven of 48dp need the full width, so a narrower window's days
        // keep the 40dp of their circle instead of being squeezed (S1231).
        val target = LocalMinimumInteractiveComponentSize.current
        val cell = if (maxWidth < PickerWidth) DayCellSize else target
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides cell) {
            DatePicker(
                state = state,
                modifier = Modifier.testTag(DATE_PICKER_TAG),
                dateFormatter = remember(language) { AppDateFormatter(designSystemStrings(language).dateTime) },
                colors = DatePickerDefaults.colors(containerColor = AppTheme.colors.surfaceContainerLow),
                title = null,
                headline = null,
                showModeToggle = false,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Clock(state: TimePickerState) {
    val density = LocalDensity.current
    val largest = ClockLineRoom.value / AppTheme.typography.displayLarge.lineHeight.value
    val scale = density.fontScale.coerceAtMost(largest)
    CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
        // Material's own choice is its wide layout in a window wider than tall, which does not fit this dialog.
        TimePicker(
            state = state,
            modifier = Modifier.padding(top = AppTheme.spacing.x2).testTag(TIME_PICKER_TAG),
            colors = TimePickerDefaults.colors(containerColor = AppTheme.colors.surfaceContainerLow),
            layoutType = TimePickerLayoutType.Vertical,
        )
    }
}

/** "Now" when it is offered, "Cancel" and "Apply", at the end; they wrap when the text is large. */
@Composable
private fun Actions(
    options: AppDateTimePickerOptions,
    onEvent: (AppDateTimeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val strings = currentDesignSystemStrings().dateTime
    val height = Modifier.heightIn(min = spacing.modalActionHeight)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.x2, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(spacing.x2),
    ) {
        if (options.offersNow) {
            AppTextButton(strings.now, onClick = { onEvent(AppDateTimeEvent.NowChosen) }, modifier = height)
        }
        AppButton(strings.cancel, onClick = { onEvent(AppDateTimeEvent.Dismissed) }, modifier = height)
        PrimaryAppButton(
            text = strings.apply,
            onClick = { onEvent(AppDateTimeEvent.Applied) },
            modifier = height,
            enabled = options.canApply,
        )
    }
}

/** 28 November 2026, a Saturday, and the 30 days before it: the check-in's range. */
private const val PREVIEW_DAY = 20_785L
private const val PREVIEW_DAYS_BACK = 30L
private const val PREVIEW_MINUTE = 20 * MINUTES_PER_HOUR + 5

/** The picker as the check-in opens it, on the date. */
@Preview
@Composable
private fun AppDateTimePickerPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppDateTimePicker(
            value = AppDateTime(PREVIEW_DAY, PREVIEW_MINUTE),
            options = AppDateTimePickerOptions(
                title = currentDesignSystemStrings().sampleEntryTime,
                selectableDays = PREVIEW_DAY - PREVIEW_DAYS_BACK..PREVIEW_DAY,
                offersNow = true,
            ),
            onEvent = {},
        )
    }
}

/** The "Time" tab's clock, which a still preview of the dialog does not reach. */
@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun AppDateTimePickerClockPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        Clock(rememberClockState(PREVIEW_MINUTE, deviceUses24HourClock(), onChoose = {}))
    }
}
