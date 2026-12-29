package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.AudioProcessor
import io.github.robsonrjunior.treinodeviolao.audio.PitchDetector
import kotlin.math.sqrt

class TunerListener(sampleRate: Int) : AudioProcessor<Float> {
    private val detector = PitchDetector(sampleRate)
    private val window = FloatArray(PitchDetector.WINDOW_SIZE)
    private val recentFrequencies = ArrayDeque<Float>()

    override var level = 0f
        private set

    override val isNoisy = false

    override fun process(block: FloatArray): Float? {
        window.copyInto(window, 0, block.size, window.size)
        block.copyInto(window, window.size - block.size)
        level = sqrt(window.fold(0f) { sum, sample -> sum + sample * sample } / window.size)
        val frequency = if (level > MIN_LEVEL) detector.detect(window) else null
        if (frequency == null) {
            recentFrequencies.clear()
            return null
        }
        recentFrequencies.addLast(frequency)
        if (recentFrequencies.size < SMOOTHED_READINGS) return null
        if (recentFrequencies.size > SMOOTHED_READINGS) recentFrequencies.removeFirst()
        return recentFrequencies.sorted()[SMOOTHED_READINGS / 2]
    }

    private companion object {
        const val MIN_LEVEL = 0.001f
        const val SMOOTHED_READINGS = 5
    }
}
