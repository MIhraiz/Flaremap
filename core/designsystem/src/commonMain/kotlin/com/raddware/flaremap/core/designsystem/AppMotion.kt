package com.raddware.flaremap.core.designsystem

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Immutable

/** How quickly an animation settles, as in Material's motion scheme. */
public enum class MotionSpeed { Fast, Default, Slow }

/**
 * Every animation's spec comes from here (A11Y-06, `DESIGN_SYSTEM.md` section 7). Spatial movement (position,
 * size, shape, morphs) uses Material's expressive springs; colour and opacity use the standard scheme.
 * With [isReduced], spatial movement jumps to its end, so only colour and opacity changes, the
 * cross-fades, still animate. Material components follow the same rule, because the theme gives them
 * this motion as their motion scheme.
 */
@Immutable
public class AppMotion private constructor(public val isReduced: Boolean) {
    internal val scheme: MotionScheme = if (isReduced) ReducedMotionScheme else FullMotionScheme

    /** For position, size, shape and morphs. */
    public fun <T> spatial(speed: MotionSpeed = MotionSpeed.Default): FiniteAnimationSpec<T> = when (speed) {
        MotionSpeed.Fast -> scheme.fastSpatialSpec()
        MotionSpeed.Default -> scheme.defaultSpatialSpec()
        MotionSpeed.Slow -> scheme.slowSpatialSpec()
    }

    /** For colour and opacity. */
    public fun <T> effects(speed: MotionSpeed = MotionSpeed.Default): FiniteAnimationSpec<T> = when (speed) {
        MotionSpeed.Fast -> scheme.fastEffectsSpec()
        MotionSpeed.Default -> scheme.defaultEffectsSpec()
        MotionSpeed.Slow -> scheme.slowEffectsSpec()
    }

    public companion object {
        public val Full: AppMotion = AppMotion(isReduced = false)
        public val Reduced: AppMotion = AppMotion(isReduced = true)

        public fun of(reducedMotion: Boolean): AppMotion = if (reducedMotion) Reduced else Full
    }
}

private val Expressive = MotionScheme.expressive()
private val Standard = MotionScheme.standard()

/** Expressive springs for spatial movement, the standard scheme for colour and opacity. */
private object FullMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = Expressive.defaultSpatialSpec()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = Expressive.fastSpatialSpec()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = Expressive.slowSpatialSpec()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = Standard.defaultEffectsSpec()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = Standard.fastEffectsSpec()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = Standard.slowEffectsSpec()
}

/** No spatial movement: it jumps to its end. Colour and opacity still change as in [FullMotionScheme]. */
private object ReducedMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = Standard.defaultEffectsSpec()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = Standard.fastEffectsSpec()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = Standard.slowEffectsSpec()
}
