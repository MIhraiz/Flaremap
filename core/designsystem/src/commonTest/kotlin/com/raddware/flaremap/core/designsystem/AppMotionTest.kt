package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val START = 0f
private const val END = 100f
private const val FRAMES = 3

/** A11Y-06: reduced motion removes spatial movement and keeps cross-fades. */
class AppMotionTest {
    @Test
    fun fullMotionUsesExpressiveSpringsForSpaceAndTheStandardSchemeForColour() {
        val motion = AppMotion.Full

        assertFalse(motion.isReduced)
        assertEquals(MotionScheme.expressive().defaultSpatialSpec<Float>(), motion.spatial<Float>())
        assertEquals(MotionScheme.expressive().fastSpatialSpec<Float>(), motion.spatial<Float>(MotionSpeed.Fast))
        assertEquals(MotionScheme.expressive().slowSpatialSpec<Float>(), motion.spatial<Float>(MotionSpeed.Slow))
        assertStandardEffects(motion)
    }

    @Test
    fun reducedMotionJumpsSpatialMovementAndKeepsTheStandardColourChange() {
        val motion = AppMotion.Reduced

        assertTrue(motion.isReduced)
        MotionSpeed.entries.forEach { assertIs<SnapSpec<Float>>(motion.spatial<Float>(it)) }
        assertStandardEffects(motion)
    }

    @Test
    fun theThemeGivesItsMotionToMaterialComponents() = runComposeUiTest {
        val seen = mutableMapOf<Boolean, Pair<AppMotion, FiniteAnimationSpec<Float>>>()
        setContent {
            for (reduced in listOf(false, true)) {
                AppTheme(reducedMotion = reduced) {
                    seen[reduced] = AppTheme.motion to MaterialTheme.motionScheme.defaultSpatialSpec()
                }
            }
        }
        waitForIdle()

        assertSame(AppMotion.Full, seen.getValue(false).first)
        assertEquals(MotionScheme.expressive().defaultSpatialSpec<Float>(), seen.getValue(false).second)
        assertSame(AppMotion.Reduced, seen.getValue(true).first)
        assertIs<SnapSpec<Float>>(seen.getValue(true).second)
    }

    @Test
    fun withFullMotionASpatialAnimationIsStillMovingAfterAFewFrames() {
        val value = valueAfterFrames(reducedMotion = false) { spatial() }

        assertTrue(value > START && value < END, "value $value")
    }

    @Test
    fun withReducedMotionASpatialAnimationIsAtItsEndAtOnce() {
        assertEquals(END, valueAfterFrames(reducedMotion = true) { spatial() })
    }

    @Test
    fun withReducedMotionAColourOrOpacityAnimationStillAnimates() {
        val value = valueAfterFrames(reducedMotion = true) { effects() }

        assertTrue(value > START && value < END, "value $value")
    }

    private fun assertStandardEffects(motion: AppMotion) {
        val standard = MotionScheme.standard()
        assertEquals(standard.defaultEffectsSpec<Float>(), motion.effects<Float>())
        assertEquals(standard.fastEffectsSpec<Float>(), motion.effects<Float>(MotionSpeed.Fast))
        assertEquals(standard.slowEffectsSpec<Float>(), motion.effects<Float>(MotionSpeed.Slow))
    }

    /** Animates from [START] to [END] with the spec the theme's motion gives, and reads it [FRAMES] frames on. */
    private fun valueAfterFrames(reducedMotion: Boolean, spec: AppMotion.() -> FiniteAnimationSpec<Float>): Float {
        var observed = Float.NaN
        runComposeUiTest {
            mainClock.autoAdvance = false
            var target by mutableFloatStateOf(START)
            setContent {
                AppTheme(reducedMotion = reducedMotion) {
                    val value by animateFloatAsState(target, AppTheme.motion.spec())
                    observed = value
                }
            }
            mainClock.advanceTimeByFrame()
            target = END
            repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        }
        return observed
    }
}
