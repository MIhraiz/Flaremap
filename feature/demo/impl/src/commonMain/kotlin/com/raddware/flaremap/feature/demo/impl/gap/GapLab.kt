package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.feature.demo.impl.candidate.ApplicationScope
import com.raddware.flaremap.feature.demo.impl.candidate.StoreConfig
import com.raddware.flaremap.feature.demo.impl.candidate.StoreFailure
import com.raddware.flaremap.feature.demo.impl.candidate.collectEffects
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.raddware.flaremap.feature.demo.impl.candidate.Store as CandidateStore
import com.raddware.flaremap.feature.demo.impl.sketch.Store as SketchStore

/**
 * Runs the six cases against one Store, the sketch's or the candidate's, and reports what happened ([report]). Each
 * Store runs in its own scope under [scope] (the demo's ViewModel scope), with a plain `Job` and an exception handler:
 * a throw that reaches it stops that Store, every later case does nothing, and [GapReport.stop] says so, instead of
 * closing the app. (With the ViewModel's own scope a throw would reach the platform's handler and close the app.)
 * The fakes and [applicationScope] outlive the Store; the lab is made again when a switch changes.
 */
internal class GapLab(private val setup: GapSetup, scope: CoroutineScope, applicationScope: ApplicationScope) {
    private val labJob = SupervisorJob(scope.coroutineContext[Job])
    private val labScope = CoroutineScope(scope.coroutineContext + labJob)

    private val drafts = DemoDraftRepository()
    private val values = DemoValueRepository()
    private val writes: DemoWriteRepository = when (setup.mode) {
        GapMode.Sketch -> SketchWriteRepository()
        GapMode.Candidate -> CandidateWriteRepository(applicationScope)
    }

    private val storeState = MutableStateFlow(GapState())
    private val records = MutableStateFlow(GapRecords())

    /** Whether the screen's effect collector is collecting; case 6 stops it. */
    private val collecting = MutableStateFlow(true)

    private var lastCase: GapCase? = null
    private var stateReader: Job? = null
    private var store: LabStore = open(GapState())

    val report: StateFlow<GapReport> =
        combine(storeState, records, writes.status, values.subscribers) { state, observed, write, subscriptions ->
            gapReport(setup, state, observed, write, subscriptions)
        }.stateIn(
            labScope,
            SharingStarted.Eagerly,
            gapReport(setup, storeState.value, records.value, writes.status.value, values.subscribers.value),
        )

    fun run(case: GapCase) {
        lastCase = case
        val current = store
        records.update { it.copy(runs = it.runs + (case to (it.runs[case] ?: 0) + 1)) }
        when (case) {
            GapCase.ProcessorThrows -> {
                current.dispatch(GapIntent.ThrowInProcessor)
                current.dispatch(GapIntent.CheckStillWorking)
            }

            GapCase.ReducerThrows -> {
                current.dispatch(GapIntent.Count)
                current.dispatch(GapIntent.ThrowInReducer)
                current.dispatch(GapIntent.Count)
            }

            GapCase.SaveForm -> {
                // The screen makes the intent from the form it shows; the form changes while the save runs, to the
                // other draft, so that every press shows the difference.
                val shown = current.state.value.form
                records.update { it.copy(savesRequested = it.savesRequested + 1) }
                current.dispatch(GapIntent.SaveForm(snapshot = shown))
                current.dispatch(GapIntent.EditForm(if (shown == FIRST_DRAFT) SECOND_DRAFT else FIRST_DRAFT))
            }

            GapCase.SaveThenLeave -> current.dispatch(GapIntent.Write)

            GapCase.SameTwice -> {
                records.update { it.copy(rightValue = FAST_VALUE, valuesRequested = it.valuesRequested + 2) }
                current.dispatch(GapIntent.Observe)
                current.dispatch(GapIntent.Observe)
                current.dispatch(GapIntent.SetValue(SLOW_VALUE))
                current.dispatch(GapIntent.SetValue(FAST_VALUE))
            }

            GapCase.UndoOffer -> labScope.launch { offerUndoWhileNotCollecting(current) }
        }
    }

