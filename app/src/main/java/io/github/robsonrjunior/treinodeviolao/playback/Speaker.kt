package io.github.robsonrjunior.treinodeviolao.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTimestamp
import android.media.AudioTrack
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class Speaker {
    private val timestamp = AudioTimestamp()

    suspend fun play(source: SoundSource, onFramePlayed: (Long) -> Unit = {}) {
        withContext(Dispatchers.IO) {
            val track = try {
                createTrack()
            } catch (_: UnsupportedOperationException) {
                return@withContext
            }
            try {
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.play()
                    stream(track, source, onFramePlayed)
                }
            } finally {
                track.release()
            }
        }
    }

    private suspend fun stream(
        track: AudioTrack,
        source: SoundSource,
        onFramePlayed: (Long) -> Unit
    ) {
        val block = FloatArray(BLOCK_SIZE)
        var writtenFrames = 0L
        var playedFrames = 0L
        while (playedFrames < (source.endFrame ?: Long.MAX_VALUE)) {
            currentCoroutineContext().ensureActive()
            source.render(block)
            val written = track.write(block, 0, block.size, AudioTrack.WRITE_BLOCKING)
            if (written != block.size) return
            writtenFrames += block.size
            playedFrames = playedFrames(track, writtenFrames)
            onFramePlayed(playedFrames)
        }
    }

    private fun playedFrames(track: AudioTrack, writtenFrames: Long): Long {
        if (!track.getTimestamp(timestamp)) {
            return track.playbackHeadPosition.toLong() and UNSIGNED_INT_MASK
        }
        val elapsedNanos = System.nanoTime() - timestamp.nanoTime
        val elapsedFrames = elapsedNanos * SAMPLE_RATE / NANOS_PER_SECOND
        return (timestamp.framePosition + elapsedFrames).coerceIn(0L, writtenFrames)
    }

    private fun createTrack(): AudioTrack {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .build()
        val minimumBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_FLOAT
        )
        return AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(max(minimumBytes, BLOCK_SIZE * Float.SIZE_BYTES * BUFFERED_BLOCKS))
            .build()
    }

    companion object {
        const val SAMPLE_RATE = 44_100
        private const val BLOCK_SIZE = 512
        private const val BUFFERED_BLOCKS = 4
        private const val UNSIGNED_INT_MASK = 0xFFFFFFFFL
        private const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
