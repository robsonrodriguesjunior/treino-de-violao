package io.github.robsonrjunior.treinodeviolao.playback

import io.github.robsonrjunior.treinodeviolao.music.Chord
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class StrumDirection { DOWN, UP }

class ChordSounds(private val sampleRate: Int) {
    private val cache = mutableMapOf<Pair<Chord, StrumDirection>, FloatArray>()

    @Synchronized
    fun strum(chord: Chord, direction: StrumDirection): FloatArray =
        cache.getOrPut(chord to direction) { renderStrum(chord, direction) }

    private fun renderStrum(chord: Chord, direction: StrumDirection): FloatArray {
        val notes = chord.positions.mapNotNull { it.midiNote }
        val orderedNotes = when (direction) {
            StrumDirection.DOWN -> notes
            StrumDirection.UP -> notes.takeLast(STRINGS_IN_UP_STROKE).reversed()
        }
        val samples = FloatArray((DURATION_SECONDS * sampleRate).toInt())
        orderedNotes.forEachIndexed { order, midiNote ->
            val start = (order * STRING_DELAY_SECONDS * sampleRate).toInt()
            addPluckedString(samples, start, midiNote)
        }
        val highest = samples.maxOf { abs(it) }
        val peak = if (direction == StrumDirection.DOWN) DOWN_PEAK else UP_PEAK
        for (index in samples.indices) samples[index] *= peak / highest
        fadeOut(samples)
        return samples
    }

    private fun addPluckedString(samples: FloatArray, start: Int, midiNote: Int) {
        val period = sampleRate / (440.0 * 2.0.pow((midiNote - 69) / 12.0))
        val delayLength = floor(period - FILTER_DELAY - MIN_FRACTION).toInt()
        val fraction = period - FILTER_DELAY - delayLength
        val tuning = ((1 - fraction) / (1 + fraction)).toFloat()
        val line = createPluck(delayLength, midiNote)
        var position = 0
        var previousFiltered = 0f
        var previousTuned = 0f
        for (index in start until samples.size) {
            val current = line[position]
            val next = line[(position + 1) % delayLength]
            samples[index] += current
            val filtered = STRING_DECAY * (current + next) / 2
            val tuned = tuning * filtered + previousFiltered - tuning * previousTuned
            previousFiltered = filtered
            previousTuned = tuned
            line[position] = tuned
            position = (position + 1) % delayLength
        }
    }

    private fun createPluck(length: Int, seed: Int): FloatArray {
        val random = Random(seed)
        val pluck = FloatArray(length)
        var smoothed = 0f
        for (index in pluck.indices) {
            smoothed += PLUCK_BRIGHTNESS * (random.nextFloat() * 2 - 1 - smoothed)
            pluck[index] = smoothed
        }
        val average = pluck.average().toFloat()
        for (index in pluck.indices) pluck[index] -= average
        val highest = pluck.maxOf { abs(it) }
        for (index in pluck.indices) pluck[index] /= highest
        return pluck
    }

    private fun fadeOut(samples: FloatArray) {
        val fadeLength = min(samples.size, (FADE_SECONDS * sampleRate).toInt())
        for (index in 0 until fadeLength) {
            samples[samples.size - 1 - index] *= index.toFloat() / fadeLength
        }
    }

    private companion object {
        const val STRINGS_IN_UP_STROKE = 4
        const val DURATION_SECONDS = 2.5
        const val STRING_DELAY_SECONDS = 0.012
        const val FADE_SECONDS = 0.3
        const val DOWN_PEAK = 0.45f
        const val UP_PEAK = 0.3f
        const val FILTER_DELAY = 0.5
        const val MIN_FRACTION = 0.1
        const val STRING_DECAY = 0.997f
        const val PLUCK_BRIGHTNESS = 0.5f
    }
}

fun metronomeClick(sampleRate: Int, isFirstBeat: Boolean): FloatArray {
    val frequency = if (isFirstBeat) 1600.0 else 1100.0
    val length = sampleRate / 25
    return FloatArray(length) { index ->
        val envelope = 1f - index.toFloat() / length
        (sin(2 * PI * frequency * index / sampleRate) * envelope * envelope * 0.35).toFloat()
    }
}
