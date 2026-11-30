package com.nexus.xr

/**
 * Decides what happens when the camera stops sending pictures: try it again a few times, waiting a
 * little longer each time, then give up. A camera that keeps failing soon after coming back uses up
 * the same few tries, so it cannot flicker on and off for ever.
 */
class CameraRecovery(
    private val delaysMs: List<Long> = listOf(500L, 2000L, 4000L),
    private val windowMs: Long = 120_000L
) {
    private val tried = ArrayDeque<Long>()

    /** How long to wait before trying the camera again, or null when it is time to give up. */
    fun nextDelay(now: Long): Long? {
        while (tried.isNotEmpty() && now - tried.first() > windowMs) tried.removeFirst()
        val delay = delaysMs.getOrNull(tried.size) ?: return null
        tried.addLast(now)
        return delay
    }

    /** The person chose what to do next, so the camera starts with all its tries again. */
    fun reset() = tried.clear()
}

/**
 * One attempt to bring the camera back. The picture counts as back only when several new frames have
 * arrived since the attempt began and the newest is recent, so an old picture is never shown as live.
 */
class CameraAttempt(private val startedAt: Long, private val framesBefore: Long) {
    enum class State { WAITING, LIVE, FAILED }

    fun state(now: Long, frames: Long, lastFrameAt: Long): State = when {
        frames - framesBefore >= LIVE_FRAMES && lastFrameAt >= startedAt && now - lastFrameAt <= RECENT_MS -> State.LIVE
        now - startedAt >= TIMEOUT_MS -> State.FAILED
        else -> State.WAITING
    }

    companion object {
        const val LIVE_FRAMES = 8L
        const val RECENT_MS = 500L
        const val TIMEOUT_MS = 8000L
    }
}
