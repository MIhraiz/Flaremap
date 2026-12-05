package com.raddware.flaremap

/** The one item resumed now, such as the resumed activity's view, or null. Fed from the main thread. */
internal class Resumed<T : Any> {
    @Volatile
    var current: T? = null
        private set

    fun onResumed(item: T) {
        current = item
    }

    /** An older item pausing after a newer one resumed leaves the newer one current. */
    fun onPaused(item: T) {
        if (current === item) current = null
    }
}
