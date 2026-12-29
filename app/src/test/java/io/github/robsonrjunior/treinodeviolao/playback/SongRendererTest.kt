package io.github.robsonrjunior.treinodeviolao.playback

import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import io.github.robsonrjunior.treinodeviolao.song.Bar
import io.github.robsonrjunior.treinodeviolao.song.Song
import io.github.robsonrjunior.treinodeviolao.song.SongLevel
import io.github.robsonrjunior.treinodeviolao.song.SongPosition
import io.github.robsonrjunior.treinodeviolao.song.StrumPattern
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongRendererTest {
    private val sampleRate = 8_000
    private val sounds = ChordSounds(sampleRate)
    private val chords = ChordLibrary.starterChords
    private val song = Song(
        title = "",
        origin = "",
        level = SongLevel.EASY,
        beatsPerMinute = 120,
        pattern = StrumPattern.MARCH,
        phrases = listOf(
            listOf(Bar(listOf(chords[0])), Bar(listOf(chords[1]))),
            listOf(Bar(listOf(chords[2])), Bar(listOf(chords[3])))
        )
    )
    private var settings = PlaybackSettings()
    private val renderer = SongRenderer(song, sampleRate, sounds) { settings }
    private val framesPerBeat = sampleRate / 2

    @Test
    fun playsCountInAndEveryBarInTime() {
        val positions = positionsAtEachBeat(beats = 10)
        val bars = listOf(SongPosition.COUNT_IN_BAR, 0, 1, 2, 3)
        assertEquals(bars.flatMap { listOf(SongPosition(it, 0), SongPosition(it, 1)) }, positions)
        assertNull(renderer.endFrame)
        render(framesPerBeat)
        assertEquals(10L * framesPerBeat, renderer.endFrame)
    }

    @Test
    fun halfSpeedTakesTwiceAsLong() {
        settings = PlaybackSettings(speed = 0.5f)
        render(21 * framesPerBeat)
        assertEquals(20L * framesPerBeat, renderer.endFrame)
    }

    @Test
    fun repeatsTheChosenPhraseWithoutEnding() {
        settings = PlaybackSettings(repeatedPhrase = 1)
        val bars = positionsAtEachBeat(beats = 10).map { it?.barIndex }.distinct()
        assertEquals(listOf(SongPosition.COUNT_IN_BAR, 2, 3), bars)
        assertNull(renderer.endFrame)
    }

    @Test
    fun continuesAfterRepetitionIsTurnedOff() {
        settings = PlaybackSettings(repeatedPhrase = 0)
        render(4 * framesPerBeat)
        settings = PlaybackSettings()
        render(9 * framesPerBeat)
        assertEquals(10L * framesPerBeat, renderer.endFrame)
    }

    @Test
    fun resumesFromTheChosenBar() {
        val resumed = SongRenderer(song, sampleRate, sounds, startBar = 2) { settings }
        resumed.render(FloatArray(7 * framesPerBeat))
        assertEquals(SongPosition(2, 0), resumed.positionAt(2L * framesPerBeat))
        assertEquals(6L * framesPerBeat, resumed.endFrame)
    }

    @Test
    fun visualMetronomeIsSilent() {
        settings = PlaybackSettings(isGuitarOn = false, isClickOn = false)
        assertTrue(render(12 * framesPerBeat).all { it == 0f })
    }

    @Test
    fun guitarKeepsRingingBetweenStrokes() {
        settings = PlaybackSettings(isClickOn = false)
        render(2 * framesPerBeat)
        val firstStroke = render(framesPerBeat)
        val loudness = firstStroke.chunked(framesPerBeat / 4) { part -> part.maxOf { abs(it) } }
        loudness.forEach { assertTrue("$loudness", it > 0.05f) }
    }

    @Test
    fun metronomeClickIsNotCutShort() {
        settings = PlaybackSettings(isGuitarOn = false)
        val click = metronomeClick(sampleRate, isFirstBeat = true)
        val rendered = render(framesPerBeat).take(click.size)
        assertEquals(click.toList(), rendered)
    }

    @Test
    fun fullMixNeverClips() {
        val samples = render(12 * framesPerBeat)
        assertTrue(samples.any { abs(it) > 0.1f })
        assertTrue(samples.all { abs(it) < 1f })
    }

    private fun positionsAtEachBeat(beats: Int): List<SongPosition?> =
        List(beats) { beat ->
            render(framesPerBeat)
            renderer.positionAt(beat.toLong() * framesPerBeat + framesPerBeat / 2)
        }

    private fun render(frames: Int): List<Float> {
        val block = FloatArray(BLOCK_SIZE)
        return List(frames / BLOCK_SIZE) {
            renderer.render(block)
            block.toList()
        }.flatten()
    }

    private companion object {
        const val BLOCK_SIZE = 100
    }
}
