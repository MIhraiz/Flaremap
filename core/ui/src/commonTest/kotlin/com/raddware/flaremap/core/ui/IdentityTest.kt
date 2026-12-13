package com.raddware.flaremap.core.ui

import androidx.compose.ui.test.v2.runComposeUiTest
import com.raddware.flaremap.core.designsystem.AccentColors
import com.raddware.flaremap.core.designsystem.AppIdentity
import com.raddware.flaremap.core.designsystem.AppIdentityShape
import com.raddware.flaremap.core.designsystem.AppTheme
import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.core.model.Accent
import com.raddware.flaremap.core.model.IdentityShape
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each stored accent and shape becomes its own design-system value, in each theme. */
class IdentityTest {
    @Test
    fun eachShapeIsItsOwnOutline() {
        assertEquals(
            listOf(AppIdentityShape.Square, AppIdentityShape.Arch, AppIdentityShape.Pill, AppIdentityShape.Diamond),
            IdentityShape.entries.map { it.toAppIdentityShape() },
        )
    }

    @Test
    fun eachAccentIsItsOwnColoursInEachTheme() = runComposeUiTest {
        val expected = mutableMapOf<Boolean, List<AccentColors>>()
        val mapped = mutableMapOf<Boolean, List<AccentColors>>()
        setContent {
            for (dark in listOf(false, true)) {
                AppTheme(darkTheme = dark, language = AppLanguage.English) {
                    val accents = AppTheme.accents
                    expected[dark] = listOf(
                        accents.terracotta,
                        accents.olive,
                        accents.violet,
                        accents.blue,
                        accents.rose,
                        accents.mustard,
                        accents.seaGreen,
                    )
                    mapped[dark] = Accent.entries.map { it.colors() }
                }
            }
        }
        waitForIdle()

        for (dark in listOf(false, true)) {
            val colours = mapped.getValue(dark)
            assertEquals(expected.getValue(dark), colours, "dark = $dark")
            assertEquals(Accent.entries.size, colours.toSet().size, "distinct colours, dark = $dark")
        }
    }

    @Test
    fun anIdentityHasTheNameAndTheMappedAccentAndShape() = runComposeUiTest {
        val identities = mutableMapOf<Boolean, Pair<AppIdentity, AppIdentity>>()
        setContent {
            for (dark in listOf(false, true)) {
                AppTheme(darkTheme = dark, language = AppLanguage.English) {
                    identities[dark] = identityOf("Sam", Accent.Rose, IdentityShape.Arch) to
                        AppIdentity("Sam", AppTheme.accents.rose, AppIdentityShape.Arch)
                }
            }
        }
        waitForIdle()

        assertEquals(setOf(false, true), identities.keys)
        identities.forEach { (dark, pair) -> assertEquals(pair.second, pair.first, "dark = $dark") }
    }
}
