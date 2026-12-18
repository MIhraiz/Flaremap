package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ROW = "metric-row"
private const val LINE = "Scale 0 to 10 · lower is better"

/** A row 2.5 times as tall as the 64dp row. */
private val TALL = 160.dp

/** The illness editor's metric row (illness-profiles design, `HANDOFF.md` sections 2 and 8; 04-a5, A11Y-03). */
@OptIn(ExperimentalTestApi::class)
class MetricRowTest {
    @Test
    fun aTapOpensTheMetricAndTheSwitchIsItsOwnNamedControl() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            Themed {
                AppMetricRows {
                    AppMetricRow(content("Itch", required = true), actions("Itch", calls), Modifier.testTag(ROW))
                }
            }
        }

        onNodeWithText("Itch").assertExists()
        onNodeWithText(LINE).assertExists()
        val switch = onNodeWithTag(METRIC_ROW_SWITCH_TAG, useUnmergedTree = true).assertIsOn()
        val spoken = switch.fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        assertEquals(listOf("Itch required"), spoken)
        switch.performClick()
        onNodeWithTag(ROW).performClick()

        assertEquals(listOf("required false", "click"), calls)
    }

    @Test
    fun theHandleIsNamedAndOffersOnlyTheMovesThatApply() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            Themed {
                AppMetricRows {
                    AppMetricRow(content("Itch"), actions("Itch", calls, canMoveUp = false))
                    AppMetricRow(content("Rash"), actions("Rash", calls, canMoveDown = false))
                }
            }
        }

        val first = onNodeWithContentDescription("Reorder Itch").fetchSemanticsNode()
        val second = onNodeWithContentDescription("Reorder Rash").fetchSemanticsNode()
        val firstActions = first.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        val secondActions = second.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals(listOf("Move down"), firstActions.map { it.label })
        assertEquals(listOf("Move up"), secondActions.map { it.label })
        firstActions.single().action()
        secondActions.single().action()

        assertEquals(listOf("Itch down", "Rash up"), calls)
    }

    @Test
    fun theArrowKeysMoveTheRowWhileItsHandleHasFocus() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent { Themed { AppMetricRows { AppMetricRow(content("Itch"), actions("Itch", calls)) } } }

        val handle = onNodeWithContentDescription("Reorder Itch")
        handle.requestFocus().assertIsFocused()
        handle.performKeyInput { pressKey(Key.DirectionDown) }
        handle.performKeyInput { pressKey(Key.DirectionUp) }
        handle.performKeyInput { pressKey(Key.DirectionLeft) }

        assertEquals(listOf("Itch down", "Itch up"), calls)
    }

    @Test
    fun anArrowKeyWithNoMoveThatWayDoesNothing() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            Themed { AppMetricRows { AppMetricRow(content("Itch"), actions("Itch", calls, canMoveUp = false)) } }
        }

        val handle = onNodeWithContentDescription("Reorder Itch")
        handle.requestFocus()
        handle.performKeyInput { pressKey(Key.DirectionUp) }

        assertEquals(emptyList(), calls)
    }

    @Test
    fun draggingTheHandleMovesTheRowOnePlaceForEachRowPassedAfterTheFirstHalf() = runComposeUiTest {
        val order = dragged(rows = 2.5f)

        assertEquals(listOf("B", "C", "A"), order())
    }

    @Test
    fun aDragOfAboutOneRowMovesTheRowOnce() = runComposeUiTest {
        val order = dragged(rows = 1.6f)

        assertEquals(listOf("B", "A", "C"), order())
    }

    /**
     * Three rows A, B and C, B 2.5 times as tall with [tallB], with A's handle dragged down [rows] of A's heights;
     * gives the order after.
     */
    private fun ComposeUiTest.dragged(rows: Float, tallB: Boolean = false): () -> List<String> {
        var order by mutableStateOf(listOf("A", "B", "C"))
        setContent {
            Themed {
                AppMetricRows {
                    order.forEachIndexed { index, name ->
                        key(name) {
                            AppMetricRow(
                                content(name),
                                AppMetricRowActions(
                                    handleLabel = "Reorder $name",
                                    onMoveUp = if (index > 0) ({ order = order.moved(index, index - 1) }) else null,
                                    onMoveDown = if (index < order.lastIndex) {
                                        { order = order.moved(index, index + 1) }
                                    } else {
                                        null
                                    },
                                    onClick = {},
                                    onRequiredChange = {},
                                ),
                                Modifier.testTag("row-$name").heightIn(min = if (tallB && name == "B") TALL else 0.dp),
                            )
                        }
                    }
                }
            }
        }
        val rowHeight = onNodeWithTag("row-A").getBoundsInRoot().height.value

        onNodeWithContentDescription("Reorder A").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + rowHeight * density * rows)
        }
        return { order }
    }

    @Test
    fun aRowMovesPastATallerRowAtItsHalfAndStaysUnderTheFinger() = runComposeUiTest {
        // 2.2 of A's own height: past half of B, which is 2.5 times as tall, but not past half of C after it.
        val order = dragged(rows = 2.2f, tallB = true)

        assertEquals(listOf("B", "A", "C"), order())
    }

    @Test
    fun aRowDoesNotMovePastATallerRowBeforeItsHalf() = runComposeUiTest {
        // A's own height: past half of A, but not half of B.
        val order = dragged(rows = 1f, tallB = true)

        assertEquals(listOf("A", "B", "C"), order())
    }

    @Test
    fun aDragAsksForOneMoveUntilTheRowIsPlacedAgain() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            Themed { AppMetricRows { AppMetricRow(content("Itch"), actions("Itch", calls), Modifier.testTag(ROW)) } }
        }
        val rowHeight = onNodeWithTag(ROW).getBoundsInRoot().height.value

        // The move is asked for but the row is never placed elsewhere: a longer drag asks for nothing more.
        onNodeWithContentDescription("Reorder Itch").performTouchInput {
            swipeDown(startY = centerY, endY = centerY + rowHeight * density * 3f)
        }

        assertEquals(listOf("Itch down"), calls)
    }

    @Test
    fun aDisabledRowOffersNoMoveAndNoSwitch() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            Themed { AppMetricRows { AppMetricRow(content("Itch"), actions("Itch", calls), enabled = false) } }
        }

        val handle = onNodeWithContentDescription("Reorder Itch").fetchSemanticsNode()
        assertEquals(null, handle.config.getOrNull(SemanticsActions.CustomActions))
        onNodeWithTag(METRIC_ROW_SWITCH_TAG, useUnmergedTree = true).assertIsNotEnabled().assertIsOff()
        onNodeWithContentDescription("Reorder Itch").performKeyInput { pressKey(Key.DirectionDown) }

        assertEquals(emptyList(), calls)
    }

    @Test
    fun theRowIsAtLeast64HighAnd52AtCompactAndTheHandleTargetIs48And40() = runComposeUiTest {
        var compact by mutableStateOf(false)
        setContent {
            Themed(appDensity = if (compact) AppDensity.Compact else AppDensity.Default) {
                AppMetricRows { AppMetricRow(content("Itch"), actions("Itch", mutableListOf()), Modifier.testTag(ROW)) }
            }
        }

        assertTrue(onNodeWithTag(ROW).getBoundsInRoot().height.value >= 64f)
        assertEquals(48f, onNodeWithContentDescription("Reorder Itch").getBoundsInRoot().height.value)
        onNodeWithTag(METRIC_ROW_SWITCH_TAG, useUnmergedTree = true).assertIsEnabled()
        compact = true
        waitForIdle()
        assertTrue(onNodeWithTag(ROW).getBoundsInRoot().height.value >= 52f)
        assertEquals(40f, onNodeWithContentDescription("Reorder Itch").getBoundsInRoot().height.value)
    }

    private fun content(title: String, required: Boolean = false) =
        AppMetricRowContent(title, LINE, AppIcons.Scale, "$title required", required)

    private fun actions(
        title: String,
        calls: MutableList<String>,
        canMoveUp: Boolean = true,
        canMoveDown: Boolean = true,
    ) = AppMetricRowActions(
        handleLabel = "Reorder $title",
        onMoveUp = if (canMoveUp) ({ calls += "$title up" }) else null,
        onMoveDown = if (canMoveDown) ({ calls += "$title down" }) else null,
        onClick = { calls += "click" },
        onRequiredChange = { calls += "required $it" },
    )
}

private fun List<String>.moved(from: Int, to: Int): List<String> = toMutableList().apply { add(to, removeAt(from)) }
