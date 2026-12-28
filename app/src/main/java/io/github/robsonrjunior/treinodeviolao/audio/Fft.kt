package io.github.robsonrjunior.treinodeviolao.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class Fft(val size: Int) {
    private val cosines = FloatArray(size / 2) { cos(2.0 * PI * it / size).toFloat() }
    private val sines = FloatArray(size / 2) { sin(2.0 * PI * it / size).toFloat() }
    private val real = FloatArray(size)
    private val imaginary = FloatArray(size)

    init {
        require(size >= 2 && size and (size - 1) == 0)
    }

    fun magnitudes(samples: FloatArray): FloatArray {
        require(samples.size == size)
        samples.copyInto(real)
        imaginary.fill(0f)
        reorderByReversedBits()
        combineButterflies()
        return FloatArray(size / 2 + 1) { hypot(real[it], imaginary[it]) }
    }

    private fun reorderByReversedBits() {
        var reversed = 0
        for (index in 1 until size) {
            var bit = size shr 1
            while (reversed and bit != 0) {
                reversed = reversed xor bit
                bit = bit shr 1
            }
            reversed = reversed or bit
            if (index < reversed) {
                val swapped = real[index]
                real[index] = real[reversed]
                real[reversed] = swapped
            }
        }
    }

    private fun combineButterflies() {
        var length = 2
        while (length <= size) {
            val half = length / 2
            val stride = size / length
            for (start in 0 until size step length) {
                for (offset in 0 until half) {
                    val cosine = cosines[offset * stride]
                    val sine = sines[offset * stride]
                    val upper = start + offset
                    val lower = upper + half
                    val rotatedReal = real[lower] * cosine + imaginary[lower] * sine
                    val rotatedImaginary = imaginary[lower] * cosine - real[lower] * sine
                    real[lower] = real[upper] - rotatedReal
                    imaginary[lower] = imaginary[upper] - rotatedImaginary
                    real[upper] += rotatedReal
                    imaginary[upper] += rotatedImaginary
                }
            }
            length *= 2
        }
    }
}
