package com.raddware.flaremap

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The save dialog's answers and the activity it belongs to, without the system's own screens (P7). */
@OptIn(ExperimentalCoroutinesApi::class)
class DocumentQuestionTest {
    private val unclaimed = mutableListOf<String>()
    private val question = DocumentQuestion<String, String>(unclaimed::add)

    /** The dialogs that were opened, as the activity and the file name. */
    private val opened = mutableListOf<Pair<String, String>>()

    @Test
    fun theAnswerReachesTheOneWhoAsked() = runTest {
        makeActivity("only")
        for ((given, expected) in listOf("doc" to DocumentAnswer.Chosen("doc"), null to DocumentAnswer.Closed)) {
            val asking = async { question.ask("a.zip") }
            runCurrent()

            question.answered(given)

            assertEquals(expected, asking.await())
        }
        assertEquals(emptyList(), unclaimed)
    }

    @Test
    fun withoutADialogNothingIsWaitedFor() = runTest {
        assertEquals(DocumentAnswer.NoDialog, question.ask("no activity.zip"))
        question.dialogMade("only") { false }
        assertEquals(DocumentAnswer.NoDialog, question.ask("no document screen.zip"))

        question.answered("late")

        assertEquals(listOf("late"), unclaimed)
    }

    @Test
    fun aDocumentNobodyAskedForIsHandedOver() {
        question.answered(null)
        assertEquals(emptyList(), unclaimed)

        question.answered("doc")
        assertEquals(listOf("doc"), unclaimed)
    }

    @Test
    fun aSecondQuestionWaitsForTheFirstAnswer() = runTest {
        makeActivity("only")
        val first = async { question.ask("1.zip") }
        val second = async { question.ask("2.zip") }
        runCurrent()
        assertEquals(listOf("only" to "1.zip"), opened)

        question.answered("one")
        runCurrent()
        question.answered("two")

        assertEquals(listOf("only" to "1.zip", "only" to "2.zip"), opened)
        assertEquals(DocumentAnswer.Chosen("one"), first.await())
        assertEquals(DocumentAnswer.Chosen("two"), second.await())
    }

    @Test
    fun aQuestionThatWaitedOpensTheDialogOfTheActivityMadeSince() = runTest {
        makeActivity("old")
        val first = async { question.ask("1.zip") }
        val second = async { question.ask("2.zip") }
        runCurrent()

        question.dialogGone("old", forGood = false)
        makeActivity("new")
        question.answered("one")
        runCurrent()
        question.answered("two")

        assertEquals(listOf("old" to "1.zip", "new" to "2.zip"), opened)
        assertEquals(DocumentAnswer.Chosen("one"), first.await())
        assertEquals(DocumentAnswer.Chosen("two"), second.await())
    }

    @Test
    fun anOlderActivityThatGoesLaterTakesNothingAway() = runTest {
        makeActivity("old")
        makeActivity("new")
        val asking = async { question.ask("a.zip") }
        runCurrent()

        question.dialogGone("old", forGood = true)
        question.answered("doc")

        assertEquals(DocumentAnswer.Chosen("doc"), asking.await())
        val next = async { question.ask("b.zip") }
        runCurrent()
        question.answered(null)
        assertEquals(DocumentAnswer.Closed, next.await())
        assertEquals(listOf("new" to "a.zip", "new" to "b.zip"), opened)
    }

    @Test
    fun anActivityClosedForGoodClosesItsQuestionAndOneMadeAgainDoesNot() = runTest {
        makeActivity("old")
        val asking = async { question.ask("a.zip") }
        runCurrent()

        question.dialogGone("old", forGood = false)
        runCurrent()
        assertEquals(false, asking.isCompleted)
        assertEquals(emptyList(), unclaimed)

        makeActivity("new")
        question.dialogGone("new", forGood = true)
        assertEquals(DocumentAnswer.Closed, asking.await())
        assertEquals(DocumentAnswer.NoDialog, question.ask("b.zip"))
    }

    @Test
    fun whenTheNewerOfTwoActivitiesClosesTheOlderOnesDialogIsUsed() = runTest {
        makeActivity("older")
        makeActivity("newer")
        question.dialogGone("newer", forGood = true)

        val asking = async { question.ask("a.zip") }
        runCurrent()
        question.answered("doc")

        assertEquals(DocumentAnswer.Chosen("doc"), asking.await())
        assertEquals(listOf("older" to "a.zip"), opened)
    }

    @Test
    fun aNewerActivityThatClosesLeavesTheOlderOnesQuestionOpen() = runTest {
        makeActivity("older")
        val asking = async { question.ask("a.zip") }
        runCurrent()
        makeActivity("newer")

        question.dialogGone("newer", forGood = true)
        question.answered("doc")

        assertEquals(DocumentAnswer.Chosen("doc"), asking.await())
        assertEquals(emptyList(), unclaimed)
    }

    @Test
    fun anOlderActivityClosedForGoodClosesItsOwnQuestion() = runTest {
        makeActivity("older")
        val asking = async { question.ask("a.zip") }
        runCurrent()
        makeActivity("newer")

        question.dialogGone("older", forGood = true)
        runCurrent()
        assertEquals(true, asking.isCompleted)
        assertEquals(DocumentAnswer.Closed, asking.await())

        val next = async { question.ask("b.zip") }
        runCurrent()
        question.answered("doc")
        assertEquals(DocumentAnswer.Chosen("doc"), next.await())
        assertEquals(listOf("older" to "a.zip", "newer" to "b.zip"), opened)
    }

    private fun makeActivity(name: String) = question.dialogMade(name) { file -> opened.add(name to file) }
}
