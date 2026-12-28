package io.github.robsonrjunior.treinodeviolao.music

import io.github.robsonrjunior.treinodeviolao.music.PitchClass.A
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.A_SHARP
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.B
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.C
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.C_SHARP
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.D
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.D_SHARP
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.E
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.F
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.F_SHARP
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.G
import io.github.robsonrjunior.treinodeviolao.music.PitchClass.G_SHARP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordLibraryTest {
    private val expectedPitchClasses = mapOf(
        "Em" to setOf(E, G, B),
        "D" to setOf(D, F_SHARP, A),
        "G" to setOf(G, B, D),
        "C" to setOf(C, E, G),
        "Am" to setOf(A, C, E),
        "E" to setOf(E, G_SHARP, B),
        "A" to setOf(A, C_SHARP, E),
        "Dm" to setOf(D, F, A),
        "E7" to setOf(E, G_SHARP, B, D),
        "A7" to setOf(A, C_SHARP, E, G),
        "D7" to setOf(D, F_SHARP, A, C),
        "G7" to setOf(G, B, D, F),
        "C7" to setOf(C, E, A_SHARP),
        "B7" to setOf(B, D_SHARP, F_SHARP, A),
        "F" to setOf(F, A, C)
    )

    @Test
    fun everyShapeProducesItsExpectedNotes() {
        val actual = ChordLibrary.chords.associate { it.symbol to it.pitchClasses }
        assertEquals(expectedPitchClasses, actual)
    }

    @Test
    fun onlyFrettedStringsHaveFingers() {
        ChordLibrary.chords.flatMap { it.positions }.forEach { position ->
            val isFretted = position.fret != null && position.fret > 0
            assertEquals(isFretted, position.finger != null)
        }
    }

    @Test
    fun onlyFMajorUsesBarre() {
        val barreChords = ChordLibrary.chords.filter { it.barreFret != null }
        assertEquals(listOf("F"), barreChords.map { it.symbol })
        assertEquals(1, barreChords.single().barreFret)
    }

    @Test
    fun mutedStringsHaveNoNote() {
        val lowestString = ChordLibrary.chords.first { it.symbol == "C" }.positions.first()
        assertTrue(lowestString.isMuted)
        assertNull(lowestString.pitchClass)
    }
}
