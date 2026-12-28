package io.github.robsonrjunior.treinodeviolao.music

enum class ChordQuality { MAJOR, MINOR, SEVENTH }

data class StringPosition(
    val stringNumber: Int,
    val fret: Int?,
    val finger: Int?
) {
    val isMuted: Boolean get() = fret == null
    val midiNote: Int? get() = fret?.let { GuitarTuning.openMidiNote(stringNumber) + it }
    val pitchClass: PitchClass? get() = midiNote?.let(PitchClass::fromMidi)
    val openPitchClass: PitchClass
        get() = PitchClass.fromMidi(GuitarTuning.openMidiNote(stringNumber))
}

data class Chord(
    val symbol: String,
    val root: PitchClass,
    val quality: ChordQuality,
    val positions: List<StringPosition>
) {
    val pitchClasses: Set<PitchClass> = positions.mapNotNull { it.pitchClass }.toSet()

    val barreFret: Int? = positions
        .filter { it.finger == 1 }
        .groupBy { it.fret }
        .entries
        .firstOrNull { it.value.size > 1 }
        ?.key

    companion object {
        fun of(
            symbol: String,
            root: PitchClass,
            quality: ChordQuality,
            frets: String,
            fingers: String
        ): Chord {
            require(frets.length == GuitarTuning.STRING_COUNT)
            require(fingers.length == GuitarTuning.STRING_COUNT)
            val positions = frets.mapIndexed { index, fret ->
                StringPosition(
                    stringNumber = GuitarTuning.STRING_COUNT - index,
                    fret = fret.digitToIntOrNull(),
                    finger = fingers[index].digitToIntOrNull()
                )
            }
            return Chord(symbol, root, quality, positions)
        }
    }
}
