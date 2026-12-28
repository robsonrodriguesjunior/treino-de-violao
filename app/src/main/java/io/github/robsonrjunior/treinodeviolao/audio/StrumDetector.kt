package io.github.robsonrjunior.treinodeviolao.audio

import kotlin.math.max
import kotlin.math.sqrt

sealed interface StrumEvent {
    class Captured(val samples: FloatArray) : StrumEvent
    data object TooQuiet : StrumEvent
}

class StrumDetector {
    private val recentLevels = ArrayDeque<Float>()
    private val capture = FloatArray(NoteAnalyzer.WINDOW_SIZE)
    private var previousBlockEnergy = 0f
    private var noiseFloor = 0f
    private var processedBlocks = 0
    private var capturedBlocks = NOT_CAPTURING
    private var loudestLevel = 0f

    var level = 0f
        private set

    val isNoisy: Boolean get() = noiseFloor > NOISY_LEVEL

    fun process(block: FloatArray): StrumEvent? {
        require(block.size == BLOCK_SIZE)
        updateLevel(block)
        processedBlocks++
        if (processedBlocks <= WARM_UP_BLOCKS) {
            noiseFloor = level
            return null
        }
        val event = if (capturedBlocks == NOT_CAPTURING) {
            if (isAttack()) startCapture()
            null
        } else {
            continueCapture(block)
        }
        updateNoiseFloor()
        recentLevels.addLast(level)
        if (recentLevels.size > ATTACK_DISTANCE_BLOCKS) recentLevels.removeFirst()
        return event
    }

    private fun updateLevel(block: FloatArray) {
        var energy = 0f
        for (sample in block) energy += sample * sample
        level = sqrt((energy + previousBlockEnergy) / (2 * BLOCK_SIZE))
        previousBlockEnergy = energy
    }

    private fun isAttack(): Boolean {
        if (recentLevels.size < ATTACK_DISTANCE_BLOCKS) return false
        val threshold = max(MIN_LEVEL, noiseFloor * NOISE_RATIO)
        return level > threshold && level > recentLevels.first() * ATTACK_RATIO
    }

    private fun startCapture() {
        capturedBlocks = 0
        loudestLevel = level
    }

    private fun continueCapture(block: FloatArray): StrumEvent? {
        loudestLevel = max(loudestLevel, level)
        val targetBlock = capturedBlocks - SKIPPED_BLOCKS
        if (targetBlock >= 0) block.copyInto(capture, targetBlock * BLOCK_SIZE)
        capturedBlocks++
        if ((targetBlock + 1) * BLOCK_SIZE < capture.size) return null
        capturedBlocks = NOT_CAPTURING
        return if (loudestLevel < QUIET_LEVEL) {
            StrumEvent.TooQuiet
        } else {
            StrumEvent.Captured(capture.copyOf())
        }
    }

    private fun updateNoiseFloor() {
        noiseFloor = if (level < noiseFloor) {
            (noiseFloor + level) / 2
        } else {
            minOf(level, max(noiseFloor, SMALLEST_FLOOR) * FLOOR_RISE)
        }
    }

    companion object {
        const val BLOCK_SIZE = 1024
        private const val NOT_CAPTURING = -1
        private const val WARM_UP_BLOCKS = 12
        private const val SKIPPED_BLOCKS = 2
        private const val ATTACK_DISTANCE_BLOCKS = 4
        private const val ATTACK_RATIO = 1.8f
        private const val NOISE_RATIO = 4f
        private const val MIN_LEVEL = 0.0015f
        private const val QUIET_LEVEL = 0.004f
        private const val NOISY_LEVEL = 0.02f
        private const val SMALLEST_FLOOR = 0.00005f
        private const val FLOOR_RISE = 1.004f
    }
}
