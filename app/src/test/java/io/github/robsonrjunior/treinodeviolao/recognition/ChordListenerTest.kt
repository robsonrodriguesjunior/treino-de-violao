package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.GuitarSynthesizer
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordListenerTest {
    private val sampleRate = 44_100
    private val synthesizer = GuitarSynthesizer(sampleRate)
    private val listener = ChordListener(sampleRate)
    private val evaluator = ChordEvaluator(ChordLibrary.chords)

    @Test
    fun hearsEachStrumOnce() {
        val played = ChordLibrary.starterChords
        val recording = played.fold(quietRoom(1.0)) { samples, chord ->
            samples + synthesizer.strum(chord) + quietRoom(0.5)
        }
        val events = listen(recording)
        assertEquals(played.size, events.size)
        events.zip(played).forEach { (event, chord) ->
            assertTrue(event is ListenerEvent.Heard)
            event as ListenerEvent.Heard
            assertEquals(ChordResult.Correct, evaluator.evaluate(chord, event.strengths))
        }
    }

    @Test
    fun ignoresSilence() {
        assertEquals(emptyList<ListenerEvent>(), listen(quietRoom(5.0)))
        assertFalse(listener.isNoisy)
    }

    @Test
    fun reportsNoisyRoom() {
        assertEquals(emptyList<ListenerEvent>(), listen(synthesizer.noise(5.0, 0.08f)))
        assertTrue(listener.isNoisy)
    }

    @Test
    fun reportsQuietStrum() {
        val notes = ChordLibrary.starterChords.first().positions.mapNotNull { it.midiNote }
        val recording = quietRoom(1.0) + synthesizer.strum(notes, peak = 0.008f) + quietRoom(0.5)
        assertEquals(listOf<ListenerEvent>(ListenerEvent.TooQuiet), listen(recording))
    }

    @Test
    fun doesNotJudgeSoundsWithoutPitch() {
        val clap = synthesizer.noise(0.03, 0.4f)
        val recording = quietRoom(1.0) + clap + quietRoom(1.0)
        assertEquals(listOf<ListenerEvent>(ListenerEvent.Unclear), listen(recording))
    }

    private fun quietRoom(seconds: Double): FloatArray = synthesizer.noise(seconds, 0.0005f)

    private fun listen(samples: FloatArray): List<ListenerEvent> {
        val blockSize = StrumDetector.BLOCK_SIZE
        return (0..samples.size - blockSize step blockSize).mapNotNull {
            listener.process(samples.copyOfRange(it, it + blockSize))
        }
    }
}
