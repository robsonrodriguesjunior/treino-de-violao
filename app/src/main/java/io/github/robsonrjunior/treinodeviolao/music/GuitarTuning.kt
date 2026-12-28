package io.github.robsonrjunior.treinodeviolao.music

object GuitarTuning {
    const val STRING_COUNT = 6

    private val openMidiNotes = listOf(40, 45, 50, 55, 59, 64)

    val lowestMidiNote: Int = openMidiNotes.first()

    fun openMidiNote(stringNumber: Int): Int = openMidiNotes[STRING_COUNT - stringNumber]
}
