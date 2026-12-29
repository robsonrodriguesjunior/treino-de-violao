package io.github.robsonrjunior.treinodeviolao.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class PitchDetector(private val sampleRate: Int) {
    private class Partial(val harmonic: Int, val frequency: Double, val magnitude: Double)

    private val fft = Fft(WINDOW_SIZE)
    private val window = FloatArray(WINDOW_SIZE) {
        (0.5 - 0.5 * cos(2.0 * PI * it / WINDOW_SIZE)).toFloat()
    }
    private val binWidth = sampleRate.toDouble() / WINDOW_SIZE
    private val background = FloatArray(WINDOW_SIZE / 2 + 1)
    private val candidates = createCandidates()
    private var learnedWindows = 0

    fun detect(samples: FloatArray): Float? {
        require(samples.size == REQUIRED_SAMPLES)
        val recent = FloatArray(WINDOW_SIZE) { samples[SHIFT + it] * window[it] }
        val magnitudes = fft.magnitudes(recent)
        if (!isBackgroundKnown()) {
            val earlyString = findCandidate(magnitudes, MIN_EARLY_SALIENCE)
            if (earlyString != null && !isMainsHum(samples, magnitudes)) {
                return refine(samples, magnitudes, earlyString)
            }
        }
        updateBackground(magnitudes)
        if (!isBackgroundKnown()) return null
        val foreground = FloatArray(magnitudes.size) {
            max(0f, magnitudes[it] - BACKGROUND_MARGIN * background[it])
        }
        if (foreground.max() < MIN_FOREGROUND_SHARE * magnitudes.max()) return null
        val candidate = findCandidate(foreground, MIN_SALIENCE) ?: return null
        return refine(samples, foreground, candidate)
    }

    private fun isBackgroundKnown(): Boolean = learnedWindows >= WINDOWS_TO_LEARN

    private fun isMainsHum(samples: FloatArray, magnitudes: FloatArray): Boolean {
        val strongestBin = magnitudes.indices.maxBy { magnitudes[it] }
        val frequency = measureFrequency(samples, strongestBin)
        return MAINS_FREQUENCIES.any { mains ->
            val harmonic = (frequency / mains).roundToInt()
            harmonic in 1..MAINS_HARMONICS && abs(frequency - harmonic * mains) < MAINS_TOLERANCE
        }
    }

    private fun updateBackground(magnitudes: FloatArray) {
        learnedWindows++
        for (bin in background.indices) {
            val current = magnitudes[bin]
            background[bin] = when {
                learnedWindows <= WINDOWS_TO_LEARN -> max(background[bin], current)
                current < background[bin] -> background[bin] + (current - background[bin]) * BACKGROUND_FALL
                else -> min(current, background[bin] * BACKGROUND_RISE)
            }
        }
    }

    private fun findCandidate(magnitudes: FloatArray, minSalience: Double): Double? {
        val levels = FloatArray(magnitudes.size) { sqrt(magnitudes[it]) }
        val best = candidates.maxBy { salienceOf(it, levels) }
        return best.takeIf { salienceOf(it, levels) > minSalience * totalLevel(levels) }
    }

    private fun salienceOf(frequency: Double, levels: FloatArray): Double =
        (1..SEARCH_HARMONICS).sumOf { harmonic ->
            val onHarmonic = levelAt(frequency * harmonic, levels)
            val betweenHarmonics = levelAt(frequency * (harmonic - 0.5), levels)
            weightOf(harmonic) * (onHarmonic - GAP_PENALTY * betweenHarmonics)
        }

    private fun weightOf(harmonic: Int): Double = SEARCH_DECAY.pow(harmonic - 1)

    private fun levelAt(frequency: Double, levels: FloatArray): Double {
        val bin = frequency / binWidth
        val lower = bin.toInt()
        if (lower + 1 >= levels.size) return 0.0
        val fraction = bin - lower
        return levels[lower] * (1 - fraction) + levels[lower + 1] * fraction
    }

    private fun totalLevel(levels: FloatArray): Double {
        val lastBin = (HIGHEST_ANALYZED_FREQUENCY / binWidth).toInt()
        return (0..lastBin).sumOf { levels[it].toDouble() } / BINS_PER_PEAK
    }

    private fun refine(samples: FloatArray, magnitudes: FloatArray, candidate: Double): Float? {
        val partials = (1..REFINED_HARMONICS).mapNotNull { measurePartial(samples, magnitudes, candidate, it) }
        val strongest = partials.maxOfOrNull { it.magnitude } ?: return null
        val reliable = partials.filter { it.magnitude > strongest * MIN_PARTIAL_LEVEL }
        val center = reliable.map { it.frequency / it.harmonic }.sorted()[reliable.size / 2]
        val agreeing = reliable.filter { centsBetween(it.frequency / it.harmonic, center) < MAX_DISAGREEMENT_CENTS }
        val totalWeight = agreeing.sumOf { it.magnitude }
        return (agreeing.sumOf { it.frequency / it.harmonic * it.magnitude } / totalWeight).toFloat()
    }

    private fun measurePartial(
        samples: FloatArray,
        magnitudes: FloatArray,
        candidate: Double,
        harmonic: Int
    ): Partial? {
        val expectedBin = candidate * harmonic / binWidth
        val reach = max(1.5, expectedBin * SEARCH_STEP_RATIO)
        val bins = (expectedBin - reach).roundToInt()..(expectedBin + reach).roundToInt()
        if (bins.last + 1 >= magnitudes.size) return null
        val peak = bins.maxBy { magnitudes[it] }
        val isPeak = magnitudes[peak] > 0f &&
            magnitudes[peak] >= magnitudes[peak - 1] &&
            magnitudes[peak] >= magnitudes[peak + 1]
        if (!isPeak) return null
        return Partial(harmonic, measureFrequency(samples, peak), magnitudes[peak].toDouble())
    }

    private fun measureFrequency(samples: FloatArray, bin: Int): Double {
        val probe = bin * binWidth
        val advance = wrapPhase(phaseAt(samples, SHIFT, probe) - phaseAt(samples, 0, probe))
        return probe + advance * sampleRate / (2 * PI * SHIFT)
    }

    private fun phaseAt(samples: FloatArray, start: Int, frequency: Double): Double {
        val step = 2 * PI * frequency / sampleRate
        val stepCosine = cos(step)
        val stepSine = sin(step)
        val firstPhase = step * start
        var cosine = cos(firstPhase)
        var sine = sin(firstPhase)
        var real = 0.0
        var imaginary = 0.0
        for (index in 0 until WINDOW_SIZE) {
            val sample = samples[start + index] * window[index]
            real += sample * cosine
            imaginary -= sample * sine
            val nextCosine = cosine * stepCosine - sine * stepSine
            sine = sine * stepCosine + cosine * stepSine
            cosine = nextCosine
        }
        return atan2(imaginary, real)
    }

    private fun wrapPhase(phase: Double): Double {
        val turns = (phase / (2 * PI)).roundToInt()
        return phase - turns * 2 * PI
    }

    private fun centsBetween(first: Double, second: Double): Double =
        abs(CENTS_PER_OCTAVE * ln(first / second) / ln(2.0))

    private fun createCandidates(): List<Double> {
        val count = (ln(HIGHEST_FREQUENCY / LOWEST_FREQUENCY) / ln(1 + SEARCH_STEP_RATIO)).toInt()
        return List(count) { LOWEST_FREQUENCY * (1 + SEARCH_STEP_RATIO).pow(it) }
    }

    companion object {
        private const val WINDOW_SIZE = 8192
        private const val SHIFT = 2048
        const val REQUIRED_SAMPLES = WINDOW_SIZE + SHIFT
        private const val LOWEST_FREQUENCY = 65.0
        private const val HIGHEST_FREQUENCY = 420.0
        private const val HIGHEST_ANALYZED_FREQUENCY = 2000.0
        private const val SEARCH_STEP_RATIO = 0.006
        private const val SEARCH_HARMONICS = 8
        private const val SEARCH_DECAY = 0.85
        private const val GAP_PENALTY = 0.6
        private const val MIN_SALIENCE = 0.2
        private const val MIN_EARLY_SALIENCE = 0.4
        private const val MIN_FOREGROUND_SHARE = 0.03f
        private const val BINS_PER_PEAK = 3.0
        private const val REFINED_HARMONICS = 5
        private const val MIN_PARTIAL_LEVEL = 0.1
        private const val MAX_DISAGREEMENT_CENTS = 20.0
        private const val CENTS_PER_OCTAVE = 1200.0
        private const val MAINS_HARMONICS = 6
        private const val MAINS_TOLERANCE = 0.2
        private val MAINS_FREQUENCIES = listOf(50.0, 60.0)
        private const val WINDOWS_TO_LEARN = 10
        private const val BACKGROUND_MARGIN = 1.6f
        private const val BACKGROUND_FALL = 0.3f
        private const val BACKGROUND_RISE = 1.004f
    }
}
