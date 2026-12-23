package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.common.AppError
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.illnesses.EditedMetric
import com.raddware.flaremap.core.data.illnesses.IllnessDetails
import com.raddware.flaremap.core.data.illnesses.IllnessTemplate
import com.raddware.flaremap.core.data.illnesses.Metric
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricSave
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import com.raddware.flaremap.core.mvi.ScreenError
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import com.raddware.flaremap.feature.illnesses.api.IllnessesNavigation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

private const val LOAD_KEY = "load"
private const val WATCH_KEY = "watch"
private const val WRITE_KEY = "write"
private const val CONFIRM_KEY = "confirm"
private const val OPEN_KEY = "open"
private const val LEAVE_KEY = "leave"

private typealias Emit = FlowCollector<Output<IllnessEditorPartial, Nothing>>

/**
 * Fills the form, writes it and goes where the user asks through [navigation] (NAV-03); it never writes State (MVI-07).
 * The [route] says what the form starts from: a stored illness, a template, or blank. [editorKey] names this editor in
 * the [handBack], through which the metric editor edits the draft's metrics (S802). Each write runs to the end in the
 * repository even if the screen leaves (MVI-11), and a failure becomes an error in `Content` with the draft untouched
 * (MVI-02, UI-12). An archive only runs after its confirmation (UI-11), and Close asks before dropping changes.
 */
