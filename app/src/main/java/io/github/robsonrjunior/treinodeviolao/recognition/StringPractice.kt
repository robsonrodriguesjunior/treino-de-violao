package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.GuitarTuning
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.StringPosition

sealed interface StringCheck {
    data object Correct : StringCheck
    data class WrongFret(val position: StringPosition, val heardFret: Int) : StringCheck
    data class OtherString(val position: StringPosition, val heardStringNumber: Int) : StringCheck
    data class UnexpectedNote(val position: StringPosition, val pitchClass: PitchClass) : StringCheck
}

data class StringPractice(
    val chord: Chord,
    private val correctCount: Int = 0,
    val lastCheck: StringCheck? = null
) {
    private val playedPositions = chord.positions.filterNot { it.isMuted }

    val currentPosition: StringPosition? = playedPositions.getOrNull(correctCount)
    val isFinished: Boolean = currentPosition == null
    val finishedStrings: Set<Int> = playedPositions.take(correctCount).map { it.stringNumber }.toSet()

    fun hear(midiNote: Int): StringPractice {
        val position = currentPosition ?: return this
        val check = check(position, midiNote)
        return copy(
            correctCount = if (check == StringCheck.Correct) correctCount + 1 else correctCount,
            lastCheck = check
        )
    }

    fun restart(): StringPractice = StringPractice(chord)

    private fun check(position: StringPosition, midiNote: Int): StringCheck {
        if (midiNote == position.midiNote) return StringCheck.Correct
        val otherPosition = playedPositions.firstOrNull { it.midiNote == midiNote }
        val heardFret = midiNote - GuitarTuning.openMidiNote(position.stringNumber)
        return when {
            otherPosition != null -> StringCheck.OtherString(position, otherPosition.stringNumber)
            heardFret in 0..HIGHEST_FRET -> StringCheck.WrongFret(position, heardFret)
            else -> StringCheck.UnexpectedNote(position, PitchClass.fromMidi(midiNote))
        }
    }

    private companion object {
        const val HIGHEST_FRET = 5
    }
}
