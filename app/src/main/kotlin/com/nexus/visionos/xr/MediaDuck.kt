package com.nexus.visionos.xr

import java.util.concurrent.CopyOnWriteArrayList

/**
 * Keeps the app's own video, web audio and place sound from being heard by the microphone.
 * While anything is listening, in-app media is played quieter; it returns to full volume when
 * the last listener stops. Speech recognisers cannot tell a film from a person, so a quiet film
 * is the fix that works on every phone.
 */
object MediaDuck {
    /** Share of normal volume while listening. */
    const val QUIET = 0.15f

    @Volatile var level = 1f
        private set
    private val listeners = CopyOnWriteArrayList<(Float) -> Unit>()
    private val holders = HashSet<String>()

    fun onChange(listener: (Float) -> Unit) { listeners += listener }
    fun remove(listener: (Float) -> Unit) { listeners -= listener }

    /** [who] starts or stops asking for quiet. Several can ask at once. */
    @Synchronized
    fun hold(who: String, on: Boolean, enabled: Boolean = true) {
        if (on && enabled) holders += who else holders -= who
        val next = if (holders.isEmpty()) 1f else QUIET
        if (next == level) return
        level = next
        listeners.forEach { it(next) }
    }
}
