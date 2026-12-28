package io.github.robsonrjunior.treinodeviolao.music

import io.github.robsonrjunior.treinodeviolao.music.ChordQuality.MAJOR
import io.github.robsonrjunior.treinodeviolao.music.ChordQuality.MINOR
import io.github.robsonrjunior.treinodeviolao.music.ChordQuality.SEVENTH

object ChordLibrary {
    val starterChords: List<Chord> = listOf(
        Chord.of("Em", PitchClass.E, MINOR, "022000", "-23---"),
        Chord.of("D", PitchClass.D, MAJOR, "xx0232", "---132"),
        Chord.of("G", PitchClass.G, MAJOR, "320003", "21---3"),
        Chord.of("C", PitchClass.C, MAJOR, "x32010", "-32-1-"),
        Chord.of("Am", PitchClass.A, MINOR, "x02210", "--231-")
    )

    val chords: List<Chord> = starterChords + listOf(
        Chord.of("E", PitchClass.E, MAJOR, "022100", "-231--"),
        Chord.of("A", PitchClass.A, MAJOR, "x02220", "--123-"),
        Chord.of("Dm", PitchClass.D, MINOR, "xx0231", "---231"),
        Chord.of("E7", PitchClass.E, SEVENTH, "020100", "-2-1--"),
        Chord.of("A7", PitchClass.A, SEVENTH, "x02020", "--2-3-"),
        Chord.of("D7", PitchClass.D, SEVENTH, "xx0212", "---213"),
        Chord.of("G7", PitchClass.G, SEVENTH, "320001", "32---1"),
        Chord.of("C7", PitchClass.C, SEVENTH, "x32310", "-3241-"),
        Chord.of("B7", PitchClass.B, SEVENTH, "x21202", "-213-4"),
        Chord.of("F", PitchClass.F, MAJOR, "133211", "134211")
    )
}
