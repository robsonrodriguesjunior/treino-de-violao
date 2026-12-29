package io.github.robsonrjunior.treinodeviolao.audio

import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class GuitarSynthesizer(private val sampleRate: Int) {
    fun strum(
        midiNotes: List<Int>,
        durationSeconds: Double = 1.0,
        peak: Float = 0.3f
    ): FloatArray {
        val samples = FloatArray((durationSeconds * sampleRate).toInt())
        midiNotes.forEachIndexed { order, midiNote ->
            val start = (order * STRUM_DELAY_SECONDS * sampleRate).toInt()
            val frequency = 440.0 * 2.0.pow((midiNote - 69) / 12.0)
            for (index in start until samples.size) {
                samples[index] += pluckedString(frequency, (index - start).toDouble() / sampleRate)
            }
        }
        val highest = samples.maxOf { abs(it) }
        val fadeLength = sampleRate / 20
        return FloatArray(samples.size) { index ->
            val fade = minOf(1f, (samples.size - index).toFloat() / fadeLength)
            samples[index] / highest * peak * fade
        }
    }

    fun strum(chord: Chord): FloatArray = strum(notesOf(chord))

    fun strumWithOpenString(chord: Chord, stringNumber: Int): FloatArray =
        strum(
            chord.positions.mapNotNull {
                if (it.stringNumber == stringNumber) GuitarTuning.openMidiNote(stringNumber) else it.midiNote
            }
        )

    fun strumWithMutedString(chord: Chord, stringNumber: Int): FloatArray =
        strum(chord.positions.filter { it.stringNumber != stringNumber }.mapNotNull { it.midiNote })

    fun noise(durationSeconds: Double, amplitude: Float): FloatArray {
        val random = Random(7)
        return FloatArray((durationSeconds * sampleRate).toInt()) {
            (random.nextFloat() * 2 - 1) * amplitude
        }
    }

    private fun notesOf(chord: Chord): List<Int> = chord.positions.mapNotNull { it.midiNote }

    private fun pluckedString(frequency: Double, seconds: Double): Float {
        var value = 0.0
        for (harmonic in 1..12) {
            val pluckShape = abs(sin(PI * harmonic * PLUCK_POSITION)) / harmonic
            val decay = exp(-seconds * (1.2 + 0.5 * harmonic))
            value += pluckShape * decay * sin(2 * PI * frequency * harmonic * seconds)
        }
        return value.toFloat()
    }

    private companion object {
        const val STRUM_DELAY_SECONDS = 0.01
        const val PLUCK_POSITION = 0.18
    }
}
