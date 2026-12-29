package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.GuitarSynthesizer
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringPracticeTest {
    private val cMajor = ChordLibrary.chords.first { it.symbol == "C" }
    private val practice = StringPractice(cMajor)

    @Test
    fun skipsMutedStringsAndFinishesAfterTheLastOne() {
        assertEquals(5, practice.currentPosition?.stringNumber)
        val finished = listOf(48, 52, 55, 60, 64).fold(practice, StringPractice::hear)
        assertTrue(finished.isFinished)
        assertEquals(setOf(5, 4, 3, 2, 1), finished.finishedStrings)
    }

    @Test
    fun staysOnTheStringUntilItIsCorrect() {
        val heard = practice.hear(45)
        assertEquals(5, heard.currentPosition?.stringNumber)
        assertEquals(StringCheck.WrongFret(cMajor.positions[1], heardFret = 0), heard.lastCheck)
    }

    @Test
    fun recognizesAnotherStringOfTheChord() {
        assertEquals(StringCheck.OtherString(cMajor.positions[1], 4), practice.hear(52).lastCheck)
    }

    @Test
    fun hearsNewStringsWhileTheOthersStillRing() {
        val sampleRate = 44_100
        val synthesizer = GuitarSynthesizer(sampleRate)
        val notes = cMajor.positions.mapNotNull { it.midiNote }
        val recording = synthesizer.noise(6.0, 0.0005f)
        notes.forEachIndexed { index, note ->
            val start = sampleRate + index * sampleRate * 4 / 5
            synthesizer.strum(listOf(note), durationSeconds = 1.8).forEachIndexed { offset, sample ->
                if (start + offset < recording.size) recording[start + offset] += sample
            }
        }
        val listener = StringListener(sampleRate)
        val blockSize = StrumDetector.BLOCK_SIZE
        val events = (0..recording.size - blockSize step blockSize).mapNotNull {
            listener.process(recording.copyOfRange(it, it + blockSize))
        }
        assertEquals(notes.map { StringEvent.Plucked(it) }, events)
    }
}
