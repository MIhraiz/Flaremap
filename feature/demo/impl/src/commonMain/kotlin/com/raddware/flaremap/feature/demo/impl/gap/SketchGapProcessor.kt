package com.raddware.flaremap.feature.demo.impl.gap

import com.raddware.flaremap.feature.demo.impl.sketch.Output
import com.raddware.flaremap.feature.demo.impl.sketch.Processor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow

/** The demo's Processor written against the sketch's contract: it sees only the intent (gap 3). */
internal class SketchGapProcessor(
    private val drafts: DemoDraftRepository,
    private val writes: DemoWriteRepository,
    private val values: DemoValueRepository,
) : Processor<GapIntent, GapPartial, GapEffect> {
    override fun process(intent: GapIntent): Flow<Output<GapPartial, GapEffect>> = flow {
        when (intent) {
            GapIntent.Start -> emit(Output.Partial(GapPartial.Started))

            GapIntent.ThrowInProcessor -> error("The demo's Processor throws here (gap 1)")

            GapIntent.CheckStillWorking -> emit(Output.Partial(GapPartial.StillWorking))

            GapIntent.Count -> emit(Output.Partial(GapPartial.Counted))

            GapIntent.ThrowInReducer -> emit(Output.Partial(GapPartial.Unreducible))

            is GapIntent.SaveForm -> {
                drafts.open()
                // All the sketch can save: the form as it was when the intent was made.
                emit(Output.Partial(GapPartial.FormSaved(intent.snapshot)))
            }

            is GapIntent.EditForm -> emit(Output.Partial(GapPartial.FormEdited(intent.text)))

            GapIntent.Write -> writes.write()

            GapIntent.Observe -> values.observe().collect()

            is GapIntent.SetValue -> {
                values.set(intent.value)
                emit(Output.Partial(GapPartial.ValueSet(intent.value)))
            }

            GapIntent.OfferUndo -> {
                emit(Output.Effect(GapEffect.UndoOffer))
                emit(Output.Effect(GapEffect.Tick))
                emit(Output.Partial(GapPartial.OfferSent))
            }

            // The offer was an effect, so there is nothing in State to clear.
            GapIntent.SendTick -> emit(Output.Effect(GapEffect.Tick))

            GapIntent.AcknowledgeUndo -> Unit
        }
    }
}
