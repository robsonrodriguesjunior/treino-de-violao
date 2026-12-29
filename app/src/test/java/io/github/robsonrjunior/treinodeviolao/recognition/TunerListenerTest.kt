package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.GuitarSynthesizer
import io.github.robsonrjunior.treinodeviolao.audio.StrumDetector
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.TuningReading
import io.github.robsonrjunior.treinodeviolao.music.TuningStatus
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TunerListenerTest {
    private val synthesizer = GuitarSynthesizer(SAMPLE_RATE)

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
    fun measuresDetunedStringsWithinOneCent() {
        for (stringNumber in 1..GuitarTuning.STRING_COUNT) {
            for (cents in listOf(-30f, -4f, 0f, 7f, 40f)) {
                val readings = listen(pluck(stringNumber, cents, volume = 0.2f))
                assertCloseTo(stringNumber, cents, readings)
            }
        }
    }

    @Test
    fun measuresAWeakStringOverMainsHum() {
        val hum = mainsHum(seconds = 3f)
        for (stringNumber in 1..GuitarTuning.STRING_COUNT) {
            val string = FloatArray(SAMPLE_RATE) + pluck(stringNumber, cents = 5f, volume = 0.05f)
            val samples = FloatArray(string.size) { string[it] + hum[it] }
            assertCloseTo(stringNumber, 5f, listen(samples))
        }
    }

    @Test
    fun ignoresMainsHum() {
        assertEquals(emptyList<Float>(), listen(mainsHum(seconds = 3f)))
    }

    @Test
    fun tellsWhichWayToTurnThePeg() {
        val quarterToneDown = 110f * 2f.pow(-0.5f / 12f)
        val quarterToneUp = 110f * 2f.pow(0.5f / 12f)
        assertEquals(TuningStatus.TOO_LOW, TuningReading.closest(quarterToneDown).status)
        assertEquals(TuningStatus.TOO_HIGH, TuningReading.closest(quarterToneUp).status)
        assertEquals(-50f, TuningReading.forString(5, quarterToneDown).cents, 0.1f)
    }

    private fun assertCloseTo(stringNumber: Int, cents: Float, frequencies: List<Float>) {
        assertTrue("$stringNumber $cents", frequencies.isNotEmpty())
        val errors = frequencies.map { abs(TuningReading.forString(stringNumber, it).cents - cents) }
        assertEquals(0f, errors.sorted()[errors.size / 2], 1f)
        assertEquals(0f, errors.max(), 5f)
    }

    private fun pluck(stringNumber: Int, cents: Float, volume: Float): FloatArray {
        val note = GuitarTuning.openMidiNote(stringNumber) + cents / 100f
        val frequency = 440.0 * 2.0.pow((note - 69) / 12.0)
        return FloatArray(2 * SAMPLE_RATE) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            val sum = (1..8).sumOf { exp(-time * (1 + it * 0.3)) * sin(2 * PI * frequency * it * time) / it }
            (volume * sum).toFloat()
        }
    }

    private fun mainsHum(seconds: Float): FloatArray =
        FloatArray((seconds * SAMPLE_RATE).toInt()) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            (1..3).sumOf { 0.004 * sin(2 * PI * 60 * it * time) / it }.toFloat()
        }

    private fun listen(samples: FloatArray): List<Float> {
        val listener = TunerListener(SAMPLE_RATE)
        val blockSize = StrumDetector.BLOCK_SIZE
        return (0..samples.size - blockSize step blockSize).mapNotNull {
            listener.process(samples.copyOfRange(it, it + blockSize))
        }
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
    }
}
