package io.github.robsonrjunior.treinodeviolao.music

data class TuningSession(
    val selectedString: Int? = null,
    val reading: TuningReading? = null,
    val tunedStrings: Set<Int> = emptySet(),
    private val steadyReadings: Int = 0
) {
    val activeString: Int? = selectedString ?: reading?.stringNumber

    fun select(stringNumber: Int?): TuningSession =
        TuningSession(selectedString = stringNumber, tunedStrings = tunedStrings)

    fun hear(frequency: Float): TuningSession {
        val newReading = selectedString
            ?.let { TuningReading.forString(it, frequency) }
            ?: TuningReading.closest(frequency)
        val isInTune = newReading.status == TuningStatus.IN_TUNE
        val isSteady = reading?.stringNumber == newReading.stringNumber &&
            (reading.status == TuningStatus.IN_TUNE) == isInTune
        val readings = if (isSteady) steadyReadings + 1 else 1
        return copy(
            reading = newReading,
            steadyReadings = readings,
            tunedStrings = when {
                readings < READINGS_TO_CONFIRM -> tunedStrings
                isInTune -> tunedStrings + newReading.stringNumber
                else -> tunedStrings - newReading.stringNumber
            }
        )
    }

    companion object {
        const val READINGS_TO_CONFIRM = 15
    }
}
