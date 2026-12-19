package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.common.IdGenerator
import com.raddware.flaremap.core.data.illnesses.MetricDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Single

/**
 * What the illness editor [editorKey] asks the metric editor: to edit its draft metric [metricKey] with [details], or
 * to make a new one when both are `null`. [stored] is that metric as the database has it, `null` when it was never
 * saved, so the metric editor can say what earlier entries keep (owner, 2026-12-19, S852); [otherNames] are the names
 * of the draft's other metrics, which it refuses (owner, 2026-12-19, S856).
 */
internal data class MetricRequest(
    val editorKey: String,
    val metricKey: String?,
    val details: MetricDetails?,
    val stored: MetricDetails? = null,
    val otherNames: List<String> = emptyList(),
)

/** What the metric editor answers for a draft metric. */
internal sealed interface MetricAnswer {
    /** The metric is now [details]. */
    data class Edited(val details: MetricDetails) : MetricAnswer

    /** The metric leaves the draft; saving the illness then retires it, if it was stored (owner, 2026-12-19, S851). */
    data object Removed : MetricAnswer
}

/**
 * The metric editor's [answer] to the request [requestKey], for the draft metric [metricKey], or for a new one when it
 * is `null`, which then takes [requestKey] as its key.
 */
internal data class MetricResult(val requestKey: String, val metricKey: String?, val answer: MetricAnswer)

/**
 * How the illness editor and the metric editor pass a draft metric both ways without saving it (owner, 2026-12-18,
 * S802; S807). The illness editor [open]s a request and opens the metric editor with its key; the metric editor reads
 * it with [request] and answers with [handBack]; the illness editor takes the answers from [results] and [consume]s
 * each. Both screens are in this feature, so the holder is too, and it lives as long as the app: the illness editor
 * [clear]s its own requests when it is closed. It is kept in memory only, so a request does not outlive the process
 * (`UNVERIFIED.md`).
 */
@Single
internal class MetricHandBack(private val ids: IdGenerator) {
    /** The open requests and their answers not yet taken, in one value, so each change to both is one update. */
    private val held = MutableStateFlow(Held())

    /** A key for a new illness editor, never given before. */
    fun newEditor(): String = ids.next()

    /** Records [request] and gives its key, never given before. */
    fun open(request: MetricRequest): String = ids.next().also { key ->
        held.update { it.copy(requests = it.requests + (key to request)) }
    }

    /** The request [requestKey], or `null` when it is unknown, answered already or its editor has closed. */
    fun request(requestKey: String): MetricRequest? = held.value.requests[requestKey]

    /**
     * Hands [answer] back for the request [requestKey]; a later answer to the same request replaces an earlier one
     * not yet taken. Whether the request is still open: `false` once its editor has closed or taken the answer. The
     * check and the answer are one update, so an answer is never kept for a request that has just ended.
     */
    fun handBack(requestKey: String, answer: MetricAnswer): Boolean {
        var open = false
        held.update { current ->
            open = requestKey in current.requests
            if (open) current.copy(answers = current.answers + (requestKey to answer)) else current
        }
        return open
    }

    /** The answers to [editorKey]'s requests not yet taken, now and each time they change. */
    fun results(editorKey: String): Flow<List<MetricResult>> = held.map { current ->
        current.answers.mapNotNull { (requestKey, answer) ->
            current.requests[requestKey]
                ?.takeIf { it.editorKey == editorKey }
                ?.let { MetricResult(requestKey, it.metricKey, answer) }
        }
    }.distinctUntilChanged()

    /** Takes the answer to [requestKey]: the request and its answer are gone, so the answer is applied only once. */
    fun consume(requestKey: String) {
        held.update { Held(it.requests - requestKey, it.answers - requestKey) }
    }

    /** Ends every request of the editor [editorKey] and drops their answers: it has closed. */
    fun clear(editorKey: String) {
        held.update { current ->
            val ended = current.requests.filterValues { it.editorKey == editorKey }.keys
            Held(current.requests - ended, current.answers - ended)
        }
    }

    /** The open requests by key, and the answers by request key, each to an open request. */
    private data class Held(
        val requests: Map<String, MetricRequest> = emptyMap(),
        val answers: Map<String, MetricAnswer> = emptyMap(),
    )
}
