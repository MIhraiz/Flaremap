package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import kotlinx.coroutines.flow.withIndex

/** Test tag on the time input's Material boxes. */
internal const val TIME_INPUT_TAG = "AppTimeInput.boxes"

/** 8:00 PM, the evening the previews show. */
private const val PREVIEW_EVENING = 20 * MINUTES_PER_HOUR

/**
 * A time typed into Material 3's hour and minute boxes (`TimeInput`, UI-17), with AM and PM when the device uses the
 * 12 hour clock (`SPEC.md` J4; Material reads the device's setting). The boxes are centred in the width they are given
 * (onboarding drafts; S923). [minuteOfDay], in minutes after local midnight, is read when the input is first shown;
 * after that the boxes hold the time, and each change goes to [onChange] in the same unit (S1019). Boxes the platform
 * restored with a time other than [minuteOfDay] send theirs at once, so the caller holds what they show.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AppTimeInput(minuteOfDay: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberTimePickerState(
        initialHour = minuteOfDay / MINUTES_PER_HOUR,
        initialMinute = minuteOfDay % MINUTES_PER_HOUR,
    )
    val latest by rememberUpdatedState(onChange)
    val given by rememberUpdatedState(minuteOfDay)
    LaunchedEffect(state) {
        // The first value is the time shown at the start, sent only when it is not the time given.
        snapshotFlow { state.hour * MINUTES_PER_HOUR + state.minute }.withIndex().collect { (index, minute) ->
            if (index > 0 || minute != given) latest(minute)
        }
    }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TimeInput(state = state, modifier = Modifier.testTag(TIME_INPUT_TAG))
    }
}

@Preview
@Composable
private fun AppTimeInputPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        AppTimeInput(minuteOfDay = PREVIEW_EVENING, onChange = {})
    }
}
