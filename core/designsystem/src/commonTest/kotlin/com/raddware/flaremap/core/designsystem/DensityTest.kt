package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

/** The density profile: type, spacing and target (`DESIGN_SYSTEM.md` 6.1; desktop density review c1; A11Y-01). */
class DensityTest {
    @Test
    fun eachDensityGivesItsTypeScaleAndMinimumTargetToOursAndMaterials() {
        val expected = mapOf(
            null to Profile(AppDensity.Default, 16.sp, 16.sp, 48.dp, AppThemeSpec.spacing),
            AppDensity.Default to Profile(AppDensity.Default, 16.sp, 16.sp, 48.dp, AppThemeSpec.spacing),
            AppDensity.Compact to Profile(AppDensity.Compact, 14.sp, 14.sp, 40.dp, AppThemeSpec.compactSpacing),
        )
        for ((given, profile) in expected) {
            runComposeUiTest {
                var seen: Profile? = null
                setContent {
                    val content: @Composable () -> Unit = {
                        seen = Profile(
                            AppTheme.density,
                            AppTheme.typography.titleMedium.fontSize,
                            MaterialTheme.typography.titleMedium.fontSize,
                            LocalMinimumInteractiveComponentSize.current,
                            AppTheme.spacing,
                        )
                    }
                    if (given == null) {
                        AppTheme(darkTheme = false, content = content)
                    } else {
                        AppTheme(darkTheme = false, density = given, content = content)
                    }
                }
                waitForIdle()

                assertEquals(profile, seen, "given $given")
            }
        }
    }

    private data class Profile(
        val density: AppDensity,
        val ours: TextUnit,
        val material: TextUnit,
        val target: Dp,
        val spacing: AppSpacing,
    )
}
