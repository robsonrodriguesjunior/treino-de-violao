package io.github.robsonrjunior.treinodeviolao.ui.chords

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.StringPosition
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.ui.components.chordName
import io.github.robsonrjunior.treinodeviolao.ui.components.noteName
import io.github.robsonrjunior.treinodeviolao.ui.components.positionDescription

@Composable
fun FeedbackCard(chord: Chord, feedback: ChordFeedback?, modifier: Modifier = Modifier) {
    val message = feedbackMessage(chord, feedback)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(
            containerColor = message.containerColor,
            contentColor = message.contentColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = message.title, style = MaterialTheme.typography.titleMedium)
            Text(text = message.body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private class FeedbackMessage(
    val title: String,
    val body: String,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
private fun feedbackMessage(chord: Chord, feedback: ChordFeedback?): FeedbackMessage =
    when (feedback) {
        null -> neutralMessage(R.string.feedback_idle_title, R.string.feedback_idle_body)
        ChordFeedback.TooQuiet ->
            neutralMessage(R.string.feedback_quiet_title, R.string.feedback_quiet_body)
        ChordFeedback.Unclear ->
            neutralMessage(R.string.feedback_unclear_title, R.string.feedback_unclear_body)
        is ChordFeedback.Evaluated -> evaluatedMessage(chord, feedback.result)
    }

@Composable
private fun neutralMessage(title: Int, body: Int): FeedbackMessage = FeedbackMessage(
    title = stringResource(title),
    body = stringResource(body),
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun evaluatedMessage(chord: Chord, result: ChordResult): FeedbackMessage = when (result) {
    ChordResult.Correct -> FeedbackMessage(
        title = stringResource(R.string.feedback_correct_title),
        body = stringResource(R.string.feedback_correct_body, chordName(chord)),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    is ChordResult.MissingNote ->
        almostMessage(R.string.feedback_missing_note, result.pitchClass, result.positionsToCheck)
    is ChordResult.ExtraNote ->
        almostMessage(R.string.feedback_extra_note, result.pitchClass, result.positionsToCheck)
    is ChordResult.Wrong -> FeedbackMessage(
        title = stringResource(R.string.feedback_wrong_title),
        body = result.heardChord
            ?.let { stringResource(R.string.feedback_heard_chord, chordName(it)) }
            ?: stringResource(R.string.feedback_unknown_chord, chordName(chord)),
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    )
}

@Composable
private fun almostMessage(
    noteText: Int,
    pitchClass: PitchClass,
    positions: List<StringPosition>
): FeedbackMessage {
    val note = stringResource(noteText, noteName(pitchClass))
    val body = if (positions.isEmpty()) {
        note
    } else {
        val places = positions.map { positionDescription(it) }.joinToString()
        stringResource(R.string.feedback_check_positions, note, places)
    }
    return FeedbackMessage(
        title = stringResource(R.string.feedback_almost_title),
        body = body,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    )
}
