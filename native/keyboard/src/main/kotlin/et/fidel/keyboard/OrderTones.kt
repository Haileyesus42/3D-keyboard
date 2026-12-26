package et.fidel.keyboard

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * One short note per Fidel order, rising through a major scale from the
 * first order (ሰ) to the seventh (ሶ), so the same vowel always sounds the
 * same whatever the consonant. The tones are synthesised once, kept as
 * static AudioTracks and replayed, so a key press never allocates.
 */
class OrderTones {
    private val sampleRate = 22050
    private val tracks = arrayOfNulls<AudioTrack>(FREQUENCIES.size)

    /** Plays the note for [order] (0 = ሰ … 6 = ሶ). Other orders are ignored. */
    fun play(order: Int) {
        if (order !in FREQUENCIES.indices) return
        runCatching {
            val track = tracks[order] ?: build(FREQUENCIES[order]).also { tracks[order] = it }
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
            track.reloadStaticData()
            track.play()
        }
    }

    fun release() {
        tracks.forEachIndexed { index, track ->
            runCatching { track?.release() }
            tracks[index] = null
        }
    }

    private fun build(frequency: Double): AudioTrack {
        val count = sampleRate * DURATION_MS / 1000
        val fade = sampleRate * 8 / 1000
        val pcm = ShortArray(count) { i ->
            // A soft envelope keeps the note from clicking at either end.
            val envelope = min(1.0, min(i, count - 1 - i).toDouble() / fade)
            val wave = sin(2 * PI * frequency * i / sampleRate) * 0.8 +
                sin(4 * PI * frequency * i / sampleRate) * 0.2
            (wave * envelope * VOLUME * Short.MAX_VALUE).toInt().toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(count * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }

    private companion object {
        const val DURATION_MS = 70
        const val VOLUME = 0.22

        /** C major from C5: ሰ ሱ ሲ ሳ ሴ ስ ሶ. */
        val FREQUENCIES = doubleArrayOf(523.25, 587.33, 659.25, 698.46, 783.99, 880.0, 987.77)
    }
}
