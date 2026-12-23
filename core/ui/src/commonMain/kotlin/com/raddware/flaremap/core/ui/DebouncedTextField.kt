package com.raddware.flaremap.core.ui

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import com.raddware.flaremap.core.designsystem.AppNoteField
import com.raddware.flaremap.core.designsystem.AppTextField
import com.raddware.flaremap.core.designsystem.AppTextFieldOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How long typing must pause before a [DebouncedTextField] copies its text to State (UI-12); the only debounce. */
public val TextInputDebounce: Duration = 300.milliseconds

/**
 * Whether every [DebouncedTextField] given this sync shows the text that State holds (UI-12). A screen enables its
 * submit button only when [isSettled] and its State is valid, and routes the button's tap through [submit], which
 * checks again at the moment of the tap: it is already false in the event that changed a field's text, before any
 * frame. The keyboard action of each field calls [submit] too. Each edit is also reported at once, in the event that
 * made it, as whether text is now pending, for a screen that must count it before the pause ends (S999).
 */
@Stable
public class InputSync internal constructor(
    private val onSubmit: State<(() -> Unit)?>,
    private val onEdit: State<((isPending: Boolean) -> Unit)?>,
) {
    private val fields = mutableStateListOf<FieldInput>()

    public val isSettled: Boolean get() = fields.none { it.differs }

    /** Whether a keyboard action submits: there is a submit action. */
    internal val hasSubmit: Boolean get() = onSubmit.value != null

    /** The screen's submit action, if it has one, only while [isSettled]; otherwise nothing happens. */
    public fun submit() {
        if (isSettled) onSubmit.value?.invoke()
    }

    /** A field's text was just edited. */
    internal fun edited() {
        onEdit.value?.invoke(!isSettled)
    }

    internal fun add(field: FieldInput) {
        fields += field
    }

    internal fun remove(field: FieldInput) {
        fields -= field
    }
}

/**
 * A sync for the fields of one screen, kept across recompositions. [onSubmit] is the screen's submit action, which the
 * fields' keyboard action calls through [InputSync.submit]. [onEdit] is called in the event of each edit, with whether
 * any field then holds text that State does not. The latest ones passed are used.
 */
@Composable
public fun rememberInputSync(
    onSubmit: (() -> Unit)? = null,
    onEdit: ((isPending: Boolean) -> Unit)? = null,
): InputSync {
    val submit = rememberUpdatedState(onSubmit)
    val edit = rememberUpdatedState(onEdit)
    return remember(submit, edit) { InputSync(submit, edit) }
}

/**
 * One field's place in an [InputSync]: its own [text], the text State [held] for it, and the text it last sent. It
 * joins the sync while the field is composed, and leaves when the field is forgotten or its composition abandoned. A
 * field that leaves with unsent text sends it first, so the sync never settles over text State has not been given.
 * With no [send] the field is disabled: it never differs and sends nothing.
 */
internal class FieldInput(
    private val sync: InputSync,
    private val text: State<String>,
    private val held: State<String>,
    private val send: State<((String) -> Unit)?>,
) : RememberObserver {
    /** The fill-time text, then each text sent; typing is sent only when it differs from this, not from [held]. */
    private var lastSent: String = held.value

    val differs: Boolean get() = send.value != null && text.value != held.value

    init {
        sync.add(this)
    }

    fun isUnsent(typed: String): Boolean = typed != lastSent

    fun sendNow(typed: String) {
        val to = send.value ?: return
        lastSent = typed
        to(typed)
    }

    /** The field, disabled, was filled again with [filled], the text State holds; it counts as sent. */
    fun refill(filled: String) {
        lastSent = filled
    }

    override fun onRemembered() = Unit

    /** Unsent text is sent, and the sync says whether anything is still pending once this field is gone from it. */
    override fun onForgotten() {
        val wasPending = differs
        if (isUnsent(text.value)) sendNow(text.value)
        sync.remove(this)
        if (wasPending) sync.edited()
    }

    override fun onAbandoned() {
        sync.remove(this)
    }
}

/**
 * What a [DebouncedTextField] says around its text: its [text], and under the field an [errorMessage] with what is
 * wrong with the text State holds, which makes the field an error (`DESIGN_SYSTEM.md` section 8.5).
 */
@Immutable
public data class FieldLabel(val text: String, val errorMessage: String? = null)

