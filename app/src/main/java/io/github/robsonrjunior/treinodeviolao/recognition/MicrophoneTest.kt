package io.github.robsonrjunior.treinodeviolao.recognition

import io.github.robsonrjunior.treinodeviolao.music.Chord

enum class MicrophoneTestPhase { CORRECT_CHORDS, WRONG_CHORDS, FINISHED }

data class MicrophoneTest(
    val chords: List<Chord>,
    private val outcomes: List<Boolean> = emptyList()
) {
    private val correctTotal = chords.size * ATTEMPTS_PER_CHORD

    val phase: MicrophoneTestPhase = when {
        outcomes.size < correctTotal -> MicrophoneTestPhase.CORRECT_CHORDS
        outcomes.size < correctTotal + WRONG_ATTEMPTS -> MicrophoneTestPhase.WRONG_CHORDS
        else -> MicrophoneTestPhase.FINISHED
    }

    val target: Chord? = when (phase) {
        MicrophoneTestPhase.CORRECT_CHORDS -> chords[outcomes.size / ATTEMPTS_PER_CHORD]
        MicrophoneTestPhase.WRONG_CHORDS -> {
            val attemptsPerTarget = WRONG_ATTEMPTS / chords.size
            chords[(outcomes.size - correctTotal) / attemptsPerTarget]
        }
        MicrophoneTestPhase.FINISHED -> null
    }

    val attemptInPhase: Int = when (phase) {
        MicrophoneTestPhase.CORRECT_CHORDS -> outcomes.size % ATTEMPTS_PER_CHORD + 1
        MicrophoneTestPhase.WRONG_CHORDS -> outcomes.size - correctTotal + 1
        MicrophoneTestPhase.FINISHED -> 0
    }

    val attemptsInPhase: Int
        get() = if (phase == MicrophoneTestPhase.WRONG_CHORDS) WRONG_ATTEMPTS else ATTEMPTS_PER_CHORD

    val recognizedPerChord: List<Pair<Chord, Int>> = chords.mapIndexed { index, chord ->
        chord to outcomes.drop(index * ATTEMPTS_PER_CHORD).take(ATTEMPTS_PER_CHORD).count { it }
    }

    val recognizedTotal: Int = outcomes.take(correctTotal).count { it }
    val wronglyAcceptedTotal: Int = outcomes.drop(correctTotal).count { it }
    val hasAttempts: Boolean = outcomes.isNotEmpty()
    val progress: Float = outcomes.size.toFloat() / (correctTotal + WRONG_ATTEMPTS)

    val hasPassed: Boolean = phase == MicrophoneTestPhase.FINISHED &&
        recognizedTotal >= correctTotal * REQUIRED_RECOGNITION &&
        wronglyAcceptedTotal <= MAX_WRONGLY_ACCEPTED

    fun record(wasAccepted: Boolean): MicrophoneTest =
        if (phase == MicrophoneTestPhase.FINISHED) this else copy(outcomes = outcomes + wasAccepted)

    fun undo(): MicrophoneTest = copy(outcomes = outcomes.dropLast(1))

    fun restart(): MicrophoneTest = copy(outcomes = emptyList())

    companion object {
        const val ATTEMPTS_PER_CHORD = 20
        const val WRONG_ATTEMPTS = 20
        const val MAX_WRONGLY_ACCEPTED = 2
        private const val REQUIRED_RECOGNITION = 0.9
    }
}
