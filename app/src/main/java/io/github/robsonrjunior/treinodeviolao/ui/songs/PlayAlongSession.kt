package io.github.robsonrjunior.treinodeviolao.ui.songs

import android.Manifest
import androidx.annotation.RequiresPermission
import io.github.robsonrjunior.treinodeviolao.audio.Microphone
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.playback.SongRenderer
import io.github.robsonrjunior.treinodeviolao.playback.Speaker
import io.github.robsonrjunior.treinodeviolao.practice.PlayAlongRecorder
import io.github.robsonrjunior.treinodeviolao.practice.PlayAlongResult
import io.github.robsonrjunior.treinodeviolao.practice.PlayAlongScorer
import io.github.robsonrjunior.treinodeviolao.practice.PlayedStroke
import io.github.robsonrjunior.treinodeviolao.song.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class PlayAlongSession(
    private val microphone: Microphone,
    private val speaker: Speaker
) {
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    suspend fun run(
        song: Song,
        renderer: SongRenderer,
        onFramePlayed: (Long) -> Unit
    ): PlayAlongResult? = coroutineScope {
        val recorder = PlayAlongRecorder(Microphone.SAMPLE_RATE)
        val blocks = microphone.blocks(StrumDetector.BLOCK_SIZE)
        var hasFailed = false
        var recordedNanos = 0L
        var playedFrame = 0L
        var playedNanos = 0L
        val recording = launch(Dispatchers.Default) {
            blocks
                .catch { hasFailed = true }
                .collect { block ->
                    recorder.process(block.samples)
                    recordedNanos = block.endNanoTime
                }
        }
        speaker.play(renderer) { frame ->
            playedFrame = frame
            playedNanos = System.nanoTime()
            onFramePlayed(frame)
        }
        delay(TAIL_MILLIS)
        recording.cancelAndJoin()
        val endFrame = renderer.endFrame
        if (hasFailed || recorder.recordedFrames == 0L || endFrame == null) return@coroutineScope null
        val songFrameAtRecordingEnd = playedFrame + framesIn(recordedNanos - playedNanos)
        val shift = songFrameAtRecordingEnd - recorder.recordedFrames
        PlayAlongScorer(song, Speaker.SAMPLE_RATE).score(
            schedule = renderer.schedule,
            endFrame = endFrame,
            played = recorder.strokes.map { PlayedStroke(it.frame + shift, it.strengths) }
        )
    }

    private fun framesIn(nanos: Long): Long = nanos * Speaker.SAMPLE_RATE / NANOS_PER_SECOND

    private companion object {
        const val TAIL_MILLIS = 700L
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
