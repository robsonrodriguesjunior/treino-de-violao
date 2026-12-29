package io.github.robsonrjunior.treinodeviolao.audio

class PitchDetector(private val sampleRate: Int) {
    private val shortestLag = (sampleRate / HIGHEST_FREQUENCY).toInt()
    private val longestLag = (sampleRate / LOWEST_FREQUENCY).toInt()
    private val differences = FloatArray(longestLag + 1)

    fun detect(samples: FloatArray): Float? {
        require(samples.size == WINDOW_SIZE)
        computeNormalizedDifferences(samples)
        val lag = findPeriod() ?: return null
        return sampleRate / refine(lag)
    }

    private fun computeNormalizedDifferences(samples: FloatArray) {
        val comparedSamples = WINDOW_SIZE - longestLag
        var runningSum = 0f
        differences[0] = 1f
        for (lag in 1..longestLag) {
            var sum = 0f
            for (index in 0 until comparedSamples) {
                val difference = samples[index] - samples[index + lag]
                sum += difference * difference
            }
            runningSum += sum
            differences[lag] = if (runningSum > 0f) sum * lag / runningSum else 1f
        }
    }

    private fun findPeriod(): Int? {
        var lag = shortestLag
        while (lag < longestLag) {
            if (differences[lag] < CLEAR_PITCH_THRESHOLD) {
                while (lag + 1 < longestLag && differences[lag + 1] < differences[lag]) lag++
                return lag
            }
            lag++
        }
        return null
    }

    private fun refine(lag: Int): Float {
        val previous = differences[lag - 1]
        val current = differences[lag]
        val next = differences[lag + 1]
        val curvature = previous - 2 * current + next
        if (curvature <= 0f) return lag.toFloat()
        return lag + (previous - next) / (2 * curvature)
    }

    companion object {
        const val WINDOW_SIZE = 4096
        private const val LOWEST_FREQUENCY = 60f
        private const val HIGHEST_FREQUENCY = 420f
        private const val CLEAR_PITCH_THRESHOLD = 0.15f
    }
}
