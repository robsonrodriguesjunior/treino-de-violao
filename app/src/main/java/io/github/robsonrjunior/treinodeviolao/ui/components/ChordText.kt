package io.github.robsonrjunior.treinodeviolao.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.ChordQuality
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.StringPosition

@Composable
fun chordName(chord: Chord): String {
    val root = noteName(chord.root)
    return when (chord.quality) {
        ChordQuality.MAJOR -> stringResource(R.string.chord_major, root)
        ChordQuality.MINOR -> stringResource(R.string.chord_minor, root)
        ChordQuality.SEVENTH -> stringResource(R.string.chord_seventh, root)
    }
}

@Composable
fun noteName(pitchClass: PitchClass): String = stringResource(noteNameResource(pitchClass))

@Composable
fun positionDescription(position: StringPosition): String = when (position.fret) {
    null -> stringResource(R.string.position_muted, position.stringNumber)
    0 -> stringResource(R.string.position_open, position.stringNumber)
    else -> stringResource(R.string.position_fretted, position.stringNumber, position.fret)
}

@StringRes
private fun noteNameResource(pitchClass: PitchClass): Int = when (pitchClass) {
    PitchClass.C -> R.string.note_c
    PitchClass.C_SHARP -> R.string.note_c_sharp
    PitchClass.D -> R.string.note_d
    PitchClass.D_SHARP -> R.string.note_d_sharp
    PitchClass.E -> R.string.note_e
    PitchClass.F -> R.string.note_f
    PitchClass.F_SHARP -> R.string.note_f_sharp
    PitchClass.G -> R.string.note_g
    PitchClass.G_SHARP -> R.string.note_g_sharp
    PitchClass.A -> R.string.note_a
    PitchClass.A_SHARP -> R.string.note_a_sharp
    PitchClass.B -> R.string.note_b
}
