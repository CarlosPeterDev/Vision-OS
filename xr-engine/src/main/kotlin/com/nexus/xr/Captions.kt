package com.nexus.xr

import kotlin.math.abs

/** Where the words that were heard are shown in each eye's picture. */
enum class CaptionSpot { BOTTOM_LEFT, BOTTOM_CENTRE, BOTTOM_RIGHT, TOP_LEFT }

/** What the listening caption says: the words being heard now, or the last sentence for a while. */
class CaptionText {
    private var live = ""
    private var last = ""
    private var until = 0L

    /** A partial result. An empty one means that sentence is over. */
    fun hearing(words: String) { live = words.trim() }

    /** A whole sentence, which stays up for [holdMs]. */
    fun finished(sentence: String, nowMs: Long, holdMs: Long) {
        live = ""
        if (sentence.isBlank()) return
        last = sentence.trim()
        until = nowMs + holdMs
    }

    fun clear() { live = ""; last = ""; until = 0 }

    fun text(nowMs: Long): String = when {
        live.isNotEmpty() -> live
        nowMs < until -> last
        else -> ""
    }
}

object Captions {
    /** The newest words that fit in [max] characters; older ones are cut from the front. */
    fun tail(text: String, max: Int): String {
        if (text.length <= max) return text
        val cut = text.substring(text.length - max + 1)
        val space = cut.indexOf(' ')
        return "…" + if (space in 0 until cut.length - 1) cut.substring(space + 1) else cut
    }

    /**
     * Where the middle of a caption goes in one eye's picture, in units of half the picture's height,
     * x to the right and y up, so the picture reaches ±[aspect] and ±1. [inset] is how far in from
     * the corner the caption sits, as a share of the way to the middle, measured on the screen:
     * [distortion] and [zoom] are the lens correction applied afterwards.
     */
    fun centre(
        aspect: Float, halfWidth: Float, halfHeight: Float, spot: CaptionSpot, inset: Float,
        distortion: Float = 0f, zoom: Float = 1f
    ): Pair<Float, Float> {
        val keep = 1f - inset.coerceIn(0f, MAX_INSET)
        val sideways = when (spot) {
            CaptionSpot.BOTTOM_LEFT, CaptionSpot.TOP_LEFT -> -1f
            CaptionSpot.BOTTOM_CENTRE -> 0f
            CaptionSpot.BOTTOM_RIGHT -> 1f
        }
        val vertical = if (spot == CaptionSpot.TOP_LEFT) 1f else -1f
        // The point of the finished screen the caption's outer corner should appear at.
        val screenX = sideways * aspect * keep
        val screenY = vertical * keep
        // The same point in the picture before the lens pass bends it.
        val bend = (1f + distortion * (screenX * screenX + screenY * screenY)) / zoom
        val cornerX = (screenX * bend).coerceIn(-aspect, aspect)
        val cornerY = (screenY * bend).coerceIn(-1f, 1f)
        val x = if (sideways == 0f || halfWidth >= aspect) 0f else sideways * (abs(cornerX) - halfWidth).coerceAtLeast(0f)
        val y = vertical * (abs(cornerY) - halfHeight).coerceAtLeast(0f)
        return x to y
    }

    const val MAX_INSET = 0.5f
}
