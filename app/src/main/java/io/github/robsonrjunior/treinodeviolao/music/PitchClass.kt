package io.github.robsonrjunior.treinodeviolao.music

enum class PitchClass {
    C, C_SHARP, D, D_SHARP, E, F, F_SHARP, G, G_SHARP, A, A_SHARP, B;

    companion object {
        fun fromMidi(midiNote: Int): PitchClass = entries[midiNote % entries.size]
    }
}
