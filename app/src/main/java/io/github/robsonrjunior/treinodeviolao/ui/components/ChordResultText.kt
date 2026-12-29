package io.github.robsonrjunior.treinodeviolao.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.StringPosition
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult

@Composable
fun chordResultText(target: Chord, result: ChordResult): String = when (result) {
    ChordResult.Correct -> stringResource(R.string.feedback_correct_body, chordName(target))
    is ChordResult.MissingNote ->
        noteToCheckText(R.string.feedback_missing_note, result.pitchClass, result.positionsToCheck)
    is ChordResult.ExtraNote ->
        noteToCheckText(R.string.feedback_extra_note, result.pitchClass, result.positionsToCheck)
    is ChordResult.Wrong -> result.heardChord
        ?.let { stringResource(R.string.feedback_heard_chord, chordName(it)) }
        ?: stringResource(R.string.feedback_unknown_chord, chordName(target))
}

@Composable
private fun noteToCheckText(
    noteText: Int,
    pitchClass: PitchClass,
    positions: List<StringPosition>
): String {
    val note = stringResource(noteText, noteName(pitchClass))
    if (positions.isEmpty()) return note
    val places = positions.map { positionDescription(it) }.joinToString()
    return stringResource(R.string.feedback_check_positions, note, places)
}
