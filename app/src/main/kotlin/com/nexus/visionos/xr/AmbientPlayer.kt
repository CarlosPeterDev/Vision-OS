package com.nexus.visionos.xr

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.nexus.xr.Ambience
import java.util.concurrent.Executors

/** Plays the quiet looping sound of a virtual place. It makes the sound itself; there are no files. */
class AmbientPlayer {
    private val maker = Executors.newSingleThreadExecutor()
    private var track: AudioTrack? = null
    /** The place being played or made; -1 when silent. Read and written on the main thread. */
    private var wanted = -1
    private var volume = 0f
    private val duck: (Float) -> Unit = { track?.setVolume(volume * it) }
    init { MediaDuck.onChange(duck) }
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    fun play(place: Int, level: Float) {
        if (level != volume) {
            volume = level
            track?.setVolume(level * MediaDuck.level)
        }
        if (place == wanted || maker.isShutdown) return
        stop()
        wanted = place
        maker.execute {
            val samples = Ambience.loop(place, RATE)
            main.post { if (wanted == place) start(samples) }
        }
    }

    private fun start(samples: ShortArray) {
        track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
                )
                .setAudioFormat(
                    AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
                .also {
                    it.write(samples, 0, samples.size)
                    it.setLoopPoints(0, samples.size, -1)
                    it.setVolume(volume * MediaDuck.level)
                    it.play()
                }
        }.onFailure { Log.w("NexusXR", "Place sound could not start", it) }.getOrNull()
        if (track != null) Log.i("NexusXR", "Place sound playing")
    }

    fun stop() {
        wanted = -1
        track?.let { runCatching { it.stop() }; it.release() }
        track = null
    }

    fun release() {
        stop()
        maker.shutdown()
    }

    private companion object {
        const val RATE = 22050
    }
}
