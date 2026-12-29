package io.github.robsonrjunior.treinodeviolao.audio

import kotlin.math.max
import kotlin.math.sqrt

class OnsetDetector(sampleRate: Int) {
    private val recentLevels = ArrayDeque<Float>()
    private val lastSamples = FloatArray(BRIGHTNESS_LAG)
    private val refractoryHops = (REFRACTORY_SECONDS * sampleRate / HOP_SIZE).toInt()
    private var processedHops = 0L
    private var lastOnsetHop = -refractoryHops.toLong()
    private var previousEnergy = 0f
    private var floor = 0f

    fun process(block: FloatArray): List<Long> {
        require(block.size % HOP_SIZE == 0)
        return (block.indices step HOP_SIZE).mapNotNull { start -> processHop(block, start) }
    }

    private fun processHop(block: FloatArray, start: Int): Long? {
        val level = brightnessOf(block, start)
        processedHops++
        val reference = if (recentLevels.size == HISTORY_HOPS) {
            recentLevels.take(REFERENCE_HOPS).average().toFloat()
        } else {
            null
        }
        recentLevels.addLast(level)
        if (recentLevels.size > HISTORY_HOPS) recentLevels.removeFirst()
        val isAttack = reference != null &&
            level > MIN_LEVEL &&
            level > floor * NOISE_RATIO &&
            level > reference * ATTACK_RATIO
        floor = if (level < floor || processedHops < HISTORY_HOPS) {
            level
        } else {
            minOf(level, max(floor, SMALLEST_FLOOR) * FLOOR_RISE)
        }
        if (!isAttack || processedHops - lastOnsetHop < refractoryHops) return null
        lastOnsetHop = processedHops
        return (processedHops - 1) * HOP_SIZE
    }

    private fun brightnessOf(block: FloatArray, start: Int): Float {
        var energy = 0f
        for (offset in 0 until HOP_SIZE) {
            val sample = block[start + offset]
            val earlier = if (offset < BRIGHTNESS_LAG) lastSamples[offset] else block[start + offset - BRIGHTNESS_LAG]
            energy += (sample - earlier) * (sample - earlier)
        }
        block.copyInto(lastSamples, 0, start + HOP_SIZE - BRIGHTNESS_LAG, start + HOP_SIZE)
        val level = sqrt((energy + previousEnergy) / (2 * HOP_SIZE))
        previousEnergy = energy
        return level
    }

    private companion object {
        const val HOP_SIZE = 256
        const val HISTORY_HOPS = 8
        const val REFERENCE_HOPS = 5
        const val BRIGHTNESS_LAG = 4
        const val REFRACTORY_SECONDS = 0.13
        const val ATTACK_RATIO = 1.25f
        const val NOISE_RATIO = 3f
        const val MIN_LEVEL = 0.0015f
        const val SMALLEST_FLOOR = 0.00005f
        const val FLOOR_RISE = 1.001f
    }
}
