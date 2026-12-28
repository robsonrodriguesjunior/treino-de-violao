package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.audio.NoteStrengths
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.StringPosition

sealed interface ChordResult {
    data object Correct : ChordResult

    data class MissingNote(
        val pitchClass: PitchClass,
        val positionsToCheck: List<StringPosition>
    ) : ChordResult

    data class ExtraNote(
        val pitchClass: PitchClass,
        val positionsToCheck: List<StringPosition>
    ) : ChordResult

    data class Wrong(val heardChord: Chord?) : ChordResult
}

class ChordEvaluator(private val knownChords: List<Chord>) {
    fun evaluate(target: Chord, strengths: NoteStrengths): ChordResult {
        val missing = target.pitchClasses.filter { strengths[it] < missingThreshold(target, it) }
        val extra = PitchClass.entries.filter {
            it !in target.pitchClasses && strengths[it] >= EXTRA_THRESHOLD
        }
        if (missing.isEmpty() && extra.isEmpty()) return ChordResult.Correct

        val heardPitchClasses = target.pitchClasses - missing.toSet() + extra
        val heardChord = knownChords.firstOrNull { it.pitchClasses == heardPitchClasses }
        if (heardChord != null || missing.size + extra.size > 1) {
            return ChordResult.Wrong(heardChord)
        }
        return missing.firstOrNull()?.let { missingNote(target, it) }
            ?: extraNote(target, extra.first())
    }

    private fun missingThreshold(target: Chord, pitchClass: PitchClass): Float =
        if (isHiddenByHarmonics(target, pitchClass)) HIDDEN_NOTE_THRESHOLD else MISSING_THRESHOLD

    private fun isHiddenByHarmonics(target: Chord, pitchClass: PitchClass): Boolean {
        val playedNotes = target.positions.mapNotNull { it.midiNote }
        return playedNotes
            .filter { PitchClass.fromMidi(it) == pitchClass }
            .all { it - THIRD_HARMONIC_INTERVAL in playedNotes }
    }

    private fun missingNote(target: Chord, pitchClass: PitchClass) = ChordResult.MissingNote(
        pitchClass = pitchClass,
        positionsToCheck = target.positions.filter { it.pitchClass == pitchClass }
    )

    private fun extraNote(target: Chord, pitchClass: PitchClass) = ChordResult.ExtraNote(
        pitchClass = pitchClass,
        positionsToCheck = target.positions.filter {
            it.fret != 0 && it.openPitchClass == pitchClass
        }
    )

    companion object {
        private const val MISSING_THRESHOLD = 0.35f
        private const val HIDDEN_NOTE_THRESHOLD = 0.05f
        private const val EXTRA_THRESHOLD = 0.5f
        private const val THIRD_HARMONIC_INTERVAL = 19
    }
}
