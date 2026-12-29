package io.github.robsonrjunior.treinodeviolao.practice

import io.github.robsonrjunior.treinodeviolao.audio.GuitarSynthesizer
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.playback.ChordSounds
import io.github.robsonrjunior.treinodeviolao.playback.PlaybackSettings
import io.github.robsonrjunior.treinodeviolao.playback.SongRenderer
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayAlongTest {
    private val sampleRate = 44_100
    private val synthesizer = GuitarSynthesizer(sampleRate)
    private val song = parse("Em Em D D")
    private val renderer = SongRenderer(song, sampleRate, ChordSounds(sampleRate)) {
        PlaybackSettings(isGuitarOn = false, isClickOn = false)
    }.also { it.render(FloatArray(sampleRate * 8)) }

    @Test
    fun playingEverythingInTimeGetsFullScore() {
        val result = score(perform(song, delaySeconds = 0.0))
        assertEquals(100, result.overallPercent)
        assertEquals(emptyList<Any>(), result.chordsToTrain)
    }

    @Test
    fun constantDelayIsDiscounted() {
        assertEquals(100, score(perform(song, delaySeconds = 0.18)).rhythmPercent)
    }

    @Test
    fun wrongChordsAreListedForTraining() {
        val result = score(perform(parse("Em Em G G"), delaySeconds = 0.0))
        assertEquals(2, result.correctChords)
        assertEquals(4, result.totalChords)
        assertEquals(100, result.rhythmPercent)
        assertEquals(listOf("D"), result.chordsToTrain.map { it.symbol })
    }

    @Test
    fun irregularRhythmLosesPoints() {
        val result = score(perform(song, delaySeconds = 0.0, unevenSeconds = 0.17))
        assertTrue("${result.rhythmPercent}", result.rhythmPercent <= 60)
    }

    @Test
    fun silenceScoresZero() {
        val result = score(FloatArray(sampleRate * 8))
        assertEquals(0, result.overallPercent)
        assertEquals(4, result.totalChords)
    }

    private fun parse(bars: String): Song = SongParser.parse(
        "title: a\norigin: b\nlevel: EASY\nbpm: 80\npattern: MARCH\n$bars"
    )

    private fun perform(played: Song, delaySeconds: Double, unevenSeconds: Double = 0.0): FloatArray {
        val recording = synthesizer.noise(8.0, 0.0005f)
        renderer.schedule.filterNot { it.position.isCountIn }.forEachIndexed { index, slot ->
            val notes = played.chordAt(slot.position.barIndex, slot.position.slot)
                .positions.mapNotNull { it.midiNote }
            val extraDelay = if (index % 2 == 0) 0.0 else unevenSeconds
            val start = slot.frame.toInt() + ((delaySeconds + extraDelay) * sampleRate).toInt()
            synthesizer.strum(notes, durationSeconds = 0.55).forEachIndexed { offset, sample ->
                if (start + offset < recording.size) recording[start + offset] += sample
            }
        }
        return recording
    }

    private fun score(recording: FloatArray): PlayAlongResult {
        val recorder = PlayAlongRecorder(sampleRate)
        val blockSize = StrumDetector.BLOCK_SIZE
        for (start in 0..recording.size - blockSize step blockSize) {
            recorder.process(recording.copyOfRange(start, start + blockSize))
        }
        val endFrame = checkNotNull(renderer.endFrame)
        return PlayAlongScorer(song, sampleRate).score(renderer.schedule, endFrame, recorder.strokes)
    }
}
