package io.github.robsonrjunior.treinodeviolao.progress

enum class ChordStage { NEW, LEARNING, MASTERED }

data class ChordProgress(
    val correctCount: Int = 0,
    val completedDays: Int = 0,
    private val streak: Int = 0,
    private val lastDay: Long = 0,
    private val lastCompletedDay: Long = NO_DAY
) {
    val stage: ChordStage = when {
        completedDays >= DAYS_TO_MASTER -> ChordStage.MASTERED
        correctCount > 0 -> ChordStage.LEARNING
        else -> ChordStage.NEW
    }

    fun streakOn(day: Long): Int = if (day == lastDay) streak else 0

    fun isCompletedOn(day: Long): Boolean = day == lastCompletedDay

    fun record(isCorrect: Boolean, day: Long): ChordProgress {
        val newStreak = if (isCorrect) streakOn(day) + 1 else 0
        val completesDay = newStreak >= STREAK_TO_COMPLETE_DAY && !isCompletedOn(day)
        return ChordProgress(
            correctCount = if (isCorrect) correctCount + 1 else correctCount,
            completedDays = if (completesDay) completedDays + 1 else completedDays,
            streak = newStreak,
            lastDay = day,
            lastCompletedDay = if (completesDay) day else lastCompletedDay
        )
    }

    fun serialize(): String =
        listOf(correctCount, completedDays, streak, lastDay, lastCompletedDay).joinToString(SEPARATOR)

    companion object {
        const val STREAK_TO_COMPLETE_DAY = 5
        const val DAYS_TO_MASTER = 3
        private const val NO_DAY = -1L
        private const val SEPARATOR = ","
        private const val FIELD_COUNT = 5

        fun deserialize(text: String): ChordProgress {
            val fields = text.split(SEPARATOR).mapNotNull { it.toLongOrNull() }
            if (fields.size != FIELD_COUNT) return ChordProgress()
            return ChordProgress(
                correctCount = fields[0].toInt(),
                completedDays = fields[1].toInt(),
                streak = fields[2].toInt(),
                lastDay = fields[3],
                lastCompletedDay = fields[4]
            )
        }
    }
}
