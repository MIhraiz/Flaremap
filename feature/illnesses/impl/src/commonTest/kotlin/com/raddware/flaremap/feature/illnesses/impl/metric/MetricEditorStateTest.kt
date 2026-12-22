package com.raddware.flaremap.feature.illnesses.impl.metric

import com.raddware.flaremap.core.data.illnesses.MetricDetails
import com.raddware.flaremap.core.data.illnesses.MetricDirection
import com.raddware.flaremap.core.data.illnesses.MetricType
import com.raddware.flaremap.core.mvi.ScreenPhase
import com.raddware.flaremap.core.navigation.EditorDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private val PUFFS = MetricDetails(MetricType.Count, "Inhaler", required = true, MetricDirection.Lower, unit = "puffs")
private val PUFFS_FORM = MetricForm(MetricType.Count, "Inhaler", unit = "puffs")

/** What the metric editor's State works out for its screen and its Processor. */
class MetricEditorStateTest {
    private val editing =
        MetricEditorState(phase = ScreenPhase.Content(), form = PUFFS_FORM, loaded = PUFFS_FORM, stored = PUFFS)

    /** Owner, 2026-12-19 (S853). */
    @Test
    fun aNewMetricStartsAsARequiredScaleWhereLowerIsBetter() {
        assertEquals(
            MetricDetails(MetricType.Scale, "", required = true, MetricDirection.Lower, unit = null),
            MetricForm().details,
        )
    }

    /** Direction only for scale, count and duration; a unit only for a count (Q7). */
    @Test
    fun onlyATypeThatHasThemGivesADirectionOrAUnit() {
        for (type in MetricType.entries) {
            val details = PUFFS_FORM.copy(type = type, direction = MetricDirection.Higher).details
            val directed = type in listOf(MetricType.Scale, MetricType.Count, MetricType.Duration)

            assertEquals(if (directed) MetricDirection.Higher else MetricDirection.None, details.direction, "$type")
            assertEquals(if (type == MetricType.Count) "puffs" else null, details.unit, "$type")
        }
    }

    @Test
    fun aHiddenDirectionOrUnitIsNoChangeAndAShownOneIs() {
        val photo = MetricForm(MetricType.Photo, "Rash")
        val shown = editing.copy(form = photo, loaded = photo, stored = null)

        assertEquals(false, shown.isChanged)
        assertEquals(false, shown.copy(form = photo.copy(unit = "x", direction = MetricDirection.Higher)).isChanged)
        assertEquals(true, editing.copy(form = PUFFS_FORM.copy(unit = "doses")).isChanged)
        assertEquals(true, editing.copy(form = PUFFS_FORM.copy(direction = MetricDirection.Higher)).isChanged)
        assertEquals(true, editing.copy(form = PUFFS_FORM.copy(name = "Puffs")).isChanged)
        assertEquals(true, editing.copy(form = PUFFS_FORM.copy(required = false)).isChanged)
    }

    /** Owner, 2026-12-19 (S852): only a change that retires a stored metric has a line. */
    @Test
    fun earlierEntriesKeepTheirTypeOrTheirUnitOnlyWhenAStoredMetricIsReplaced() {
        fun keep(form: MetricForm) = earlierEntriesKeep(PUFFS, form.details)

        assertNull(keep(PUFFS_FORM))
        assertNull(keep(PUFFS_FORM.copy(name = "", required = false, direction = MetricDirection.Higher)))
        assertNull(keep(PUFFS_FORM.copy(unit = " puffs ")))
        assertEquals(EarlierEntriesKeep.Unit, keep(PUFFS_FORM.copy(unit = "doses")))
        assertEquals(EarlierEntriesKeep.Unit, keep(PUFFS_FORM.copy(unit = "")))
        assertEquals(EarlierEntriesKeep.Type, keep(PUFFS_FORM.copy(type = MetricType.Scale)))
        assertNull(earlierEntriesKeep(stored = null, PUFFS_FORM.copy(type = MetricType.Scale).details))
    }

    @Test
    fun theAnswerIsTheMetricAsStoredAndNoneForABlankOrTakenName() {
        val named = editing.copy(form = PUFFS_FORM.copy(name = " Inhaler "), otherNames = listOf("Itch"))

        assertEquals(PUFFS, assertNotNull(named.answer))
        assertNull(named.copy(form = PUFFS_FORM.copy(name = "  ")).answer)
        assertNull(named.copy(form = PUFFS_FORM.copy(name = " itch")).answer)
        assertEquals(true, named.copy(form = PUFFS_FORM.copy(name = " itch")).isNameTaken)
        assertEquals(false, named.isNameTaken)
    }

    @Test
    fun aBackAsksOnlyWhenSomethingWouldBeLost() {
        val changed = editing.copy(form = PUFFS_FORM.copy(name = "Puffs"))

        assertEquals(MetricEditorBack.Leave, editing.backAction(pendingInput = false))
        assertEquals(MetricEditorBack.Ask, editing.backAction(pendingInput = true))
        assertEquals(MetricEditorBack.Ask, changed.backAction(pendingInput = false))
        assertEquals(MetricEditorBack.Leave, changed.copy(finished = true).backAction(pendingInput = true))
        val lost = changed.copy(question = MetricEditorQuestion.RequestLost)
        assertEquals(MetricEditorBack.Leave, lost.backAction(pendingInput = true))
        assertEquals(MetricEditorBack.Leave, MetricEditorState().backAction(pendingInput = true))
    }

    /** What the app is told is what a back would do, the reported typing counting (owner, 2026-12-22, S994). */
    @Test
    fun whatItHasToLoseIsWhatItsBackWouldDo() {
        val changed = editing.copy(form = PUFFS_FORM.copy(name = "Puffs"))
        val states = listOf(
            editing,
            editing.copy(hasPendingInput = true),
            changed,
            changed.copy(finished = true, hasPendingInput = true),
            changed.copy(question = MetricEditorQuestion.RequestLost),
            MetricEditorState(hasPendingInput = true),
        )
        for (state in states) {
            val expected = when (state.backAction(state.hasPendingInput)) {
                MetricEditorBack.Leave -> EditorDraft.Unchanged
                MetricEditorBack.Ask -> EditorDraft.Changed
            }
            assertEquals(expected, state.draft, "$state")
        }
        assertEquals(
            listOf(false, true, true, false, false, false),
            states.map { it.draft == EditorDraft.Changed },
        )
    }
}
