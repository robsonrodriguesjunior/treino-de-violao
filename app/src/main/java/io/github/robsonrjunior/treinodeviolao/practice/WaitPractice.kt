package io.github.robsonrjunior.treinodeviolao.practice

import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongPosition

data class WaitPractice(
    val song: Song,
    private val playedBars: IntRange,
    private val isRepeating: Boolean,
    val position: SongPosition?
) {
    val chord: Chord? = position?.let { song.chordAt(it.barIndex, it.slot) }

    fun advance(): WaitPractice {
        val current = position ?: return this
        val steps = stepsOf(song, playedBars)
        val next = steps.getOrNull(steps.indexOf(current) + 1)
        return copy(position = next ?: steps.first().takeIf { isRepeating })
    }

    companion object {
        fun start(song: Song, playedBars: IntRange, isRepeating: Boolean, startBar: Int): WaitPractice {
            val firstBar = if (startBar in playedBars) startBar else playedBars.first
            return WaitPractice(song, playedBars, isRepeating, SongPosition(firstBar, 0))
        }

        private fun stepsOf(song: Song, playedBars: IntRange): List<SongPosition> =
            playedBars.flatMap { barIndex -> song.chordSlots(barIndex).map { SongPosition(barIndex, it) } }
    }
}
