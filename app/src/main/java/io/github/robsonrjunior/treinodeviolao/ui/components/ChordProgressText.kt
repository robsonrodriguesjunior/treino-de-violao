package io.github.robsonrjunior.treinodeviolao.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.progress.ChordProgress
import io.github.robsonrjunior.treinodeviolao.progress.ChordStage

@Composable
fun chordProgressText(progress: ChordProgress, today: Long): String = when (progress.stage) {
    ChordStage.NEW -> stringResource(R.string.progress_new)
    ChordStage.MASTERED -> stringResource(R.string.progress_mastered)
    ChordStage.LEARNING -> if (progress.isCompletedOn(today)) {
        stringResource(
            R.string.progress_day_completed,
            progress.completedDays,
            ChordProgress.DAYS_TO_MASTER
        )
    } else {
        stringResource(
            R.string.progress_learning,
            progress.streakOn(today),
            ChordProgress.STREAK_TO_COMPLETE_DAY,
            progress.completedDays,
            ChordProgress.DAYS_TO_MASTER
        )
    }
}
