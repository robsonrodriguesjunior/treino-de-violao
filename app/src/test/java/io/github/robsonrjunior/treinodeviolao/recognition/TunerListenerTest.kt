package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.GuitarSynthesizer
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.TuningReading
import io.github.robsonrjunior.treinodeviolao.music.TuningStatus
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TunerListenerTest {
    private val sampleRate = 44_100
    private val synthesizer = GuitarSynthesizer(sampleRate)

    @Test
    fun recognizesEveryOpenString() {
        for (stringNumber in 1..GuitarTuning.STRING_COUNT) {
            val samples = synthesizer.strum(listOf(GuitarTuning.openMidiNote(stringNumber)))
            val readings = listen(samples).map(TuningReading::closest)
            assertTrue(readings.isNotEmpty())
            readings.forEach {
                assertEquals(stringNumber, it.stringNumber)
                assertEquals(TuningStatus.IN_TUNE, it.status)
            }
        }
    }

    @Test
    fun staysSilentWithoutSound() {
        assertEquals(emptyList<Float>(), listen(synthesizer.noise(2.0, 0.0005f)))
    }

    @Test
    fun tellsWhichWayToTurnThePeg() {
        val quarterToneDown = 110f * 2f.pow(-0.5f / 12f)
        val quarterToneUp = 110f * 2f.pow(0.5f / 12f)
        assertEquals(TuningStatus.TOO_LOW, TuningReading.closest(quarterToneDown).status)
        assertEquals(TuningStatus.TOO_HIGH, TuningReading.closest(quarterToneUp).status)
        assertEquals(-50f, TuningReading.forString(5, quarterToneDown).cents, 0.1f)
    }

    private fun listen(samples: FloatArray): List<Float> {
        val listener = TunerListener(sampleRate)
        val blockSize = StrumDetector.BLOCK_SIZE
        return (0..samples.size - blockSize step blockSize).mapNotNull {
            listener.process(samples.copyOfRange(it, it + blockSize))
        }
    }
}
