package io.github.robsonrjunior.treinodeviolao.song

import io.github.robsonrjunior.treinodeviolao.music.Chord

enum class SongLevel { EASY, INTERMEDIATE, ADVANCED }

data class Bar(val chords: List<Chord>)

data class ChordChange(val chord: Chord, val beatsAway: Int)

data class Song(
    val title: String,
    val origin: String,
    val level: SongLevel,
    val beatsPerMinute: Int,
    val pattern: StrumPattern,
    val phrases: List<List<Bar>>,
    val startsBeforeFirstBar: Boolean = false
) {
    val bars: List<Bar> = phrases.flatten()
    val chords: List<Chord> = bars.flatMap { it.chords }.distinct()

    fun barsOfPhrase(phraseIndex: Int): IntRange {
        val first = phrases.take(phraseIndex).sumOf { it.size }
        return first until first + phrases[phraseIndex].size
    }

    fun chordAt(barIndex: Int, slot: Int): Chord {
        val chordsInBar = bars[barIndex].chords
        return chordsInBar[slot * chordsInBar.size / pattern.slotsPerBar]
    }

    fun chordSlots(barIndex: Int): List<Int> {
        val slotsPerChord = pattern.slotsPerBar / bars[barIndex].chords.size
        return bars[barIndex].chords.indices.map { it * slotsPerChord }
    }

    fun nextChange(
        position: SongPosition,
        playedBars: IntRange,
        startBar: Int = playedBars.first,
        isRepeating: Boolean = false
    ): ChordChange? {
        val beat = position.slot / pattern.slotsPerBeat
        if (position.isCountIn) return ChordChange(chordAt(startBar, 0), pattern.beatsPerBar - beat)
        val currentChord = chordAt(position.barIndex, position.slot)
        val upcomingBeats = upcomingBeats(position.barIndex, beat, playedBars, isRepeating)
        upcomingBeats.forEachIndexed { index, (barIndex, upcomingBeat) ->
            val chord = chordAt(barIndex, upcomingBeat * pattern.slotsPerBeat)
            if (chord != currentChord) return ChordChange(chord, index + 1)
        }
        return null
    }

    private fun upcomingBeats(
        barIndex: Int,
        beat: Int,
        playedBars: IntRange,
        isRepeating: Boolean
    ): List<Pair<Int, Int>> {
        val remainingBars = (barIndex..playedBars.last).toList()
        val repeatedBars = if (isRepeating) playedBars.toList() else emptyList()
        return (remainingBars + repeatedBars)
            .flatMap { bar -> List(pattern.beatsPerBar) { bar to it } }
            .drop(beat + 1)
    }
}

data class SongPosition(val barIndex: Int, val slot: Int) {
    val isCountIn: Boolean get() = barIndex == COUNT_IN_BAR

    companion object {
        const val COUNT_IN_BAR = -1
    }
}
