package io.github.robsonrjunior.treinodeviolao.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordProgressTest {
    @Test
    fun firstCorrectAttemptStartsLearning() {
        assertEquals(ChordStage.NEW, ChordProgress().stage)
        assertEquals(ChordStage.NEW, ChordProgress().record(false, 1).stage)
        assertEquals(ChordStage.LEARNING, ChordProgress().record(true, 1).stage)
    }

    @Test
    fun fiveInARowOnThreeDaysMastersTheChord() {
        val twoDays = ChordProgress().correct(5, day = 1).correct(5, day = 4)
        assertEquals(ChordStage.LEARNING, twoDays.stage)
        assertEquals(ChordStage.MASTERED, twoDays.correct(5, day = 9).stage)
    }

    @Test
    fun oneDayCountsOnlyOnce() {
        val progress = ChordProgress().correct(20, day = 1)
        assertEquals(1, progress.completedDays)
        assertTrue(progress.isCompletedOn(1))
        assertFalse(progress.isCompletedOn(2))
    }

    @Test
    fun mistakeBreaksTheStreak() {
        val progress = ChordProgress().correct(4, day = 1).record(false, 1).correct(4, day = 1)
        assertEquals(0, progress.completedDays)
        assertEquals(4, progress.streakOn(1))
    }

    @Test
    fun streakDoesNotContinueOnTheNextDay() {
        val progress = ChordProgress().correct(4, day = 1).correct(1, day = 2)
        assertEquals(0, progress.completedDays)
        assertEquals(1, progress.streakOn(2))
    }

    @Test
    fun masteredChordStaysMastered() {
        val mastered = ChordProgress().correct(5, 1).correct(5, 2).correct(5, 3)
        assertEquals(ChordStage.MASTERED, mastered.record(false, 4).stage)
    }

    @Test
    fun survivesBeingSaved() {
        val progress = ChordProgress().correct(6, day = 20_000).record(false, 20_001)
        assertEquals(progress, ChordProgress.deserialize(progress.serialize()))
        assertEquals(ChordProgress(), ChordProgress.deserialize("invalid"))
    }

    private fun ChordProgress.correct(times: Int, day: Long): ChordProgress =
        (1..times).fold(this) { progress, _ -> progress.record(true, day) }
}