internal class IllnessEditorProcessor(
    private val route: IllnessEditorRoute,
    private val editorKey: String,
    private val source: IllnessEditorSource,
    private val handBack: MetricHandBack,
    private val navigation: IllnessesNavigation,
) : Processor<IllnessEditorIntent, IllnessEditorState, IllnessEditorPartial, Nothing> {
    override fun process(
        intent: IllnessEditorIntent,
        state: () -> IllnessEditorState,
    ): Flow<Output<IllnessEditorPartial, Nothing>> = flow {
        when (intent) {
            IllnessEditorIntent.Load -> load()

            IllnessEditorIntent.WatchMetrics -> watchMetrics()

            is IllnessEditorIntent.NameChanged -> emit(IllnessEditorPartial.NameChanged(intent.name, intent.revision))

            is IllnessEditorIntent.InputPending -> emit(IllnessEditorPartial.InputPending(intent.isPending))

            is IllnessEditorIntent.AccentChosen -> emit(IllnessEditorPartial.AccentChosen(intent.accent))

            is IllnessEditorIntent.ShapeChosen -> emit(IllnessEditorPartial.ShapeChosen(intent.shape))

            is IllnessEditorIntent.MoveMetric -> emit(IllnessEditorPartial.MetricMoved(intent.key, intent.move))

            is IllnessEditorIntent.RequiredChanged ->
                emit(IllnessEditorPartial.RequiredChanged(intent.key, intent.required))

            IllnessEditorIntent.AddMetric -> openMetric(state(), metricKey = null)

            is IllnessEditorIntent.OpenMetric -> openMetric(state(), intent.key)

            IllnessEditorIntent.OpenThreshold -> {
                val current = state()
                val illnessId = current.illnessId
                if (illnessId != null && current.isEditable) navigation.openThreshold(illnessId)
            }

            IllnessEditorIntent.Save -> save(state())

            is IllnessEditorIntent.AskArchive -> askArchive(intent.pendingInput, state())

            IllnessEditorIntent.ConfirmArchive -> setArchived(state(), archive = true)

            IllnessEditorIntent.Restore -> setArchived(state(), archive = false)

            is IllnessEditorIntent.Back -> back(intent, state())

            IllnessEditorIntent.ConfirmDiscard -> discard(state())

            IllnessEditorIntent.DismissError -> emit(IllnessEditorPartial.ErrorDismissed)

            IllnessEditorIntent.DismissConfirm -> emit(IllnessEditorPartial.ConfirmDismissed)
        }
    }

    override fun failureOutput(
        intent: IllnessEditorIntent,
        failure: Throwable,
    ): Output<IllnessEditorPartial, Nothing>? = when (intent) {
        IllnessEditorIntent.Load -> Output.Partial(IllnessEditorPartial.Failed(ScreenError.Unexpected))

        IllnessEditorIntent.Save -> Output.Partial(IllnessEditorPartial.Rejected(IllnessEditorError.SaveFailed))

        IllnessEditorIntent.ConfirmArchive ->
            Output.Partial(IllnessEditorPartial.Rejected(IllnessEditorError.ArchiveFailed))

        IllnessEditorIntent.Restore -> Output.Partial(IllnessEditorPartial.Rejected(IllnessEditorError.RestoreFailed))

        IllnessEditorIntent.WatchMetrics,
        is IllnessEditorIntent.NameChanged,
        is IllnessEditorIntent.InputPending,
        is IllnessEditorIntent.AccentChosen,
        is IllnessEditorIntent.ShapeChosen,
        is IllnessEditorIntent.MoveMetric,
        is IllnessEditorIntent.RequiredChanged,
        IllnessEditorIntent.AddMetric,
        is IllnessEditorIntent.OpenMetric,
        IllnessEditorIntent.OpenThreshold,
        is IllnessEditorIntent.AskArchive,
        is IllnessEditorIntent.Back,
        IllnessEditorIntent.ConfirmDiscard,
        IllnessEditorIntent.DismissError,
        IllnessEditorIntent.DismissConfirm,
        -> null
    }

    private suspend fun Emit.emit(partial: IllnessEditorPartial) = emit(Output.Partial(partial))

    /** A stored illness is followed, so its archive stays current; a template or blank fills the form once. */
    private suspend fun Emit.load() {
        emit(IllnessEditorPartial.Loading)
        val illnessId = route.illnessId
        val templateKey = route.templateKey
        when {
            illnessId != null -> source.illness(illnessId).collect { stored ->
                emit(
                    when (stored) {
                        is Outcome.Failure -> stored.error.toLoadPartial()
                        is Outcome.Success -> stored.value?.toLoaded() ?: IllnessEditorPartial.Removed
                    },
                )
            }

            templateKey != null -> emit(
                when (val template = source.template(templateKey)) {
                    is Outcome.Failure -> template.error.toLoadPartial()

                    is Outcome.Success -> template.value?.toLoaded()
                        ?: IllnessEditorPartial.Failed(IllnessEditorFailure.TemplateGone)
                },
            )

            else -> emit(IllnessEditorPartial.Loaded(IllnessForm()))
        }
    }

    /** Each answer of the metric editor is applied to the draft, then taken, so it applies once (S802). */
    private suspend fun Emit.watchMetrics() {
        handBack.results(editorKey).collect { results ->
            for (result in results) {
                val key = result.metricKey ?: result.requestKey
                emit(
                    when (val answer = result.answer) {
                        is MetricAnswer.Edited -> IllnessEditorPartial.MetricHandedBack(key, answer.details)
                        MetricAnswer.Removed -> IllnessEditorPartial.MetricRemoved(key)
                    },
                )
                handBack.consume(result.requestKey)
            }
        }
    }

    /** Opens the metric editor on the draft's metric [metricKey], or on a new one; only while the form is editable. */
    private fun openMetric(current: IllnessEditorState, metricKey: String?) {
        if (!current.isEditable) return
        val metric = metricKey?.let { key -> current.form.metrics.firstOrNull { it.key == key } }
        if (metricKey != null && metric == null) return
        val request = MetricRequest(
            editorKey = editorKey,
            metricKey = metric?.key,
            details = metric?.details,
            stored = current.storedDetails(metric),
            otherNames = current.form.metrics.filterNot { it.key == metricKey }.map { it.details.name },
        )
        navigation.openMetric(handBack.open(request))
    }

    private suspend fun Emit.save(current: IllnessEditorState) {
        if (!current.isEditable) return
        if (!current.isNameValid) {
            emit(IllnessEditorPartial.Rejected(IllnessEditorError.NameMissing))
            return
        }
        emit(IllnessEditorPartial.Working(IllnessEditorWork.Saving))
        val form = current.form
        val details = IllnessDetails(form.name, form.accent, form.shape)
        val illnessId = current.illnessId
        val result = if (illnessId == null) {
            source.create(details, form.metrics.map { it.details }, route.templateKey)
        } else {
            source.saveEdits(illnessId, details, form.metrics.map { EditedMetric(it.metricId, it.details) })
        }
        when (result) {
            is Outcome.Success -> when (val save = result.value) {
                is MetricSave.Saved -> {
                    emit(IllnessEditorPartial.Left)
                    navigation.closeEditor(route.opening, afterAdding = illnessId == null)
                }

                is MetricSave.NameTaken ->
                    emit(IllnessEditorPartial.Rejected(IllnessEditorError.MetricNameTaken(save.name)))
            }

            is Outcome.Failure -> emit(result.error.toSavePartial(isNew = illnessId == null))
        }
    }

    /**
     * With changes, or typing not yet in State, the discard question comes first (S808); the archive question names the
     * illness as stored.
     */
    private suspend fun Emit.askArchive(pendingInput: Boolean, current: IllnessEditorState) {
        if (current.illnessId == null || !current.isEditable) return
        val question = if (current.isChanged || pendingInput) {
            IllnessEditorConfirm.Discard(thenArchive = true)
        } else {
            IllnessEditorConfirm.Archive(current.loaded.name)
        }
        emit(IllnessEditorPartial.Asked(question))
    }

    /**
     * Archives, only after its question was answered with nothing unsaved (UI-11), or restores an archived illness.
     * Either way the editor stays: read-only with Restore, or editable again, in place (S808). A change that reached
     * the form while the archive question was open is not dropped unasked: the discard question comes again (S813).
     */
    private suspend fun Emit.setArchived(current: IllnessEditorState, archive: Boolean) {
        val illnessId = current.illnessId
        val asked = current.isEditable && current.confirm is IllnessEditorConfirm.Archive
        if (archive && asked && current.isChanged) {
            emit(IllnessEditorPartial.Asked(IllnessEditorConfirm.Discard(thenArchive = true)))
            return
        }
        val allowed = if (archive) {
            asked
        } else {
            current.phase is ScreenPhase.Content && current.archived && !current.isBusy
        }
        if (illnessId == null || !allowed) return
        emit(IllnessEditorPartial.Working(if (archive) IllnessEditorWork.Archiving else IllnessEditorWork.Restoring))
        val result = if (archive) source.archive(illnessId) else source.restore(illnessId)
        when (result) {
            is Outcome.Success -> emit(IllnessEditorPartial.ArchivedChanged(archived = archive))

            is Outcome.Failure -> {
                val failed = if (archive) IllnessEditorError.ArchiveFailed else IllnessEditorError.RestoreFailed
                emit(result.error.toWritePartial(failed))
            }
        }
    }

    /** Decided by [backAction], the function the screen's back interceptor is enabled by (MVI-11, UI-12). */
    private suspend fun Emit.back(intent: IllnessEditorIntent.Back, current: IllnessEditorState) {
        when (current.backAction(intent.pendingInput)) {
            IllnessEditorBack.Wait -> Unit

            IllnessEditorBack.Ask -> emit(IllnessEditorPartial.Asked(IllnessEditorConfirm.Discard()))

            IllnessEditorBack.Leave -> {
                emit(IllnessEditorPartial.Left)
                navigation.closeEditor(route.opening)
            }
        }
    }

    /** The discard dialog's answer: leaves, or puts the form back and asks the archive question next. */
    private suspend fun Emit.discard(current: IllnessEditorState) {
        when (val confirm = current.confirm) {
            is IllnessEditorConfirm.Discard -> if (confirm.thenArchive) {
                emit(IllnessEditorPartial.Reverted)
                emit(IllnessEditorPartial.Asked(IllnessEditorConfirm.Archive(current.loaded.name)))
            } else {
                emit(IllnessEditorPartial.Left)
                navigation.closeEditor(route.opening)
            }

            is IllnessEditorConfirm.Archive, null -> Unit
        }
    }
}

