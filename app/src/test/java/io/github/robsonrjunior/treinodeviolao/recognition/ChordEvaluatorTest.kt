package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.GuitarSynthesizer
import io.github.robsonrjunior.treinodeviolao.audio.NoteAnalyzer
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordEvaluatorTest {
    private val sampleRate = 44_100
    private val synthesizer = GuitarSynthesizer(sampleRate)
    private val analyzer = NoteAnalyzer(sampleRate)
    private val evaluator = ChordEvaluator(ChordLibrary.chords)

    @Test
    fun acceptsEveryChordPlayedCorrectly() {
        ChordLibrary.chords.forEach { chord ->
            assertEquals(chord.symbol, ChordResult.Correct, evaluate(chord, synthesizer.strum(chord)))
        }
    }

    @Test
    fun namesTheChordThatWasPlayedInstead() {
        ChordLibrary.starterChords.forEach { target ->
            ChordLibrary.starterChords.filter { it != target }.forEach { played ->
                val result = evaluate(target, synthesizer.strum(played))
                assertEquals("${target.symbol} x ${played.symbol}", ChordResult.Wrong(played), result)
            }
        }
    }

    @Test
    fun pointsToTheStringLeftOpen() {
        val result = evaluate(chord("C"), synthesizer.strumWithOpenString(chord("C"), 2))
        assertTrue(result is ChordResult.ExtraNote)
        result as ChordResult.ExtraNote
        assertEquals(PitchClass.B, result.pitchClass)
        assertEquals(listOf(2), result.positionsToCheck.map { it.stringNumber })
    }

    @Test
    fun pointsToTheMutedString() {
        val result = evaluate(chord("Em"), synthesizer.strumWithMutedString(chord("Em"), 3))
        assertTrue(result is ChordResult.MissingNote)
        result as ChordResult.MissingNote
        assertEquals(PitchClass.G, result.pitchClass)
        assertEquals(listOf(3), result.positionsToCheck.map { it.stringNumber })
    }

    private fun chord(symbol: String): Chord = ChordLibrary.chords.first { it.symbol == symbol }

    private fun evaluate(target: Chord, samples: FloatArray): ChordResult {
        val window = samples.copyOfRange(2048, 2048 + NoteAnalyzer.WINDOW_SIZE)
        return evaluator.evaluate(target, analyzer.analyze(window))
    }
}
