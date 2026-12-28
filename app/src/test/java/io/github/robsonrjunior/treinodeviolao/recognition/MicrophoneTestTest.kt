package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrophoneTestTest {
    private val start = MicrophoneTest(ChordLibrary.starterChords)

    @Test
    fun movesToTheNextChordAfterTwentyAttempts() {
        val test = start.recordMany(20, true)
        assertEquals("D", test.target?.symbol)
        assertEquals(1, test.attemptInPhase)
        assertEquals(20, test.recognizedPerChord.first().second)
    }

    @Test
    fun asksForWrongChordsAfterAllCorrectOnes() {
        val test = start.recordMany(100, true)
        assertEquals(MicrophoneTestPhase.WRONG_CHORDS, test.phase)
        assertEquals("Em", test.target?.symbol)
        assertEquals("Am", test.recordMany(19, false).target?.symbol)
    }

    @Test
    fun passesAtTheExactLimits() {
        val test = start.recordMany(90, true).recordMany(10, false).recordMany(2, true).recordMany(18, false)
        assertEquals(MicrophoneTestPhase.FINISHED, test.phase)
        assertNull(test.target)
        assertTrue(test.hasPassed)
    }

    @Test
    fun failsJustBelowTheLimits() {
        val fewRecognized = start.recordMany(89, true).recordMany(31, false)
        val manyAccepted = start.recordMany(103, true).recordMany(17, false)
        assertFalse(fewRecognized.hasPassed)
        assertFalse(manyAccepted.hasPassed)
    }

    @Test
    fun undoRemovesOnlyTheLastAttempt() {
        val test = start.recordMany(20, true).undo()
        assertEquals("Em", test.target?.symbol)
        assertEquals(20, test.attemptInPhase)
        assertEquals(start, start.undo())
    }

    private fun MicrophoneTest.recordMany(count: Int, wasAccepted: Boolean): MicrophoneTest =
        (1..count).fold(this) { test, _ -> test.record(wasAccepted) }
}
