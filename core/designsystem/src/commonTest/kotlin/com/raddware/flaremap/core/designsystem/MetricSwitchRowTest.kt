package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ITCH = "Itch"
private val IsSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)

/** What the switch's state is read as, as onboarding gives it. */
private fun spoken(required: Boolean) = if (required) "Required" else "Not required"

private fun itch(required: Boolean) = AppMetricRowContent(
    title = ITCH,
    line = "Scale 0 to 10",
    typeIcon = AppIcons.Scale,
    requiredLabel = "Itch required in check-in",
    required = required,
)

/** A11Y-01, A11Y-03, UI-15 for the metric switch row of onboarding's metrics step. */
class MetricSwitchRowTest {
    @Test
    fun theWholeRowIsOneSwitch() = runComposeUiTest {
        var required by mutableStateOf(false)
        setContent {
            Themed {
                AppMetricSwitchRow(
                    itch(required),
                    onRequiredChange = { required = it },
                    stateDescription = spoken(required),
                )
            }
        }

        onNodeWithText(ITCH).assert(IsSwitch)
        assertEquals(
            ToggleableState.Off,
            onNodeWithText(ITCH).fetchSemanticsNode().config[SemanticsProperties.ToggleableState],
        )
        assertEquals(
            "Not required",
            onNodeWithText(ITCH).fetchSemanticsNode().config[SemanticsProperties.StateDescription],
        )
        onNodeWithText(ITCH).performClick()
        waitForIdle()

        assertTrue(required)
        assertEquals(
            ToggleableState.On,
            onNodeWithText(ITCH).fetchSemanticsNode().config[SemanticsProperties.ToggleableState],
        )
        // A11Y-03: the row says what is on.
        assertEquals("Required", onNodeWithText(ITCH).fetchSemanticsNode().config[SemanticsProperties.StateDescription])
    }

    @Test
    fun offItDoesNotChange() = runComposeUiTest {
        var changes = 0
        setContent { Themed { AppMetricSwitchRow(itch(true), { changes++ }, spoken(true), enabled = false) } }

        onNodeWithText(ITCH).performClick()
        waitForIdle()

        assertEquals(0, changes)
    }

    @Test
    fun itIs64HighAnd52AtCompactWithOneLineOfText() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) {
                AppMetricSwitchRow(itch(true), onRequiredChange = {}, stateDescription = spoken(true))
            }
        }

        assertTrue(onNodeWithText(ITCH).getUnclippedBoundsInRoot().let { it.bottom - it.top } == 64.dp)
        density = AppDensity.Compact
        waitForIdle()
        assertTrue(onNodeWithText(ITCH).getUnclippedBoundsInRoot().let { it.bottom - it.top } == 52.dp)
    }
}
