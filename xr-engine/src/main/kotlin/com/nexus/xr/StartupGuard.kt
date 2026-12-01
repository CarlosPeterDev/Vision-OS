package com.nexus.xr

/**
 * Notices a spatial view that stopped before it was ready, such as after a crash, so that the next
 * start leaves out what is most likely to have caused it. [failed] is kept between launches.
 */
class StartupGuard(failed: Int) {
    var failed = failed.coerceAtLeast(0)
        private set

    /** True when this start should be a safe one. Call [starting] right after. */
    val safe get() = failed > 0

    /** Counted as failed until [settled] says otherwise, so a crash needs no code to run. */
    fun starting() { failed++ }

    /** The view came up, or the person left it themselves. */
    fun settled() { failed = 0 }
}
