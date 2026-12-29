package io.github.robsonrjunior.treinodeviolao.audio

import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class NoteStrengths(
    private val values: FloatArray,
    val tonalFit: Float
) {
    operator fun get(pitchClass: PitchClass): Float = values[pitchClass.ordinal]
}

class PluckedNote(val midiNote: Int, val tonalFit: Float)

class NoteAnalyzer(private val sampleRate: Int) {
    private val fft = Fft(WINDOW_SIZE)
    private val window = FloatArray(WINDOW_SIZE) {
        (0.5 - 0.5 * cos(2.0 * PI * it / (WINDOW_SIZE - 1))).toFloat()
    }
    private val binWidth = sampleRate.toDouble() / WINDOW_SIZE
    private val bands = createBands()
    private val templates = Array(NOTE_COUNT) { createTemplate(GuitarTuning.lowestMidiNote + it) }
    private val templateProducts = Array(NOTE_COUNT) { row ->
        FloatArray(NOTE_COUNT) { column -> dot(templates[row], templates[column]) }
    }

    fun analyze(samples: FloatArray): NoteStrengths {
        val spectrum = toUnitBands(magnitudesOf(samples))
        val activations = solveActivations(spectrum)
        val strengths = FloatArray(PitchClass.entries.size)
        activations.forEachIndexed { index, activation ->
            val pitchClass = PitchClass.fromMidi(GuitarTuning.lowestMidiNote + index)
            strengths[pitchClass.ordinal] += activation
        }
        val reference = strengths.sortedDescending().take(REFERENCE_NOTES).average().toFloat()
        if (reference > 0f) {
            for (index in strengths.indices) strengths[index] /= reference
        }
        return NoteStrengths(strengths, tonalFit(spectrum, activations))
    }

    fun findPluckedNote(samples: FloatArray, samplesBefore: FloatArray): PluckedNote {
        val magnitudes = magnitudesOf(samples)
        val magnitudesBefore = magnitudesOf(samplesBefore)
        for (bin in magnitudes.indices) {
            magnitudes[bin] = max(0f, magnitudes[bin] - magnitudesBefore[bin])
        }
        val spectrum = toUnitBands(magnitudes)
        val activations = solveActivations(spectrum)
        val strongest = activations.indices.maxBy { activations[it] }
        return PluckedNote(
            midiNote = GuitarTuning.lowestMidiNote + strongest,
            tonalFit = tonalFit(spectrum, activations)
        )
    }

    private fun magnitudesOf(samples: FloatArray): FloatArray {
        require(samples.size == WINDOW_SIZE)
        return fft.magnitudes(FloatArray(WINDOW_SIZE) { samples[it] * window[it] })
    }

    private fun solveActivations(spectrum: FloatArray): FloatArray {
        val correlations = FloatArray(NOTE_COUNT) { dot(templates[it], spectrum) }
        val activations = FloatArray(NOTE_COUNT)
        repeat(SOLVER_ITERATIONS) {
            for (note in 0 until NOTE_COUNT) {
                val explained = dot(templateProducts[note], activations)
                val correction = (correlations[note] - explained) / templateProducts[note][note]
                activations[note] = max(0f, activations[note] + correction)
            }
        }
        return activations
    }

    private fun tonalFit(spectrum: FloatArray, activations: FloatArray): Float {
        var residual = 0f
        for (band in spectrum.indices) {
            var explained = 0f
            for (note in 0 until NOTE_COUNT) explained += templates[note][band] * activations[note]
            val difference = spectrum[band] - explained
            residual += difference * difference
        }
        return 1f - sqrt(residual)
    }

    private fun createTemplate(midiNote: Int): FloatArray {
        val fundamental = frequencyOf(midiNote.toDouble())
        val magnitudes = FloatArray(WINDOW_SIZE / 2 + 1)
        for (harmonic in 1..HARMONIC_COUNT) {
            val frequency = fundamental * harmonic
            if (frequency >= MAX_FREQUENCY) break
            val amplitude = HARMONIC_DECAY.pow(harmonic - 1)
            val center = frequency / binWidth
            for (bin in (center - 2).toInt()..(center + 2).toInt() + 1) {
                magnitudes[bin] += (amplitude * hannMainLobe(bin - center)).toFloat()
            }
        }
        return toUnitBands(magnitudes)
    }

    private fun hannMainLobe(distance: Double): Double {
        val offset = abs(distance)
        return when {
            offset >= 2.0 -> 0.0
            offset < 1e-6 -> 1.0
            abs(offset - 1.0) < 1e-6 -> 0.5
            else -> abs(sin(PI * offset) / (PI * offset) / (1 - offset * offset))
        }
    }

    private fun toUnitBands(magnitudes: FloatArray): FloatArray {
        val values = FloatArray(bands.size) { bands[it].average(magnitudes) }
        val norm = sqrt(dot(values, values))
        if (norm == 0f) return values
        for (index in values.indices) values[index] = (values[index] / norm).pow(COMPRESSION)
        val compressedNorm = sqrt(dot(values, values))
        for (index in values.indices) values[index] /= compressedNorm
        return values
    }

    private fun createBands(): List<Band> {
        val bandCount = (HIGHEST_BAND_NOTE - LOWEST_BAND_NOTE) * BANDS_PER_SEMITONE
        return List(bandCount) { index ->
            val center = frequencyOf(LOWEST_BAND_NOTE + index.toDouble() / BANDS_PER_SEMITONE)
            val ratio = 2.0.pow(1.0 / (SEMITONES * BANDS_PER_SEMITONE))
            val halfWidth = max(center * (ratio - 1), binWidth)
            val firstBin = ((center - halfWidth) / binWidth).toInt() + 1
            val lastBin = ((center + halfWidth) / binWidth).toInt()
            val weights = FloatArray(lastBin - firstBin + 1) {
                (1 - abs((firstBin + it) * binWidth - center) / halfWidth).toFloat()
            }
            Band(firstBin, weights)
        }
    }

    private fun frequencyOf(midiNote: Double): Double =
        CONCERT_PITCH * 2.0.pow((midiNote - CONCERT_PITCH_NOTE) / SEMITONES)

    private fun dot(first: FloatArray, second: FloatArray): Float {
        var sum = 0f
        for (index in first.indices) sum += first[index] * second[index]
        return sum
    }

    private class Band(private val firstBin: Int, private val weights: FloatArray) {
        private val totalWeight = weights.sum()

        fun average(magnitudes: FloatArray): Float {
            var sum = 0f
            for (index in weights.indices) sum += weights[index] * magnitudes[firstBin + index]
            return sum / totalWeight
        }
    }

    companion object {
        const val WINDOW_SIZE = 16384
        private const val CONCERT_PITCH = 440.0
        private const val CONCERT_PITCH_NOTE = 69
        private const val SEMITONES = 12
        private const val NOTE_COUNT = 29
        private const val HARMONIC_COUNT = 10
        private const val HARMONIC_DECAY = 0.8
        private const val MAX_FREQUENCY = 2200.0
        private const val LOWEST_BAND_NOTE = 39
        private const val HIGHEST_BAND_NOTE = 97
        private const val BANDS_PER_SEMITONE = 3
        private const val COMPRESSION = 0.6f
        private const val SOLVER_ITERATIONS = 60
        private const val REFERENCE_NOTES = 3
    }
}
