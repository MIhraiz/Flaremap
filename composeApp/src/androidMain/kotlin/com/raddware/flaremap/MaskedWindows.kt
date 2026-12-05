package com.raddware.flaremap

/**
 * The open windows and whether they are masked: a window opened while masked is masked at once, so a recreated
 * activity stays masked. Used from the main thread only.
 *
 * @param apply sets or clears the mask on one window.
 */
internal class MaskedWindows<W : Any>(private val apply: (window: W, masked: Boolean) -> Unit) {
    private val open = mutableListOf<W>()
    private var masked = false

    fun opened(window: W) {
        open += window
        if (masked) apply(window, true)
    }

    fun closed(window: W) {
        open.removeAll { it === window }
    }

    fun setMasked(masked: Boolean) {
        this.masked = masked
        open.forEach { apply(it, masked) }
    }
}
