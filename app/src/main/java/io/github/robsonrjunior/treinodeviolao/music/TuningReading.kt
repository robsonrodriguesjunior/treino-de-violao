package io.github.robsonrjunior.treinodeviolao.music

import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow

enum class TuningStatus { TOO_LOW, IN_TUNE, TOO_HIGH }

data class TuningReading(val stringNumber: Int, val cents: Float) {
    val status: TuningStatus = when {
        cents < -TOLERANCE_CENTS -> TuningStatus.TOO_LOW
        cents > TOLERANCE_CENTS -> TuningStatus.TOO_HIGH
        else -> TuningStatus.IN_TUNE
    }

    companion object {
        private const val TOLERANCE_CENTS = 5f
        private const val CENTS_PER_OCTAVE = 1200f

        fun closest(frequency: Float): TuningReading =
            (1..GuitarTuning.STRING_COUNT)
                .map { forString(it, frequency) }
                .minBy { abs(it.cents) }

        fun forString(stringNumber: Int, frequency: Float): TuningReading {
            val target = 440f * 2f.pow((GuitarTuning.openMidiNote(stringNumber) - 69) / 12f)
            return TuningReading(stringNumber, CENTS_PER_OCTAVE * log2(frequency / target))
        }
    }
}
