package io.github.robsonrjunior.treinodeviolao.song

enum class Stroke { DOWN, UP, REST }

enum class StrumPattern(
    val beatsPerBar: Int,
    val slotsPerBeat: Int,
    val strokes: List<Stroke>
) {
    MARCH(beatsPerBar = 2, slotsPerBeat = 1, strokes = List(2) { Stroke.DOWN }),
    WALTZ(beatsPerBar = 3, slotsPerBeat = 1, strokes = List(3) { Stroke.DOWN }),
    FOUR_SIMPLE(beatsPerBar = 4, slotsPerBeat = 1, strokes = List(4) { Stroke.DOWN }),
    FOUR_FULL(
        beatsPerBar = 4,
        slotsPerBeat = 2,
        strokes = listOf(
            Stroke.DOWN, Stroke.REST,
            Stroke.DOWN, Stroke.UP,
            Stroke.REST, Stroke.UP,
            Stroke.DOWN, Stroke.UP
        )
    );

    val slotsPerBar: Int get() = strokes.size
}
