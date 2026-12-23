package com.raddware.flaremap

import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.logging.CrashReports
import com.raddware.flaremap.core.mvi.IntentPolicy
import com.raddware.flaremap.core.mvi.Output
import com.raddware.flaremap.core.mvi.Processor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val CHECK_KEY = "check"
private const val ANSWER_KEY = "answer"

/**
 * Asks for the pending crash record and carries out the answer; it never writes State (MVI-07). [openReport] opens
 * Logs and reports with its preview, and [messages] tells a record that could not be deleted.
 */
internal class CrashOfferProcessor(
    private val crashes: CrashReports,
    private val openReport: () -> Unit,
    private val messages: ShellMessages,
) : Processor<CrashOfferIntent, CrashOfferState, CrashOfferPartial, Nothing> {
    override fun process(
        intent: CrashOfferIntent,
        state: () -> CrashOfferState,
    ): Flow<Output<CrashOfferPartial, Nothing>> = flow {
        when (intent) {
            // An unreadable record is not offered; the logging module has logged why.
            CrashOfferIntent.Check -> if ((crashes.pending() as? Outcome.Success)?.value != null) {
                emit(Output.Partial(CrashOfferPartial.Offered))
            }

            CrashOfferIntent.ViewReport -> {
                emit(Output.Partial(CrashOfferPartial.Answered))
                openReport()
            }

            CrashOfferIntent.Dismiss -> {
                emit(Output.Partial(CrashOfferPartial.Answered))
                if (crashes.dismiss() is Outcome.Failure) messages.show(ShellMessage.CrashRecordNotDeleted)
            }

            CrashOfferIntent.Close -> emit(Output.Partial(CrashOfferPartial.Answered))
        }
    }
}

/** How each intent runs (MVI-12): the record is asked for once per run, and the offer is answered once. */
internal fun crashOfferPolicy(intent: CrashOfferIntent): IntentPolicy = when (intent) {
    CrashOfferIntent.Check -> IntentPolicy.Once(CHECK_KEY)
    CrashOfferIntent.ViewReport, CrashOfferIntent.Dismiss, CrashOfferIntent.Close -> IntentPolicy.Once(ANSWER_KEY)
}
