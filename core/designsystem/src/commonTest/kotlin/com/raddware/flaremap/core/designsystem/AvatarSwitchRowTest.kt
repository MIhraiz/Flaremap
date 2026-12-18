package com.raddware.flaremap.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val ROW = "avatar-switch-row"
private const val NAME = "Noor sample"
private const val MARK = "Hidden sample"
private val Identity = AppIdentity(NAME, LightAccents.rose, AppIdentityShape.Arch)

/** The switch row led by an avatar (follow-ups design, F3; S762; A11Y-03). */
class AvatarSwitchRowTest {
    @Test
    fun theRowIsOneSwitchReadAsTheNameThenTheMarkAndToggles() = runComposeUiTest {
        val changes = mutableListOf<Boolean>()
        setContent {
            Themed {
                AvatarAppSwitchRow(
                    Identity,
                    checked = true,
                    onCheckedChange = { changes += it },
                    modifier = Modifier.testTag(ROW),
                    options = AppSwitchRowOptions(mark = AppRowMark(AppIcons.Hidden, MARK)),
                )
            }
        }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOn()
            .assertIsEnabled()
            .assertTextEquals(NAME, MARK)
            .performClick()
        assertEquals(listOf(false), changes)
    }

    @Test
    fun aRowThatCannotBeChangedIsAnnouncedDisabledAndIgnoresTaps() = runComposeUiTest {
        val changes = mutableListOf<Boolean>()
        setContent {
            Themed {
                AvatarAppSwitchRow(
                    Identity,
                    checked = false,
                    onCheckedChange = { changes += it },
                    modifier = Modifier.testTag(ROW),
                    options = AppSwitchRowOptions(enabled = false),
                )
            }
        }

        onNodeWithTag(ROW)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOff()
            .assertIsNotEnabled()
            .performClick()
        assertEquals(emptyList(), changes)
    }
}