/** What the form holds for this stored illness, read-only when it is archived. */
private fun StoredIllness.toLoaded(): IllnessEditorPartial = IllnessEditorPartial.Loaded(
    form = IllnessForm(
        name = illness.name,
        accent = illness.accent,
        shape = illness.shape,
        metrics = metrics.map { DraftMetric(key = it.id, metricId = it.id, details = it.details) },
    ),
    archived = illness.isArchived,
)

/**
 * What the form holds for this template: its name and its metrics in order, each a new metric keyed by its place,
 * which no request key can be, and the first accent and shape (S808).
 */
private fun IllnessTemplate.toLoaded(): IllnessEditorPartial = IllnessEditorPartial.Loaded(
    IllnessForm(
        name = name,
        metrics = metrics.mapIndexed { index, details -> DraftMetric("template-$index", null, details) },
    ),
)

/** The draft [metric] as the database has it, from what the form was filled with, or `null` when it is a new one. */
private fun IllnessEditorState.storedDetails(metric: DraftMetric?): MetricDetails? =
    loaded.metrics.firstOrNull { it.metricId != null && it.metricId == metric?.metricId }?.details

/** A stored metric's details as the draft holds them. */
private val Metric.details: MetricDetails
    get() = MetricDetails(type, name, required, direction, unit)

