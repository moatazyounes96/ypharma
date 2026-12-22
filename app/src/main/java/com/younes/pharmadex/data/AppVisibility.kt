package com.younes.pharmadex.data

/**
 * Whether the app is on screen, for the work that must never compete with the person using it.
 *
 * The 286 MB pack's encrypted copy takes minutes on a Redmi. Running that while the app is open is
 * what turned a working search into a 29-second wait: the migration closed the search handle and the
 * next query paid for a fresh open on a CPU that was already saturated (his trace, 22 Dec 2026). So
 * the heavy work waits until the app has actually been left, and it never starts while a screen is up.
 */
object AppVisibility {
    @Volatile var visible: Boolean = false
        private set

    /** True once the app has gone to the background in this process: the gate for the heavy work. */
    @Volatile var leftOnce: Boolean = false
        private set

    fun onResume() {
        visible = true
    }

    fun onPause() {
        visible = false
        leftOnce = true
    }
}
