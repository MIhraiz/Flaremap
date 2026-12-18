package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.height
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val ROW = "settings-row"
private const val TITLE = "Appearance sample"
private const val VALUE = "System sample"
private const val LINE = "Line sample"

/** The settings list row and the switch row (settings design, `HANDOFF.md` part 2; A11Y-03, UI-15). */
class SettingsRowTest {
    @Test
    fun aListRowIsOneButtonWithItsTitleItsValueAndTheForwardIcon() = runComposeUiTest {
        var clicks = 0
        setContent {
            Themed {
                IconAppListRow(
                    AppSettingsRowContent(TITLE, AppIcons.Theme, VALUE),
                    onClick = { clicks++ },
                    modifier = Modifier.testTag(ROW),
                )
            }
        }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        onNodeWithText(TITLE).assertExists()
        onNodeWithText(VALUE).assertExists()
        onNodeWithTag(FORWARD_TAG, useUnmergedTree = true).assertExists()
        onNodeWithTag(SETTINGS_DISC_TAG, useUnmergedTree = true).assertExists()
        assertEquals(1, clicks)
    }

    @Test
    fun aRowWithoutAValueShowsNoValueText() = runComposeUiTest {
        setContent {
            Themed { IconAppListRow(AppSettingsRowContent(TITLE, AppIcons.Info), onClick = {}) }
        }

        onNodeWithText(TITLE).assertExists()
        onNodeWithText(VALUE).assertDoesNotExist()
    }

    @Test
    fun aSwitchRowIsOneSwitchThatTogglesOnATapAnywhereOnTheRow() = runComposeUiTest {
        val changes = mutableListOf<Boolean>()
        setContent {
            Themed {
                IconAppSwitchRow(
                    AppIcons.Haptics,
                    TITLE,
                    checked = false,
                    onCheckedChange = { changes += it },
                    modifier = Modifier.testTag(ROW),
                )
            }
        }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOff()
            .performClick()
        assertEquals(listOf(true), changes)
    }

    @Test
    fun aSwitchRowShowsItsOnState() = runComposeUiTest {
        setContent {
            Themed {
                IconAppSwitchRow(AppIcons.Haptics, TITLE, checked = true, onCheckedChange = {}, Modifier.testTag(ROW))
            }
        }

        onNodeWithTag(ROW).assertIsOn()
    }

    @Test
    fun aSwitchRowWithALineReadsTheLabelThenTheLine() = runComposeUiTest {
        setContent {
            Themed {
                IconAppSwitchRow(
                    AppSwitchRowContent(TITLE, AppIcons.Lock, LINE),
                    checked = true,
                    onCheckedChange = {},
                    modifier = Modifier.testTag(ROW),
                )
            }
        }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOn()
            .assertTextEquals(TITLE, LINE)
    }

    @Test
    fun theDiscIsSmallerAtCompactDensity() = runComposeUiTest {
        var density by mutableStateOf(AppDensity.Default)
        setContent {
            Themed(appDensity = density) { IconAppListRow(AppSettingsRowContent(TITLE, AppIcons.Theme), onClick = {}) }
        }
        waitForIdle()
        val standard = onNodeWithTag(SETTINGS_DISC_TAG, useUnmergedTree = true).getBoundsInRoot().height

        density = AppDensity.Compact
        waitForIdle()
        val compact = onNodeWithTag(SETTINGS_DISC_TAG, useUnmergedTree = true).getBoundsInRoot().height

        assertTrue(compact < standard, "Compact $compact against $standard")
    }
}