/** Every error while loading; a new error kind must be placed here (UI-16). */
private fun AppError.toLoadPartial(): IllnessEditorPartial = when (this) {
    AppError.NotFound -> IllnessEditorPartial.Removed

    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        IllnessEditorPartial.Failed(IllnessEditorFailure.DidNotLoad)
}

/**
 * Every error of a save: its own message (UI-16); a new error kind must be placed here. A saved illness that is gone is
 * removed; a new one has no stored illness, so `NotFound` there (no active person) is a failed save.
 */
private fun AppError.toSavePartial(isNew: Boolean): IllnessEditorPartial = when (this) {
    AppError.NotFound ->
        if (isNew) IllnessEditorPartial.Rejected(IllnessEditorError.SaveFailed) else IllnessEditorPartial.Removed

    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        IllnessEditorPartial.Rejected(IllnessEditorError.SaveFailed)
}

/** Every error of an archive or a restore: [failed], or removed when the illness is gone (UI-16). */
private fun AppError.toWritePartial(failed: IllnessEditorError): IllnessEditorPartial = when (this) {
    AppError.NotFound -> IllnessEditorPartial.Removed

    AppError.Invalid, AppError.Storage, AppError.NotAvailable, AppError.Unexpected ->
        IllnessEditorPartial.Rejected(failed)
}

/**
 * How each editor intent runs (MVI-12): a new load takes the place of the running one and the hand-back is watched
 * once; the writes share one key, so only one runs at a time; the questions apply in order; opening another screen runs
 * once at a time; and leaving runs once.
 *
 * Field changes and metric moves run side by side and still apply in the order they were made, so two moves sent
 * together move twice: each is one partial, emitted without waiting for anything. `Ordered` would hand them on some
 * turns of the main queue later, and a navigation asked for in the same moment could then be judged before the change
 * is in State and drop it unasked (ADR 0004, amendment of 2026-12-20).
 */
internal fun illnessEditorPolicy(intent: IllnessEditorIntent): IntentPolicy = when (intent) {
    IllnessEditorIntent.Load -> IntentPolicy.Latest(LOAD_KEY)

    IllnessEditorIntent.WatchMetrics -> IntentPolicy.Once(WATCH_KEY)

    is IllnessEditorIntent.NameChanged,
    is IllnessEditorIntent.InputPending,
    is IllnessEditorIntent.AccentChosen,
    is IllnessEditorIntent.ShapeChosen,
    is IllnessEditorIntent.MoveMetric,
    is IllnessEditorIntent.RequiredChanged,
    -> IntentPolicy.Concurrent

    IllnessEditorIntent.Save,
    IllnessEditorIntent.ConfirmArchive,
    IllnessEditorIntent.Restore,
    -> IntentPolicy.Once(WRITE_KEY)

    is IllnessEditorIntent.AskArchive,
    IllnessEditorIntent.DismissConfirm,
    IllnessEditorIntent.DismissError,
    -> IntentPolicy.Ordered(CONFIRM_KEY)

    IllnessEditorIntent.AddMetric,
    is IllnessEditorIntent.OpenMetric,
    IllnessEditorIntent.OpenThreshold,
    -> IntentPolicy.Once(OPEN_KEY)

    is IllnessEditorIntent.Back, IllnessEditorIntent.ConfirmDiscard -> IntentPolicy.Once(LEAVE_KEY)
}
