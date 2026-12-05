package com.raddware.flaremap.core.platform

/**
 * Hides the app's screens from the app switcher and, where the platform can, from screenshots (SPEC I1). Implemented
 * per platform in `:composeApp` (KMP-02). What a platform covers differs (owner, 2026-11-30; design review 16-b6), so
 * the setting's wording follows [coverage] rather than a platform check; where nothing can be masked, [coverage] is
 * [MaskingCoverage.NotAvailable] and [setMasked] answers [MaskingResult.NotAvailable] (ARCH-02).
 */
public interface ScreenMasking {
    /** What masking hides on this platform; it does not change while the app runs. */
    public val coverage: MaskingCoverage

    /** Masks the app's screens, or stops masking them, from now on. */
    public fun setMasked(masked: Boolean): MaskingResult
}

public enum class MaskingCoverage {
    /** The app switcher's preview, and screenshots and screen recordings. */
    AppSwitcherAndScreenshots,

    /** The app switcher's preview only. */
    AppSwitcher,

    /** Nothing can be masked (ARCH-02). */
    NotAvailable,
}

public sealed interface MaskingResult {
    /** The platform now masks, or no longer masks, as asked. */
    public data object Applied : MaskingResult

    /** Nothing can be masked on this platform (ARCH-02). */
    public data object NotAvailable : MaskingResult
}
