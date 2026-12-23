package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.input.then
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first

/** Test tags on the two fields. */
internal const val DURATION_HOURS_TAG = "AppDurationChips.hours"
internal const val DURATION_MINUTES_TAG = "AppDurationChips.minutes"

private val FieldWidth = 112.dp
private const val STACKING_FONT_SCALE = 1.5f
private const val SAMPLE_MINUTES = 80

/**
 * The words of the fields "Other" opens under the duration chips (follow-up F7): their labels, a message per
 * [AppDurationError], and the [placeholder] an empty field shows in grey, "0" in the frames.
 */
@Immutable
public data class AppDurationFieldTexts(
    val hours: String,
    val minutes: String,
    val hoursError: String,
    val minutesError: String,
    val tooShortError: String,
    val placeholder: String,
)

/** Which field has focus, or had it last, so a click on the open "Other" chip can give it back (S1037). */
internal class DurationFieldFocus {
    val hours = FocusRequester()
    val minutes = FocusRequester()
    var lastMinutes = false

    /** Puts focus back in the field that had it last. */
    fun restore() {
        (if (lastMinutes) minutes else hours).requestFocus()
    }
}

/** What one field shows. */
private class FieldSpec(val label: String, val tag: String, val text: OwnText, val isError: Boolean)

/**
 * The hours and minutes fields "Other" opens under the duration chips (follow-up F7; S532, S1037): two outlined number
 * fields, "Hours" first, 112dp wide with 8dp between, that stack at full width at 200% text; empty, each shows
 * [AppDurationFieldTexts.placeholder] in grey under its label. Each field keeps its own text and cursor (UI-12) and
 * reports each change of its text as an event to [onEvent], for the form to apply with [after]: an edit is reported in
 * the event that made it, so a digit is dispatched before a tap on Save right after it is handled; that Save stores it
 * is the form's side, which must store from State that holds the reported text. It takes the form's text only when the
 * form changes it to a text the field did not report (a restore or a reset), so a form that answers late never moves
 * the cursor or loses a digit. Only digits are kept, Arabic-Indic ones as 0-9, at most two. A
 * leave and Done (Enter on desktop) go to [onEvent] too, each after any text of either field not yet reported (an undo
 * is reported a moment later), so neither overtakes the last digit typed. What is wrong ([error]) shows once under both
 * in `error`, a polite live region, and marks only the wrong field (both when the whole is under a minute). Focus
 * starts in Hours when they appear; moving between the two fields is not leaving them, and while
 * [DurationFieldsState.pointerHeld] (a press on the chips) a leave waits for its release.
 */
