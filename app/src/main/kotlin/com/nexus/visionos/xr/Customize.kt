package com.nexus.visionos.xr

import android.content.Context
import com.nexus.visionos.R
import kotlin.math.abs

/**
 * One adjustable setting with a handful of values. It is described once here, and shown both by the
 * settings inside the headset view and by the Settings tab of the phone app.
 */
class Dial(
    val title: Int,
    /** The preference it writes, for putting one section back to its starting values. */
    val key: String,
    val names: (Context) -> List<String>,
    val selected: () -> Int,
    val pick: (Int) -> Unit
)

class DialGroup(val title: Int, val note: Int?, val dials: List<Dial>)

private fun array(id: Int): (Context) -> List<String> = { it.resources.getStringArray(id).toList() }
private fun onOff(): (Context) -> List<String> = { listOf(it.getString(R.string.off), it.getString(R.string.on)) }

private fun switch(title: Int, key: String, read: () -> Boolean, write: (Boolean) -> Unit) =
    Dial(title, key, onOff(), { if (read()) 1 else 0 }) { write(it == 1) }

/** [values] in the order they are offered; a value set elsewhere shows as the nearest one. */
private fun numbers(
    title: Int, key: String, values: List<Float>, name: (Context, Float) -> String, read: () -> Float, write: (Float) -> Unit
) = Dial(title, key, { context -> values.map { name(context, it) } }, {
    val now = read()
    values.indices.minByOrNull { abs(values[it] - now) } ?: 0
}) { write(values[it]) }

private val percent: (Context, Float) -> String = { _, v -> "${v.toInt()}%" }
private val factor: (Context, Float) -> String = { _, v -> "${(v * 100).toInt()}%" }
private fun seconds(zero: Int): (Context, Float) -> String =
    { c, v -> if (v == 0f) c.getString(zero) else c.getString(R.string.dial_seconds, v.toInt()) }

fun dialGroups(s: XrSettings): List<DialGroup> = listOf(
    DialGroup(R.string.dials_captions, R.string.dials_captions_note, listOf(
        switch(R.string.dial_caption_show, "captionShow", { s.captionShow }) { s.captionShow = it },
        Dial(R.string.dial_caption_spot, "captionSpot", array(R.array.caption_spots), { s.captionSpot }) { s.captionSpot = it },
        numbers(R.string.dial_caption_size, "captionSize", listOf(0.8f, 1f, 1.25f, 1.5f), factor, { s.captionSize }) { s.captionSize = it },
        numbers(R.string.dial_caption_inset, "captionInset", listOf(5f, 10f, 18f, 25f, 32f, 40f), percent,
            { s.captionInset.toFloat() }) { s.captionInset = it.toInt() },
        numbers(R.string.dial_caption_hold, "captionHoldSeconds", listOf(0f, 2f, 4f, 8f, 15f, 30f), seconds(R.string.dial_at_once),
            { s.captionHoldSeconds.toFloat() }) { s.captionHoldSeconds = it.toInt() },
        numbers(R.string.dial_caption_lines, "captionLines", listOf(1f, 2f, 3f, 4f), { _, v -> v.toInt().toString() },
            { s.captionLines.toFloat() }) { s.captionLines = it.toInt() },
        Dial(R.string.dial_caption_back, "captionBackground", array(R.array.caption_backgrounds), { s.captionBackground }) { s.captionBackground = it },
        switch(R.string.dial_caption_engine, "captionEngineName", { s.captionEngineName }) { s.captionEngineName = it }
    )),
    DialGroup(R.string.dials_look, null, listOf(
        numbers(R.string.dial_message_time, "messageTime", listOf(60f, 100f, 170f, 300f), percent,
            { s.messageTime.toFloat() }) { s.messageTime = it.toInt() },
        numbers(R.string.dial_message_size, "messageSize", listOf(0.85f, 1f, 1.2f, 1.45f), factor, { s.messageSize }) { s.messageSize = it },
        Dial(R.string.dial_cursor_colour, "cursorColour", array(R.array.cursor_colours), { s.cursorColour }) { s.cursorColour = it },
        numbers(R.string.dial_window_opacity, "windowOpacity", listOf(100f, 90f, 80f, 70f, 60f), percent,
            { s.windowOpacity.toFloat() }) { s.windowOpacity = it.toInt() },
        switch(R.string.dial_tips, "tips", { s.tips }) { s.tips = it }
    )),
    DialGroup(R.string.dials_feel, null, listOf(
        numbers(R.string.dial_sound_volume, "soundVolume", listOf(25f, 50f, 75f, 100f), percent,
            { s.soundVolume.toFloat() }) { s.soundVolume = it.toInt() },
        Dial(R.string.dial_haptic_strength, "hapticStrength", array(R.array.haptic_strengths), { s.hapticStrength }) { s.hapticStrength = it },
        switch(R.string.dial_ambient, "ambientSound", { s.ambientSound }) { s.ambientSound = it },
        numbers(R.string.dial_ambient_volume, "ambientVolume", listOf(15f, 35f, 60f, 100f), percent,
            { s.ambientVolume.toFloat() }) { s.ambientVolume = it.toInt() },
        numbers(R.string.dial_scroll_step, "scrollStep", listOf(35f, 50f, 70f, 90f), percent,
            { s.scrollStep.toFloat() }) { s.scrollStep = it.toInt() }
    )),
    DialGroup(R.string.dials_capture, null, listOf(
        numbers(R.string.dial_photo_countdown, "photoCountdown", listOf(0f, 3f, 5f, 10f), seconds(R.string.off),
            { s.photoCountdown.toFloat() }) { s.photoCountdown = it.toInt() },
        numbers(R.string.dial_record_limit, "recordMinutes", listOf(0f, 1f, 3f, 10f, 30f),
            { c, v -> if (v == 0f) c.getString(R.string.dial_no_limit) else c.getString(R.string.dial_minutes, v.toInt()) },
            { s.recordMinutes.toFloat() }) { s.recordMinutes = it.toInt() }
    ))
)
