package com.nexus.xr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** A short dip to dark while one virtual place is swapped for another. */
class PlaceFade(private val millis: Long = 700) {
    private var shown = -1
    private var wanted = -1
    private var since = 0L

    /** The place to draw now, and how much of it to darken, from 0 to 1. */
    fun update(place: Int, nowMs: Long, instant: Boolean = false): Pair<Int, Float> {
        if (shown < 0 || instant) {
            shown = place
            wanted = place
            return place to 0f
        }
        if (place != wanted) {
            // Changing again part of the way carries on from the same darkness.
            val darkness = darkness(nowMs)
            wanted = place
            since = nowMs - (darkness * millis / 2).toLong()
        }
        val at = nowMs - since
        if (shown != wanted && at >= millis / 2) shown = wanted
        return shown to darkness(nowMs)
    }

    private fun darkness(nowMs: Long): Float {
        val half = millis / 2f
        val at = (nowMs - since).toFloat()
        if (at >= millis || shown == wanted && at < half) return 0f
        return (1f - abs(at - half) / half).coerceIn(0f, 1f)
    }
}

/**
 * Quiet background sound for the virtual places, made from numbers: soft filtered noise with a
 * slow swell, different for each place. The loop is made to join up with itself without a click.
 */
object Ambience {
    private class Kind(val smooth: Float, val swells: Int, val depth: Float, val loudness: Float)

    private val KINDS = listOf(
        Kind(0.985f, 1, 0.3f, 0.5f), Kind(0.96f, 2, 0.5f, 0.45f), Kind(0.995f, 1, 0.2f, 0.65f),
        Kind(0.93f, 3, 0.6f, 0.3f), Kind(0.99f, 2, 0.4f, 0.55f)
    )

    /** [seconds] of mono sound for [place] at [rate] samples a second. */
    fun loop(place: Int, rate: Int, seconds: Int = 8): ShortArray {
        val kind = KINDS[place.mod(KINDS.size)]
        val length = rate * seconds
        // The extra tail is faded into the start, which makes the end lead into the beginning.
        val tail = rate / 2
        val noise = FloatArray(length + tail)
        var seed = 0x2545F491 + place * 7919
        var first = 0f
        var second = 0f
        for (i in noise.indices) {
            seed = seed xor (seed shl 13)
            seed = seed xor (seed ushr 17)
            seed = seed xor (seed shl 5)
            val white = (seed % 100_000) / 100_000f
            first = first * kind.smooth + white * (1 - kind.smooth)
            second = second * kind.smooth + first * (1 - kind.smooth)
            noise[i] = second
        }
        val out = FloatArray(length) { i ->
            val value = if (i < tail) noise[i] * (i / tail.toFloat()) + noise[length + i] * (1 - i / tail.toFloat()) else noise[i]
            val swell = 1f - kind.depth * (0.5f + 0.5f * sin(2 * PI * kind.swells * i / length).toFloat())
            value * swell
        }
        val peak = out.maxOf { abs(it) }.coerceAtLeast(1e-6f)
        return ShortArray(length) { (out[it] / peak * kind.loudness * 9000).toInt().toShort() }
    }
}
