package com.raddware.flaremap.core.platform

/**
 * The device's haptic feedback (SPEC H4, `DESIGN_SYSTEM.md` section 7: phones only). Implemented per platform in
 * `:composeApp` (KMP-02); where the device has none, [isAvailable] is false and [play] answers
 * [HapticResult.NotAvailable] (ARCH-02), so a screen hides the Haptics switch instead of checking the platform.
 */
public interface Haptics {
    /** Whether this device can play haptics; it does not change while the app runs. */
    public val isAvailable: Boolean

    /** Plays [effect] once, without waiting for it to end. */
    public fun play(effect: HapticEffect): HapticResult
}

/** The two haptic moments `DESIGN_SYSTEM.md` section 7 names. */
public enum class HapticEffect {
    /** A light tick on each severity value. */
    Tick,

    /** A confirm on save. */
    Confirm,
}

public sealed interface HapticResult {
    /**
     * The effect was handed to the platform: it was requested, not necessarily felt, because a system setting (such as
     * Android's touch feedback) may silence it.
     */
    public data object Played : HapticResult

    /** The device has no haptics (ARCH-02). */
    public data object NotAvailable : HapticResult
}
