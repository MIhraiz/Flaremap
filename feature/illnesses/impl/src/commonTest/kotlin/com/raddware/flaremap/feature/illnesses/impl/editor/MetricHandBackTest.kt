package com.raddware.flaremap.feature.illnesses.impl.editor

import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.testing.SequentialIdGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val ITCH = MetricDetails(MetricType.Scale, "Itch", required = true, MetricDirection.Lower, unit = null)
private val SLEEP = MetricDetails(MetricType.Duration, "Sleep", required = false, MetricDirection.Higher, unit = null)

/** The draft hand-back between the illness editor and the metric editor (owner, 2026-12-18, S802; S807). */
class MetricHandBackTest {
    private val handBack = MetricHandBack(SequentialIdGenerator("key-"))

    @Test
    fun eachRequestAndEachEditorGetsAKeyNeverGivenBefore() {
        val editor = handBack.newEditor()
        val first = handBack.open(MetricRequest(editor, metricKey = null, details = null))
        val second = handBack.open(MetricRequest(editor, metricKey = null, details = null))

        assertEquals(3, setOf(editor, first, second).size)
    }

    @Test
    fun theMetricEditorReadsTheRequestItWasOpenedWith() {
        val request = MetricRequest("editor", metricKey = "m1", details = ITCH)

        val key = handBack.open(request)

        assertEquals(request, handBack.request(key))
    }

    @Test
    fun anUnknownRequestHasNothingAndTakesNoAnswer() = runTest {
        assertNull(handBack.request("unknown"))
        assertFalse(handBack.handBack("unknown", MetricAnswer.Edited(ITCH)))
        assertEquals(emptyList(), handBack.results("editor").first())
    }

    @Test
    fun anAnswerReachesOnlyTheEditorThatAsked() = runTest {
        val edit = handBack.open(MetricRequest("editor", metricKey = "m1", details = ITCH))
        val other = handBack.open(MetricRequest("other", metricKey = null, details = null))

        assertTrue(handBack.handBack(edit, MetricAnswer.Edited(ITCH.copy(name = "Itching"))))
        assertTrue(handBack.handBack(other, MetricAnswer.Edited(SLEEP)))

        assertEquals(
            listOf(MetricResult(edit, "m1", MetricAnswer.Edited(ITCH.copy(name = "Itching")))),
            handBack.results("editor").first(),
        )
        assertEquals(listOf(MetricResult(other, null, MetricAnswer.Edited(SLEEP))), handBack.results("other").first())
    }

    @Test
    fun aLaterAnswerToTheSameRequestReplacesTheOneNotYetTaken() = runTest {
        val key = handBack.open(MetricRequest("editor", metricKey = null, details = null))

        handBack.handBack(key, MetricAnswer.Edited(ITCH))
        handBack.handBack(key, MetricAnswer.Edited(SLEEP))

        assertEquals(listOf(MetricResult(key, null, MetricAnswer.Edited(SLEEP))), handBack.results("editor").first())
    }

    @Test
    fun aRemovalIsAnAnswerForItsMetric() = runTest {
        val key = handBack.open(MetricRequest("editor", metricKey = "m1", details = ITCH))

        assertTrue(handBack.handBack(key, MetricAnswer.Removed))

        assertEquals(listOf(MetricResult(key, "m1", MetricAnswer.Removed)), handBack.results("editor").first())
    }

    @Test
    fun aTakenAnswerIsGoneAndItsRequestTakesNoOther() = runTest {
        val key = handBack.open(MetricRequest("editor", metricKey = null, details = null))
        handBack.handBack(key, MetricAnswer.Edited(ITCH))

        handBack.consume(key)

        assertEquals(emptyList(), handBack.results("editor").first())
        assertNull(handBack.request(key))
        assertFalse(handBack.handBack(key, MetricAnswer.Edited(SLEEP)))
        assertEquals(emptyList(), handBack.results("editor").first())
    }

    @Test
    fun aClosedEditorsRequestsAndAnswersEndButAnothersStay() = runTest {
        val answered = handBack.open(MetricRequest("editor", metricKey = null, details = null))
        val waiting = handBack.open(MetricRequest("editor", metricKey = "m1", details = ITCH))
        val other = handBack.open(MetricRequest("other", metricKey = null, details = null))
        handBack.handBack(answered, MetricAnswer.Edited(ITCH))
        handBack.handBack(other, MetricAnswer.Edited(SLEEP))

        handBack.clear("editor")

        assertNull(handBack.request(answered))
        assertNull(handBack.request(waiting))
        assertFalse(handBack.handBack(waiting, MetricAnswer.Edited(ITCH)))
        assertEquals(emptyList(), handBack.results("editor").first())
        assertEquals(listOf(MetricResult(other, null, MetricAnswer.Edited(SLEEP))), handBack.results("other").first())
        assertNotEquals(null, handBack.request(other))
    }
}
