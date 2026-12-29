package io.github.robsonrjunior.treinodeviolao.practice

import io.github.robsonrjunior.treinodeviolao.song.SongParser
import io.github.robsonrjunior.treinodeviolao.song.SongPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaitPracticeTest {
    private val song = SongParser.parse(
        "title: a\norigin: b\nlevel: EASY\nbpm: 90\npattern: MARCH\nG D\nC-G Am"
    )

    @Test
    fun walksThroughEveryChordAndEnds() {
        val steps = generateSequence(start()) { it.advance() }.take(6).toList()
        assertEquals(listOf("G", "D", "C", "G", "Am", null), steps.map { it.chord?.symbol })
        assertNull(steps.last().position)
    }

    @Test
    fun returnsToTheBeginningOfARepeatedPhrase() {
        val practice = start(playedBars = 2..3, isRepeating = true)
        val steps = generateSequence(practice) { it.advance() }.take(4).toList()
        assertEquals(listOf("C", "G", "Am", "C"), steps.map { it.chord?.symbol })
    }

    @Test
    fun startsFromTheChosenBar() {
        assertEquals(SongPosition(1, 0), start(startBar = 1).position)
        assertEquals(SongPosition(2, 0), start(playedBars = 2..3, startBar = 0).position)
    }

    private fun start(
        playedBars: IntRange = song.bars.indices,
        isRepeating: Boolean = false,
        startBar: Int = 0
    ) = WaitPractice.start(song, playedBars, isRepeating, startBar)
}
