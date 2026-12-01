package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.feature.demo.impl.candidate.IntentPolicy
import com.raddware.flaremap.feature.demo.impl.candidate.Processor
import com.raddware.flaremap.feature.demo.impl.sketch.Output
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow

private const val OBSERVE_KEY = "observe"
private const val VALUE_KEY = "value"

/** The demo's Processor written against the candidate contract: it reads State when it needs it (gap 3). */
internal class CandidateGapProcessor(
    private val drafts: DemoDraftRepository,
    private val writes: DemoWriteRepository,
    private val values: DemoValueRepository,
) : Processor<GapIntent, GapState, GapPartial, GapEffect> {
    override fun process(intent: GapIntent, state: () -> GapState): Flow<Output<GapPartial, GapEffect>> = flow {
        when (intent) {
            GapIntent.Start -> emit(Output.Partial(GapPartial.Started))

            GapIntent.ThrowInProcessor -> error("The demo's Processor throws here (gap 1)")

            GapIntent.CheckStillWorking -> emit(Output.Partial(GapPartial.StillWorking))

            GapIntent.Count -> emit(Output.Partial(GapPartial.Counted))

            GapIntent.ThrowInReducer -> emit(Output.Partial(GapPartial.Unreducible))

            is GapIntent.SaveForm -> {
                drafts.open()
                // The form as it is now, not the snapshot in the intent (MVI-09).
                emit(Output.Partial(GapPartial.FormSaved(state().form)))
            }

            is GapIntent.EditForm -> emit(Output.Partial(GapPartial.FormEdited(intent.text)))

            GapIntent.Write -> writes.write()

            GapIntent.Observe -> values.observe().collect()

            is GapIntent.SetValue -> {
                values.set(intent.value)
                emit(Output.Partial(GapPartial.ValueSet(intent.value)))
            }

            GapIntent.OfferUndo -> {
                // The tick goes first, so that it is in the effect channel once the offer is in State.
                emit(Output.Effect(GapEffect.Tick))
                emit(Output.Partial(GapPartial.UndoOffered))
            }

            GapIntent.SendTick -> emit(Output.Effect(GapEffect.Tick))

            GapIntent.AcknowledgeUndo -> emit(Output.Partial(GapPartial.UndoAcknowledged))
        }
    }

    override fun failureOutput(intent: GapIntent, failure: Throwable): Output<GapPartial, GapEffect> =
        Output.Partial(GapPartial.ProcessorFailed)
}

/** Gap 5: how each of the demo's intents runs, declared for every one (MVI-12). */
internal fun gapPolicy(intent: GapIntent): IntentPolicy = when (intent) {
    // A second subscription would duplicate the first.
    GapIntent.Observe -> IntentPolicy.Once(OBSERVE_KEY)

    // Conflicting writes to one value: the last one submitted wins.
    is GapIntent.SetValue -> IntentPolicy.Ordered(VALUE_KEY)

    GapIntent.Start,
    GapIntent.ThrowInProcessor,
    GapIntent.CheckStillWorking,
    GapIntent.Count,
    GapIntent.ThrowInReducer,
    is GapIntent.SaveForm,
    is GapIntent.EditForm,
    GapIntent.Write,
    GapIntent.OfferUndo,
    GapIntent.AcknowledgeUndo,
    GapIntent.SendTick,
    -> IntentPolicy.Concurrent
}
