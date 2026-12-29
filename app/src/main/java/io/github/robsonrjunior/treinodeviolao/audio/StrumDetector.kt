package io.github.robsonrjunior.treinodeviolao.audio

import kotlin.math.max
import kotlin.math.sqrt

enum class AttackSensitivity(val attackRatio: Float, val noiseRatio: Float) {
    WHOLE_CHORD(attackRatio = 1.8f, noiseRatio = 4f),
    SINGLE_STRING(attackRatio = 1.3f, noiseRatio = 2f)
}

sealed interface StrumEvent {
    class Captured(val samples: FloatArray, val samplesBefore: FloatArray) : StrumEvent
    data object TooQuiet : StrumEvent
}

class StrumDetector(private val sensitivity: AttackSensitivity) {
    private val recentAttackLevels = ArrayDeque<Float>()
    private val history = FloatArray(NoteAnalyzer.WINDOW_SIZE)
    private val capture = FloatArray(NoteAnalyzer.WINDOW_SIZE)
    private val loudness = SmoothedLevel()
    private val brightness = SmoothedLevel()
    private var samplesBefore = FloatArray(NoteAnalyzer.WINDOW_SIZE)
    private val lastSamples = FloatArray(BRIGHTNESS_LAG)
    private var noiseFloor = 0f
    private var attackFloor = 0f
    private var processedBlocks = 0
    private var capturedBlocks = NOT_CAPTURING
    private var loudestLevel = 0f

    val level: Float get() = loudness.value
    val isNoisy: Boolean get() = noiseFloor > NOISY_LEVEL

    private val attackLevel: Float
        get() = if (sensitivity == AttackSensitivity.SINGLE_STRING) brightness.value else loudness.value

    fun process(block: FloatArray): StrumEvent? {
        require(block.size == BLOCK_SIZE)
        updateLevels(block)
        processedBlocks++
        if (processedBlocks <= WARM_UP_BLOCKS) {
            noiseFloor = level
            attackFloor = attackLevel
            remember(block)
            return null
        }
        val event = if (capturedBlocks == NOT_CAPTURING) {
            if (isAttack()) startCapture()
            null
        } else {
            continueCapture(block)
        }
        noiseFloor = nextFloor(noiseFloor, level)
        attackFloor = nextFloor(attackFloor, attackLevel)
        recentAttackLevels.addLast(attackLevel)
        if (recentAttackLevels.size > ATTACK_DISTANCE_BLOCKS) recentAttackLevels.removeFirst()
        remember(block)
        return event
    }

    private fun updateLevels(block: FloatArray) {
        var energy = 0f
        var brightEnergy = 0f
        for (index in block.indices) {
            val sample = block[index]
            val earlier = if (index < BRIGHTNESS_LAG) lastSamples[index] else block[index - BRIGHTNESS_LAG]
            energy += sample * sample
            brightEnergy += (sample - earlier) * (sample - earlier)
        }
        block.copyInto(lastSamples, 0, block.size - BRIGHTNESS_LAG)
        loudness.add(energy)
        brightness.add(brightEnergy)
    }

    private fun isAttack(): Boolean {
        if (recentAttackLevels.size < ATTACK_DISTANCE_BLOCKS) return false
        return level > MIN_LEVEL &&
            attackLevel > attackFloor * sensitivity.noiseRatio &&
            attackLevel > recentAttackLevels.first() * sensitivity.attackRatio
    }

    private fun startCapture() {
        samplesBefore = history.copyOf()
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
            StrumEvent.Captured(capture.copyOf(), samplesBefore)
        }
    }

    private fun remember(block: FloatArray) {
        history.copyInto(history, 0, BLOCK_SIZE, history.size)
        block.copyInto(history, history.size - BLOCK_SIZE)
    }

    private fun nextFloor(floor: Float, current: Float): Float =
        if (current < floor) {
            (floor + current) / 2
        } else {
            minOf(current, max(floor, SMALLEST_FLOOR) * FLOOR_RISE)
        }

    private class SmoothedLevel {
        private var previousEnergy = 0f

        var value = 0f
            private set

        fun add(energy: Float) {
            value = sqrt((energy + previousEnergy) / (2 * BLOCK_SIZE))
            previousEnergy = energy
        }
    }

    companion object {
        const val BLOCK_SIZE = 1024
        private const val NOT_CAPTURING = -1
        private const val WARM_UP_BLOCKS = 12
        private const val SKIPPED_BLOCKS = 2
        private const val ATTACK_DISTANCE_BLOCKS = 4
        private const val BRIGHTNESS_LAG = 8
        private const val MIN_LEVEL = 0.0015f
        private const val QUIET_LEVEL = 0.004f
        private const val NOISY_LEVEL = 0.02f
        private const val SMALLEST_FLOOR = 0.00005f
        private const val FLOOR_RISE = 1.004f
    }
}