@Composable
internal fun AppDurationFields(
    value: AppDurationValue.Entering,
    texts: AppDurationFieldTexts,
    onEvent: (AppDurationEvent) -> Unit,
    modifier: Modifier = Modifier,
    state: DurationFieldsState = DurationFieldsState(),
) {
    var hoursFocused by remember { mutableStateOf(false) }
    var minutesFocused by remember { mutableStateOf(false) }
    val focus = state.focus
    val hoursText = rememberOwnText(value.hours) { onEvent(AppDurationEvent.HoursTyped(it)) }
    val minutesText = rememberOwnText(value.minutes) { onEvent(AppDurationEvent.MinutesTyped(it)) }
    val leave = {
        // A text typed but not yet reported goes first, so the form never closes on the text before it (UI-12).
        hoursText.flush()
        minutesText.flush()
        onEvent(AppDurationEvent.FieldsLeft)
    }
    FocusAndLeave({ hoursFocused || minutesFocused }, state.pointerHeld, focus.hours, leave)
    val stacked = LocalDensity.current.fontScale >= STACKING_FONT_SCALE
    val size = if (stacked) Modifier.fillMaxWidth() else Modifier.width(FieldWidth)
    val hours = FieldSpec(texts.hours, DURATION_HOURS_TAG, hoursText, value.hoursWrong)
    val minutes = FieldSpec(texts.minutes, DURATION_MINUTES_TAG, minutesText, value.minutesWrong)
    val hoursOwn = AppOwnTextOptions(texts.placeholder, hoursText.input, leave)
    val minutesOwn = AppOwnTextOptions(texts.placeholder, minutesText.input, leave)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x1)) {
        // One row that wraps, so the fields stay the same nodes, and keep their focus, when the text size changes.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2),
        ) {
            val hoursModifier = size.focusRequester(focus.hours).onFocusChanged {
                hoursFocused = it.isFocused
                if (it.isFocused) focus.lastMinutes = false
            }
            val minutesModifier = size.focusRequester(focus.minutes).onFocusChanged {
                minutesFocused = it.isFocused
                if (it.isFocused) focus.lastMinutes = true
            }
            DurationField(hours, state.enabled, hoursOwn, hoursModifier)
            DurationField(minutes, state.enabled, minutesOwn, minutesModifier)
        }
        value.error?.let { error ->
            ErrorMessage(
                texts.message(error),
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** What [AppDurationFields] takes from the input around them beside the value: [enabled], focus, and a held press. */
internal class DurationFieldsState(
    val enabled: Boolean = true,
    val focus: DurationFieldFocus = DurationFieldFocus(),
    val pointerHeld: Boolean = false,
)

private fun AppDurationFieldTexts.message(error: AppDurationError): String = when (error) {
    AppDurationError.HoursOutOfRange -> hoursError
    AppDurationError.MinutesOutOfRange -> minutesError
    AppDurationError.TooShort -> tooShortError
}

/**
 * Puts focus in [first] once the fields are drawn, and calls [onLeave] each time focus leaves both fields: a frame
 * later, so a move from one field to the other is no leave, and only once no press is [held], so a click that took
 * the focus lands before the fields close and nothing moves under it. Focus back in a field by then is no leave.
 */
@Composable
private fun FocusAndLeave(isFocused: () -> Boolean, held: Boolean, first: FocusRequester, onLeave: () -> Unit) {
    var wasFocused by remember { mutableStateOf(false) }
    val leave by rememberUpdatedState(onLeave)
    val isHeld by rememberUpdatedState(held)
    val focusedNow by rememberUpdatedState(isFocused)
    val focused = isFocused()
    LaunchedEffect(Unit) {
        // After the frame that draws the fields, so there is something to focus.
        withFrameNanos { }
        first.requestFocus()
    }
    LaunchedEffect(focused) {
        if (focused) {
            wasFocused = true
        } else if (wasFocused) {
            // Focus coming back, to the other field or after a click on the open "Other" chip, restarts this first.
            // The check after the last frame guards an order of frame and recomposition the test clock never
            // produces; planting its removal is not caught, and it stays (review of 2026-12-23).
            withFrameNanos { }
            snapshotFlow { isHeld }.first { !it }
            withFrameNanos { }
            if (!focusedNow()) {
                wasFocused = false
                leave()
            }
        }
    }
}

@Composable
private fun DurationField(spec: FieldSpec, enabled: Boolean, own: AppOwnTextOptions, modifier: Modifier = Modifier) {
    AppTextField(
        state = spec.text.state,
        label = spec.label,
        modifier = modifier.testTag(spec.tag),
        options = AppTextFieldOptions(
            enabled = enabled,
            isError = spec.isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        ),
        own = own,
    )
}

/**
 * A field's own text (UI-12), started from the form's [formText]. Each text the user makes is reported to [onType]
 * and waits for the form to answer with it; a form's text that answers a report, even a late or an older one, leaves
 * the field as it is, and any other change of the form's text replaces the field's, with the cursor at the end. Typing
 * is reported by the field's [OwnText.input], in the event of the edit; a change that does not pass through it (an undo
 * or a redo) is reported once the snapshot is applied.
 */
@Composable
private fun rememberOwnText(formText: String, onType: (String) -> Unit): OwnText {
    val report by rememberUpdatedState(onType)
    val own = remember { OwnText(formText) { report(it) } }
    SideEffect { own.formSays(formText) }
    LaunchedEffect(own) {
        snapshotFlow { own.state.text.toString() }.collect { own.reportIfNew(it) }
    }
    return own
}

private class OwnText(formText: String, private val report: (String) -> Unit) {
    val state = TextFieldState(formText)
    private var lastForm = formText
    private var shown = formText
    private val waiting = ArrayDeque<String>()

    /**
     * [DurationDigits], then the text it leaves reported at once, before the edit's event ends (UI-12). Inside the
     * transformation [state] still holds the text before the edit, so the report must not call [flush] or change the
     * field at once.
     */
    val input: InputTransformation =
        DurationDigits.then(InputTransformation { reportIfNew(asCharSequence().toString()) })

    /** Reports what the field holds now if it has not been reported yet, before a leave or Done. */
    fun flush() {
        reportIfNew(state.text.toString())
    }

    /** Reports [text] if it is new from the user: then it waits for the form's answer. */
    fun reportIfNew(text: String) {
        if (text == shown) return
        shown = text
        waiting.addLast(text)
        report(text)
    }

    fun formSays(text: String) {
        if (text == lastForm) return
        lastForm = text
        // The first report it answers: the same text can wait twice ("1", "", "1"), and an answer to the first leaves
        // the others still to come.
        val answered = waiting.indexOf(text)
        if (answered >= 0) {
            repeat(answered + 1) { waiting.removeFirst() }
        } else {
            waiting.clear()
            shown = text
            if (state.text.toString() != text) state.setTextAndPlaceCursorAtEnd(text)
        }
    }
}

/**
 * Keeps only the digits of each edit, Arabic-Indic ones as 0-9 in place so the cursor stays where it was, and at most
 * [DURATION_MAX_DIGITS] of them (S1037). A key that leaves nothing new changes nothing.
 */
private object DurationDigits : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        for (index in length - 1 downTo 0) {
            val char = charAt(index)
            when {
                !char.isDigit() -> delete(index, index + 1)
                char !in '0'..'9' -> replace(index, index + 1, char.digitToInt().toString())
            }
        }
        if (length > DURATION_MAX_DIGITS) delete(DURATION_MAX_DIGITS, length)
    }
}

/** The words of the fields in the sample strings, for the previews. */
internal fun DesignSystemStrings.sampleDurationFieldTexts() = AppDurationFieldTexts(
    hours = sampleHours,
    minutes = sampleMinutes,
    hoursError = sampleHoursError,
    minutesError = sampleMinutesError,
    tooShortError = sampleTooShortError,
    placeholder = sampleDurationPlaceholder,
)

/** The fields just opened, opened over 1 h 20 min, and with minutes over 59, in every preview variant. */
@Preview
@Composable
private fun AppDurationFieldsPreview(@PreviewParameter(PreviewConfigProvider::class) config: PreviewConfig) {
    AppPreview(config) {
        val texts = currentDesignSystemStrings().sampleDurationFieldTexts()
        val opened = AppDurationValue.Entering(hours = "", minutes = "", openedOver = null, checked = false)
        val filled = opened.copy(hours = "1", minutes = "20", openedOver = SAMPLE_MINUTES)
        val wrong = opened.copy(minutes = "75", checked = true)
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.x2)) {
            for (shown in listOf(opened, filled, wrong)) {
                AppDurationFields(value = shown, texts = texts, onEvent = {})
            }
        }
    }
}
