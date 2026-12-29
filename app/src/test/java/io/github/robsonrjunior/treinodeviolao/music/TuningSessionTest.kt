package io.github.robsonrjunior.treinodeviolao.music

import org.junit.Assert.assertEquals
import org.junit.Test

class TuningSessionTest {
    private val inTune = 110f
    private val tooLow = 106f

    @Test
    fun stringIsConfirmedOnlyAfterSteadyReadings() {
        val almost = TuningSession().hear(inTune, TuningSession.READINGS_TO_CONFIRM - 1)
        assertEquals(emptySet<Int>(), almost.tunedStrings)
        assertEquals(setOf(5), almost.hear(inTune).tunedStrings)
    }

    @Test
    fun unsteadyReadingRestartsTheCount() {
        val session = TuningSession()
            .hear(inTune, TuningSession.READINGS_TO_CONFIRM - 1)
            .hear(tooLow)
            .hear(inTune)
        assertEquals(emptySet<Int>(), session.tunedStrings)
    }

    @Test
    fun stringThatLosesItsTuningIsUnmarked() {
        val tuned = TuningSession().hear(inTune, TuningSession.READINGS_TO_CONFIRM)
        assertEquals(setOf(5), tuned.hear(tooLow).tunedStrings)
        assertEquals(emptySet<Int>(), tuned.hear(tooLow, TuningSession.READINGS_TO_CONFIRM).tunedStrings)
    }

    @Test
    fun chosenStringIsKeptEvenWhenAnotherIsCloser() {
        val session = TuningSession().select(6).hear(inTune)
        assertEquals(6, session.activeString)
        assertEquals(TuningStatus.TOO_HIGH, session.reading?.status)
        assertEquals(5, session.select(null).hear(inTune).activeString)
    }

    @Test
    fun changingStringKeepsTheTunedOnes() {
        val tuned = TuningSession().hear(inTune, TuningSession.READINGS_TO_CONFIRM)
        assertEquals(setOf(5), tuned.select(1).tunedStrings)
    }

    private fun TuningSession.hear(frequency: Float, times: Int): TuningSession =
        (1..times).fold(this) { session, _ -> session.hear(frequency) }
}
