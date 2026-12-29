package io.github.robsonrjunior.treinodeviolao.ui.songs

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.ui.components.chordName
import io.github.robsonrjunior.treinodeviolao.ui.components.chordResultText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongModeSelector(selected: SongMode, onSelected: (SongMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SongMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = mode == selected,
                    onClick = { onSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, SongMode.entries.size),
                    icon = {}
                ) {
                    Text(stringResource(modeName(mode)), maxLines = 1)
                }
            }
        }
        Text(
            text = stringResource(modeDescription(selected)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WaitPanel(state: SongPlaybackState, target: Chord, onSkip: () -> Unit) {
    MessageCard(
        title = stringResource(R.string.wait_play_chord, chordName(target)),
        body = waitFeedbackText(target, state.feedback),
        isPositive = state.feedback == null || state.feedback == SongFeedback.Heard(ChordResult.Correct)
    )
    OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.skip_chord))
    }
}

@Composable
fun FinishedPanel(feedback: SongFeedback?, onTrainChord: (Chord) -> Unit) {
    when (feedback) {
        SongFeedback.WaitFinished -> MessageCard(
            title = stringResource(R.string.wait_finished_title),
            body = stringResource(R.string.wait_finished_body),
            isPositive = true
        )
        SongFeedback.MicrophoneFailed -> MessageCard(
            title = stringResource(R.string.no_result_title),
            body = stringResource(R.string.microphone_unavailable),
            isPositive = false
        )
        is SongFeedback.Scored -> ScorePanel(feedback, onTrainChord)
        else -> Unit
    }
}

@Composable
private fun ScorePanel(feedback: SongFeedback.Scored, onTrainChord: (Chord) -> Unit) {
    val result = feedback.result
    val score = stringResource(
        R.string.score_details,
        result.correctChords,
        result.totalChords,
        result.rhythmPercent
    )
    val note = when {
        !feedback.isFullSpeed -> stringResource(R.string.score_needs_full_speed)
        feedback.isRecord -> stringResource(R.string.score_record)
        else -> null
    }
    MessageCard(
        title = stringResource(R.string.score_title, result.overallPercent),
        body = listOfNotNull(score, note).joinToString(" "),
        isPositive = true
    )
    if (result.chordsToTrain.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(result.chordsToTrain, key = { it.symbol }) { chord ->
                OutlinedButton(onClick = { onTrainChord(chord) }) {
                    Text(stringResource(R.string.train_chord, chord.symbol))
                }
            }
        }
    }
}

@Composable
private fun MessageCard(title: String, body: String, isPositive: Boolean) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(
            containerColor = if (isPositive) colors.primaryContainer else colors.tertiaryContainer,
            contentColor = if (isPositive) colors.onPrimaryContainer else colors.onTertiaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, minLines = 2)
        }
    }
}

@Composable
private fun waitFeedbackText(target: Chord, feedback: SongFeedback?): String = when (feedback) {
    is SongFeedback.Heard -> if (feedback.result == ChordResult.Correct) {
        stringResource(R.string.wait_correct)
    } else {
        chordResultText(target, feedback.result)
    }
    SongFeedback.TooQuiet -> stringResource(R.string.feedback_quiet_body)
    SongFeedback.Unclear -> stringResource(R.string.feedback_unclear_body)
    else -> stringResource(R.string.wait_idle)
}

@StringRes
private fun modeName(mode: SongMode): Int = when (mode) {
    SongMode.WATCH -> R.string.mode_watch
    SongMode.WAIT -> R.string.mode_wait
    SongMode.PLAY_ALONG -> R.string.mode_play_along
}

@StringRes
private fun modeDescription(mode: SongMode): Int = when (mode) {
    SongMode.WATCH -> R.string.mode_watch_description
    SongMode.WAIT -> R.string.mode_wait_description
    SongMode.PLAY_ALONG -> R.string.mode_play_along_description
}