/** [DebouncedTextField] for a field with no error message of its own. */
@Composable
public fun DebouncedTextField(
    value: String,
    onValueChange: ((String) -> Unit)?,
    sync: InputSync,
    label: String,
    modifier: Modifier = Modifier,
) {
    DebouncedTextField(value, onValueChange, sync, FieldLabel(label), modifier)
}

/**
 * A text field that keeps its own text (UI-12). It is filled from [value], the text held in State, once, when it first
 * appears; the screen shows it with its content, so that is when content first loads, and a reload through
 * `ScreenPhase.Loading` fills it again. Later changes of [value] while it is shown do not change the text; a screen
 * that resets a form after a save wraps it in `key(generation)`. The text survives the screen being recreated.
 * Typing is copied to State through [onValueChange] once it pauses for [TextInputDebounce], when it differs from the
 * text this field last sent (or was filled with): an untouched field, or typing undone within the pause, sends
 * nothing, and with a Store that applies changes later, typing back to an earlier text is still sent. Text still
 * pending when the field leaves the composition is sent at once. The keyboard action is [InputSync.submit], ignored
 * while [sync] is not settled.
 *
 * With no [onValueChange] the field is disabled (an archived illness's name, a form while it saves): Material's
 * disabled text field (UI-17), which takes no typing and is read as disabled. It shows [value] and follows it, so it
 * is enabled again showing the text State holds, and it never holds [sync] unsettled. A screen disables a field once
 * [sync] is settled; typing not yet sent when a field is disabled is dropped.
 *
 * An error message in [label] is about the text State holds, so it follows the typing after the pause.
 */
@Composable
public fun DebouncedTextField(
    value: String,
    onValueChange: ((String) -> Unit)?,
    sync: InputSync,
    label: FieldLabel,
    modifier: Modifier = Modifier,
) {
    val text = rememberFieldText(value, onValueChange, sync)
    val enabled = onValueChange != null
    AppTextField(
        value = if (enabled) text.value else value,
        onValueChange = {
            text.value = it
            sync.edited()
        },
        label = label.text,
        modifier = modifier,
        options = AppTextFieldOptions(
            enabled = enabled,
            keyboardOptions = KeyboardOptions(imeAction = if (sync.hasSubmit) ImeAction.Done else ImeAction.Default),
            keyboardActions = KeyboardActions(onDone = { sync.submit() }),
            errorMessage = label.errorMessage,
        ),
    )
}

/**
 * [DebouncedTextField] for a note: the design system's `AppNoteField`, which has several lines. It keeps, sends and
 * disables its text in the same way (UI-12); only Enter differs, which starts a new line and never submits.
 */
@Composable
public fun DebouncedNoteField(
    value: String,
    onValueChange: ((String) -> Unit)?,
    sync: InputSync,
    label: String,
    modifier: Modifier = Modifier,
) {
    val text = rememberFieldText(value, onValueChange, sync)
    val enabled = onValueChange != null
    AppNoteField(
        text = if (enabled) text.value else value,
        onTextChange = {
            text.value = it
            sync.edited()
        },
        label = label,
        modifier = modifier,
        enabled = enabled,
    )
}

/** The text a field keeps, filled from [value] and copied on through [onValueChange], as [DebouncedTextField] says. */
@Composable
private fun rememberFieldText(
    value: String,
    onValueChange: ((String) -> Unit)?,
    sync: InputSync,
): MutableState<String> {
    val text: MutableState<String> = rememberSaveable { mutableStateOf(value) }
    val held = rememberUpdatedState(value)
    val send = rememberUpdatedState(onValueChange)
    val enabled = onValueChange != null
    // Created, and so joined to the sync, while composing: a submit button composed after the field is already
    // disabled on the first frame when restored text differs from State.
    val input = remember(sync) { FieldInput(sync, text, held, send) }
    LaunchedEffect(input) {
        snapshotFlow { text.value }.collectLatest { typed ->
            if (input.isUnsent(typed)) {
                delay(TextInputDebounce)
                input.sendNow(typed)
            }
        }
    }
    // Disabled, the field takes State's text as its own, as sent, so it is enabled again showing it.
    SideEffect {
        if (!enabled && text.value != value) {
            text.value = value
            input.refill(value)
        }
    }
    return text
}