    /** Case 4's "Leave": the Store is cancelled as when its entry leaves, then the screen is opened again. */
    fun leave() {
        val wasWriting = writes.status.value == WriteStatus.Running
        store.scope.cancel()
        records.value = GapRecords(leftDuringWrite = wasWriting)
        store = open(GapState())
    }

    /** Case 6: the user has seen the undo offer. */
    fun acknowledgeUndo() {
        store.dispatch(GapIntent.AcknowledgeUndo)
    }

    /** Case 6: a harmless effect sent while the collector runs, delivered once ([GapReport.ticks]). */
    fun sendTick() {
        store.dispatch(GapIntent.SendTick)
    }

    /** Ends the lab and its Store; the fakes' writes on the application scope go on. */
    fun close() {
        labJob.cancel()
    }

    /**
     * Case 6 as the plan words it: the offer is sent while the collector is stopped, then the Store is recreated.
     * Recreated from its last State, as MVI-13 allows ("restoration and tests can start anywhere"); the effects
     * still in the old Store's channel are lost with it. Kept apart because the owner may choose another sequence.
     */
    private suspend fun offerUndoWhileNotCollecting(current: LabStore) {
        collecting.value = false
        val offers = current.state.value.offersMade
        current.dispatch(GapIntent.OfferUndo)
        current.state.first { it.offersMade > offers }
        current.scope.cancel()
        store = open(current.state.value)
        collecting.value = true
    }

    private fun open(initial: GapState): LabStore {
        val handler = CoroutineExceptionHandler { _, failure ->
            val stop = StoreStop(
                exceptionType = failure::class.simpleName,
                during = lastCase,
                onPurpose = setup.mode == GapMode.Candidate && setup.failFast,
            )
            records.update { it.copy(stop = stop) }
        }
        val storeScope = CoroutineScope(labScope.coroutineContext + Job(labJob) + handler)
        val opened = when (setup.mode) {
            GapMode.Sketch -> sketchStore(initial, storeScope)
            GapMode.Candidate -> candidateStore(initial, storeScope)
        }
        // Read from the lab's scope, so that the last State of a Store that stopped is still shown.
        stateReader?.cancel()
        stateReader = labScope.launch { opened.state.collect { storeState.value = it } }
        storeScope.launch {
            collectEffects(opened.effects, collecting) { effect ->
                when (effect) {
                    GapEffect.UndoOffer -> records.update { it.copy(undoEffects = it.undoEffects + 1) }
                    GapEffect.Tick -> records.update { it.copy(ticks = it.ticks + 1) }
                }
            }
        }
        opened.dispatch(GapIntent.Start)
        return opened
    }

    private fun sketchStore(initial: GapState, storeScope: CoroutineScope): LabStore {
        val sketch = SketchStore(initial, SketchGapProcessor(drafts, writes, values), GapReducer(), storeScope)
        return LabStore(sketch.state, sketch.effects, sketch::dispatch, storeScope)
    }

    private fun candidateStore(initial: GapState, storeScope: CoroutineScope): LabStore {
        val config = StoreConfig(failFast = setup.failFast) { failure ->
            when (failure) {
                is StoreFailure.InProcessor -> records.update { it.copy(processorFailures = it.processorFailures + 1) }
                is StoreFailure.InReducer -> records.update { it.copy(reducerFailures = it.reducerFailures + 1) }
            }
        }
        val candidate = CandidateStore(
            initialState = initial,
            processor = CandidateGapProcessor(drafts, writes, values),
            reducer = GapReducer(),
            policy = ::gapPolicy,
            config = config,
            scope = storeScope,
        )
        return LabStore(candidate.state, candidate.effects, candidate::dispatch, storeScope)
    }

    /** Either Store, as the lab uses it. */
    private class LabStore(
        val state: StateFlow<GapState>,
        val effects: Flow<GapEffect>,
        val dispatch: (GapIntent) -> Unit,
        val scope: CoroutineScope,
    )
}
