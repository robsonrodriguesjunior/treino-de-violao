package io.github.robsonrjunior.treinodeviolao.playback

import io.github.robsonrjunior.treinodeviolao.audio.NoteAnalyzer
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.recognition.ChordEvaluator
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordSoundsTest {
    private val sampleRate = 44_100
    private val sounds = ChordSounds(sampleRate)

    @Test
    fun generatedChordsAreRecognizedAsThemselves() {
        val analyzer = NoteAnalyzer(sampleRate)
        val evaluator = ChordEvaluator(ChordLibrary.chords)
        ChordLibrary.chords.forEach { chord ->
            val samples = sounds.strum(chord, StrumDirection.DOWN)
            val window = samples.copyOfRange(4096, 4096 + NoteAnalyzer.WINDOW_SIZE)
            assertEquals(chord.symbol, ChordResult.Correct, evaluator.evaluate(chord, analyzer.analyze(window)))
        }
    }

    @Test
    fun soundsNeverClipAndEndInSilence() {
        ChordLibrary.chords.forEach { chord ->
            StrumDirection.entries.forEach { direction ->
                val samples = sounds.strum(chord, direction)
                assertTrue(samples.all { abs(it) <= 0.5f })
                assertEquals(0f, samples.last(), 0.001f)
            }
        }
    }

    @Test
    fun soundsAreCreatedOnlyOnce() {
        val chord = ChordLibrary.chords.first()
        assertSame(sounds.strum(chord, StrumDirection.UP), sounds.strum(chord, StrumDirection.UP))
    }
}
