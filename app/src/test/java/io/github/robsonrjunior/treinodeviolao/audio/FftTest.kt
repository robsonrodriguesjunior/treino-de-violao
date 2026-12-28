package io.github.robsonrjunior.treinodeviolao.audio

import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Test

class FftTest {
    @Test
    fun sineWavePeaksAtItsOwnBin() {
        val size = 1024
        val samples = FloatArray(size) { sin(2 * PI * 37 * it / size).toFloat() }
        val magnitudes = Fft(size).magnitudes(samples)
        assertEquals(37, magnitudes.indices.maxBy { magnitudes[it] })
        assertEquals(size / 2f, magnitudes[37], 0.1f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun sizeMustBePowerOfTwo() {
        Fft(1000)
    }
}
