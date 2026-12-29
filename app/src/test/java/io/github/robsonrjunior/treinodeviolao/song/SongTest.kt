package io.github.robsonrjunior.treinodeviolao.song

import java.io.File
import io.github.robsonrjunior.treinodeviolao.music.ChordLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongTest {
    private val songFiles = File("src/main/assets/songs").listFiles().orEmpty().sorted()
    private val songs = songFiles.map { SongParser.parse(it.readText()) }
    private val ode = songs.first { it.title == "Ode à Alegria" }

    @Test
    fun everySongFileIsValid() {
        assertEquals(15, songs.size)
        assertEquals(songs.size, songs.distinctBy { it.title }.size)
        songs.forEach { song ->
            assertTrue(song.title, song.phrases.all { it.size <= 4 })
        }
    }

    @Test
    fun filesAreOrderedByLevel() {
        assertEquals(songs.sortedBy { it.level }, songs)
        assertEquals(SongLevel.entries, songs.map { it.level }.distinct())
    }

    @Test
    fun easySongsUseFewChordsAndSimpleStrums() {
        songs.filter { it.level == SongLevel.EASY }.forEach { song ->
            assertTrue(song.title, song.chords.size <= 3)
            assertTrue(song.title, ChordLibrary.starterChords.containsAll(song.chords))
            assertTrue(song.title, song.bars.all { it.chords.size == 1 })
            assertTrue(song.title, song.pattern.strokes.all { it == Stroke.DOWN })
        }
    }

    @Test
    fun onlyAdvancedSongsUseTheHardestChords() {
        val hardestChords = setOf("F", "B7")
        songs.forEach { song ->
            val hasHardChord = song.chords.any { it.symbol in hardestChords }
            assertEquals(song.title, song.level == SongLevel.ADVANCED, hasHardChord)
        }
    }

    @Test
    fun pickupIsOptional() {
        assertTrue(songs.first { it.title == "Amazing Grace" }.startsBeforeFirstBar)
        assertFalse(ode.startsBeforeFirstBar)
    }

    @Test
    fun patternsFillTheirBars() {
        StrumPattern.entries.forEach {
            assertEquals(it.beatsPerBar * it.slotsPerBeat, it.strokes.size)
        }
    }

    @Test
    fun splitBarChangesChordHalfway() {
        assertEquals("G", ode.chordAt(7, 3).symbol)
        assertEquals("C", ode.chordAt(7, 4).symbol)
    }

    @Test
    fun countsBeatsUntilTheNextChord() {
        val secondBeatOfSecondBar = SongPosition(barIndex = 1, slot = 2)
        val change = ode.nextChange(secondBeatOfSecondBar, ode.bars.indices)
        assertEquals("Am", change?.chord?.symbol)
        assertEquals(3, change?.beatsAway)
        assertEquals(change, ode.nextChange(SongPosition(1, 3), ode.bars.indices))
    }

    @Test
    fun countInAnnouncesTheFirstChord() {
        val change = ode.nextChange(SongPosition(SongPosition.COUNT_IN_BAR, 2), ode.bars.indices)
        assertEquals("C", change?.chord?.symbol)
        assertEquals(3, change?.beatsAway)
    }

    @Test
    fun lastChordHasNoNextChange() {
        assertNull(ode.nextChange(SongPosition(7, 4), ode.bars.indices))
    }

    @Test
    fun repeatedPhraseAnnouncesItsFirstChordAgain() {
        val lastBeat = SongPosition(barIndex = 3, slot = 6)
        val change = ode.nextChange(lastBeat, ode.barsOfPhrase(0), isRepeating = true)
        assertEquals(ChordChange(ode.chordAt(0, 0), beatsAway = 1), change)
    }

    @Test
    fun phrasesCoverTheWholeSong() {
        assertEquals(0..3, ode.barsOfPhrase(0))
        assertEquals(4..7, ode.barsOfPhrase(1))
    }

    @Test
    fun unknownChordIsRejected() {
        val text = "title: a\norigin: b\nlevel: EASY\nbpm: 90\npattern: MARCH\nG H"
        assertTrue(runCatching { SongParser.parse(text) }.isFailure)
    }
}
